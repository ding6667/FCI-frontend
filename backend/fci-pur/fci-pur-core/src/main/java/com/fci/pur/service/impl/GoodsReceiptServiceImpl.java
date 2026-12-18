package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.api.SupplierQualificationVO;
import com.fci.pur.constant.PurConstants;
import com.fci.pur.dto.GoodsReceiptVO;
import com.fci.pur.dto.ReceiptCmd;
import com.fci.pur.dto.ReceiptItemCmd;
import com.fci.pur.dto.ReceiptItemVO;
import com.fci.pur.entity.TGoodsReceipt;
import com.fci.pur.entity.TPurchaseOrder;
import com.fci.pur.entity.TPurchaseOrderItem;
import com.fci.pur.entity.TReceiptItem;
import com.fci.pur.repository.GoodsReceiptRepository;
import com.fci.pur.repository.PurchaseOrderItemRepository;
import com.fci.pur.repository.PurchaseOrderRepository;
import com.fci.pur.repository.ReceiptItemRepository;
import com.fci.pur.security.OperatorContext;
import com.fci.pur.service.GoodsReceiptService;
import com.fci.pur.service.SupplierService;
import com.fci.stk.api.BatchCreateCmd;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.api.RemoteStkBatchService;
import com.fci.stk.api.StockAdjustCmd;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 到货验收实现（REQ-SCM-005、BR-02、BR-08、BR-09、BR-12、UC-PUR-005）。
 *
 * <p>
 * 跨域一致性说明：验收合格行的批次生成与库存入库为 fci-stk 同步调用，失败即整体回滚；
 * 后续可切换为消息驱动（锁库-补偿-对账口径），见 fci-pur/docs/api-contract.md。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class GoodsReceiptServiceImpl implements GoodsReceiptService {

	private static final DateTimeFormatter RECEIPT_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final int SCALE_QTY = 3;

	private final GoodsReceiptRepository goodsReceiptRepository;

	private final ReceiptItemRepository receiptItemRepository;

	private final PurchaseOrderRepository purchaseOrderRepository;

	private final PurchaseOrderItemRepository purchaseOrderItemRepository;

	private final SupplierService supplierService;

	private final RemoteStkBatchService remoteStkBatchService;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public GoodsReceiptVO receiveGoods(ReceiptCmd cmd) {
		Long operatorEmpId = OperatorContext.currentEmpId();
		if (operatorEmpId == null) {
			throw new BizException(ErrorCode.COMMON_401, "未登录，无法确定验收人");
		}

		// BR-09：索证完整性校验，缺失即硬阻断（PUR_004）
		SupplierQualificationVO qualification = supplierService.checkQualification(cmd.getSupplierId(), null);
		if (!qualification.isQualified()) {
			throw new BizException(PurConstants.ERR_CERT_INCOMPLETE,
					"索证不齐不得入库，缺失：" + qualification.getMissingCertTypes()
							+ "，过期：" + qualification.getExpiredCertTypes());
		}

		// 采购单状态前置：2-已下达 / 3-部分到货
		TPurchaseOrder purchaseOrder = null;
		if (cmd.getPoId() != null) {
			purchaseOrder = purchaseOrderRepository.findById(cmd.getPoId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "采购单不存在"));
			if (purchaseOrder.getStatus() != PurConstants.PO_RELEASED
					&& purchaseOrder.getStatus() != PurConstants.PO_PARTIAL_ARRIVED) {
				throw new BizException(ErrorCode.COMMON_409, "采购单状态不允许收货：" + purchaseOrder.getStatus());
			}
		}

		TGoodsReceipt receipt = new TGoodsReceipt();
		receipt.setReceiptNo(nextReceiptNo());
		receipt.setPoId(cmd.getPoId());
		receipt.setStoreId(cmd.getStoreId());
		receipt.setSupplierId(cmd.getSupplierId());
		receipt.setArriveTime(cmd.getArriveTime());
		receipt.setVehicleNo(cmd.getVehicleNo());
		receipt.setColdChainTemp(cmd.getColdChainTemp());
		receipt.setCertCheckStatus(PurConstants.CERT_CHECK_PASSED);
		receipt.setOperatorEmpId(operatorEmpId);
		Instant now = Instant.now();
		receipt.setCreateTime(now);
		receipt.setUpdateTime(now);
		receipt.setIsDeleted((byte) 0);

		BigDecimal totalGross = BigDecimal.ZERO;
		BigDecimal totalTare = cmd.getTotalTareWeight() == null ? BigDecimal.ZERO : cmd.getTotalTareWeight();
		BigDecimal totalNet = BigDecimal.ZERO;
		BigDecimal totalAmount = BigDecimal.ZERO;
		int rejectLines = 0;
		int acceptedLines = 0;

		List<TReceiptItem> items = new ArrayList<>();
		List<BatchCreateCmd> batchCmds = new ArrayList<>();
		for (ReceiptItemCmd itemCmd : cmd.getItems()) {
			// TODO(ART 商品域)：按 REQ-PROD-003 分级标准自动判定等级，当前以人工定级为准
			BigDecimal gross = itemCmd.getGrossWeight();
			BigDecimal tare = itemCmd.getTareWeight() == null ? BigDecimal.ZERO : itemCmd.getTareWeight();
			BigDecimal deduct = itemCmd.getDeductionWeight() == null ? BigDecimal.ZERO : itemCmd.getDeductionWeight();
			BigDecimal reject = itemCmd.getRejectWeight() == null ? BigDecimal.ZERO : itemCmd.getRejectWeight();
			// BR-02：净重 = 毛重 − 皮重；再扣水分/破损超标与拒收
			BigDecimal net = gross.subtract(tare).setScale(SCALE_QTY, RoundingMode.HALF_UP);
			BigDecimal qualified = net.subtract(deduct).subtract(reject);
			if (qualified.compareTo(BigDecimal.ZERO) < 0) {
				throw new BizException(ErrorCode.COMMON_400, "扣重与拒收量之和不得超过净重，SKU：" + itemCmd.getSkuId());
			}

			TReceiptItem item = new TReceiptItem();
			item.setSkuId(itemCmd.getSkuId());
			item.setGrade(itemCmd.getGrade());
			item.setGrossWeight(gross);
			item.setTareWeight(tare);
			item.setNetWeight(net);
			item.setDeductionWeight(deduct);
			item.setQualifiedRatio(itemCmd.getQualifiedRatio());
			item.setRejectWeight(reject);
			item.setIssueType(itemCmd.getIssueType());
			item.setUnitPrice(itemCmd.getUnitPrice());
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted((byte) 0);
			if (item.getUnitPrice() == null && purchaseOrder != null) {
				purchaseOrderItemRepository.findByPoId(purchaseOrder.getId())
					.stream()
					.filter(poItem -> poItem.getSkuId().equals(itemCmd.getSkuId()))
					.findFirst()
					.ifPresent(poItem -> item.setUnitPrice(poItem.getTaxPrice()));
			}
			if (item.getUnitPrice() != null) {
				item.setAmount(qualified.multiply(item.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
			}
			if (reject.compareTo(BigDecimal.ZERO) > 0 || qualified.compareTo(BigDecimal.ZERO) == 0) {
				rejectLines++;
			}
			else {
				acceptedLines++;
			}

			// BR-12：合格行生成批次（batch_id 由库存域回执回填）
			if (qualified.compareTo(BigDecimal.ZERO) > 0) {
				BatchCreateCmd batchCmd = new BatchCreateCmd();
				batchCmd.setSkuId(itemCmd.getSkuId());
				batchCmd.setStoreId(cmd.getStoreId());
				batchCmd.setPoId(cmd.getPoId());
				batchCmd.setSupplierId(cmd.getSupplierId());
				batchCmd.setGrade(itemCmd.getGrade());
				batchCmd.setInQty(qualified);
				batchCmd.setProductionDate(LocalDate.now());
				batchCmd.setExpireDate(LocalDate.now().plusDays(7));
				// TODO(ART 商品域)：保质期与温区应取自 SKU 档案（REQ-PROD-001），此处按周默认
				batchCmd.setCostPrice(item.getUnitPrice());
				batchCmds.add(batchCmd);
			}
			items.add(item);
			totalGross = totalGross.add(gross);
			totalNet = totalNet.add(qualified);
			if (item.getAmount() != null) {
				totalAmount = totalAmount.add(item.getAmount());
			}
		}

		if (acceptLines(acceptedLines) == 0) {
			// PUR_005：整批拒收
			receipt.setStatus(PurConstants.RECEIPT_REJECTED);
			receipt.setRejectReason("全部明细拒收或扣重后为零");
			receipt.setTotalGrossWeight(totalGross);
			receipt.setTotalTareWeight(totalTare);
			receipt.setTotalNetWeight(totalNet);
			receipt.setTotalAmount(BigDecimal.ZERO);
			goodsReceiptRepository.save(receipt);
			saveItems(receipt.getId(), items, now);
			throw new BizException(PurConstants.ERR_WHOLE_REJECT, "整批拒收，验收单号：" + receipt.getReceiptNo());
		}

		receipt.setStatus(rejectLines > 0 ? PurConstants.RECEIPT_PARTIAL_REJECTED : PurConstants.RECEIPT_PASSED);
		receipt.setTotalGrossWeight(totalGross);
		receipt.setTotalTareWeight(totalTare);
		receipt.setTotalNetWeight(totalNet);
		receipt.setTotalAmount(totalAmount);
		goodsReceiptRepository.save(receipt);

		// 跨域：合格行生成批次并入库（STK），失败整体回滚；batchId 随明细一并落库
		int batchIndex = 0;
		for (TReceiptItem item : items) {
			BigDecimal qualified = item.getNetWeight()
				.subtract(item.getDeductionWeight() == null ? BigDecimal.ZERO : item.getDeductionWeight())
				.subtract(item.getRejectWeight() == null ? BigDecimal.ZERO : item.getRejectWeight());
			if (qualified.compareTo(BigDecimal.ZERO) <= 0) {
				continue;
			}
			BatchCreateCmd batchCmd = batchCmds.get(batchIndex++);
			batchCmd.setReceiptId(receipt.getId());
			BatchSummaryVO batch = remoteStkBatchService.createBatch(batchCmd);
			item.setBatchId(batch.getId());

			StockAdjustCmd adjust = new StockAdjustCmd();
			adjust.setSkuId(batchCmd.getSkuId());
			adjust.setStoreId(batchCmd.getStoreId());
			adjust.setBatchId(batch.getId());
			adjust.setChangeType((byte) 1);
			adjust.setChangeQty(qualified);
			adjust.setRefType("RECEIPT");
			adjust.setRefNo(receipt.getReceiptNo());
			adjust.setOperatorEmpId(operatorEmpId);
			adjust.setRemark("验收入库 " + receipt.getReceiptNo());
			remoteStkBatchService.stockIn(adjust);
		}
		saveItems(receipt.getId(), items, now);

		// 回写采购单到货进度（BR-08）
		if (purchaseOrder != null) {
			writeBackPurchaseOrder(purchaseOrder, receipt.getId(), now);
		}
		return getByReceiptNo(receipt.getReceiptNo());
	}

	@Override
	public GoodsReceiptVO getByReceiptNo(String receiptNo) {
		if (StrUtil.isBlank(receiptNo)) {
			throw new BizException(ErrorCode.COMMON_400, "验收单号不能为空");
		}
		TGoodsReceipt receipt = goodsReceiptRepository.findByReceiptNo(receiptNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "验收单不存在：" + receiptNo));
		return toVO(receipt);
	}

	@Override
	public Page<GoodsReceiptVO> list(Byte status, Long storeId, Long poId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TGoodsReceipt> data;
		if (poId != null) {
			data = goodsReceiptRepository.findByPoId(poId, pageRequest);
		}
		else if (storeId != null) {
			data = goodsReceiptRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = goodsReceiptRepository.findByStatus(status, pageRequest);
		}
		else {
			data = goodsReceiptRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	private void saveItems(Long receiptId, List<TReceiptItem> items, Instant now) {
		for (TReceiptItem item : items) {
			item.setReceiptId(receiptId);
			item.setUpdateTime(now);
		}
		receiptItemRepository.saveAll(items);
	}

	private void writeBackPurchaseOrder(TPurchaseOrder order, Long receiptId, Instant now) {
		List<TReceiptItem> receiptItems = receiptItemRepository.findByReceiptId(receiptId);
		BigDecimal arrivedAmount = BigDecimal.ZERO;
		for (TReceiptItem item : receiptItems) {
			BigDecimal qualified = item.getNetWeight()
				.subtract(item.getDeductionWeight() == null ? BigDecimal.ZERO : item.getDeductionWeight())
				.subtract(item.getRejectWeight() == null ? BigDecimal.ZERO : item.getRejectWeight());
			purchaseOrderItemRepository.findByPoId(order.getId())
				.stream()
				.filter(poItem -> poItem.getSkuId().equals(item.getSkuId()))
				.findFirst()
				.ifPresent(poItem -> {
					poItem.setArrivedQty(poItem.getArrivedQty().add(qualified));
					poItem.setRejectedQty(
							poItem.getRejectedQty().add(item.getRejectWeight() == null ? BigDecimal.ZERO
									: item.getRejectWeight()));
					poItem.setLastArriveTime(now);
					poItem.setUpdateTime(now);
					purchaseOrderItemRepository.save(poItem);
				});
			if (item.getAmount() != null) {
				arrivedAmount = arrivedAmount.add(item.getAmount());
			}
		}
		order.setArrivedAmount(order.getArrivedAmount().add(arrivedAmount));
		boolean allArrived = purchaseOrderItemRepository.findByPoId(order.getId())
			.stream()
			.allMatch(poItem -> poItem.getArrivedQty().compareTo(poItem.getPurchaseQty()) >= 0);
		order.setStatus(allArrived ? PurConstants.PO_COMPLETED : PurConstants.PO_PARTIAL_ARRIVED);
		order.setUpdateTime(now);
		purchaseOrderRepository.save(order);
	}

	private int acceptLines(int acceptedLines) {
		return acceptedLines;
	}

	private String nextReceiptNo() {
		return "GR" + LocalDate.now().format(RECEIPT_NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private ReceiptItemVO toItemVO(TReceiptItem item, TGoodsReceipt receipt) {
		ReceiptItemVO vo = new ReceiptItemVO();
		vo.setId(item.getId());
		vo.setReceiptId(item.getReceiptId());
		vo.setSkuId(item.getSkuId());
		vo.setGrade(item.getGrade());
		vo.setGrossWeight(item.getGrossWeight());
		vo.setTareWeight(item.getTareWeight());
		vo.setNetWeight(item.getNetWeight());
		vo.setDeductionWeight(item.getDeductionWeight());
		vo.setQualifiedRatio(item.getQualifiedRatio());
		vo.setUnitPrice(item.getUnitPrice());
		vo.setAmount(item.getAmount());
		vo.setBatchId(item.getBatchId());
		vo.setRejectWeight(item.getRejectWeight());
		vo.setIssueType(item.getIssueType());
		return vo;
	}

	private GoodsReceiptVO toVO(TGoodsReceipt receipt) {
		GoodsReceiptVO vo = new GoodsReceiptVO();
		vo.setId(receipt.getId());
		vo.setReceiptNo(receipt.getReceiptNo());
		vo.setPoId(receipt.getPoId());
		vo.setSupplierId(receipt.getSupplierId());
		vo.setStoreId(receipt.getStoreId());
		vo.setArriveTime(receipt.getArriveTime());
		vo.setVehicleNo(receipt.getVehicleNo());
		vo.setColdChainTemp(receipt.getColdChainTemp());
		vo.setTotalGrossWeight(receipt.getTotalGrossWeight());
		vo.setTotalTareWeight(receipt.getTotalTareWeight());
		vo.setTotalNetWeight(receipt.getTotalNetWeight());
		vo.setTotalAmount(receipt.getTotalAmount());
		vo.setCertCheckStatus(receipt.getCertCheckStatus());
		vo.setStatus(receipt.getStatus());
		vo.setRejectReason(receipt.getRejectReason());
		vo.setOperatorEmpId(receipt.getOperatorEmpId());
		vo.setApproverEmpId(receipt.getApproverEmpId());
		vo.setItems(receiptItemRepository.findByReceiptId(receipt.getId())
			.stream()
			.map(item -> toItemVO(item, receipt))
			.toList());
		vo.setCreateTime(receipt.getCreateTime());
		return vo;
	}

}