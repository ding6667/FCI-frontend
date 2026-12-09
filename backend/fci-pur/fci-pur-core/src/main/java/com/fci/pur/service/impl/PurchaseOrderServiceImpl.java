package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.constant.PurConstants;
import com.fci.pur.dto.PoCreateCmd;
import com.fci.pur.dto.PoItemCmd;
import com.fci.pur.dto.PoItemVO;
import com.fci.pur.dto.PurchaseOrderVO;
import com.fci.pur.entity.TGoodsReceipt;
import com.fci.pur.entity.TPurchaseOrder;
import com.fci.pur.entity.TPurchaseOrderItem;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.repository.GoodsReceiptRepository;
import com.fci.pur.repository.PurchaseOrderItemRepository;
import com.fci.pur.repository.PurchaseOrderRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.security.OperatorContext;
import com.fci.pur.service.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 采购订单实现（REQ-SCM-003、BR-07、BR-09、UC-PUR-003）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

	private static final DateTimeFormatter PO_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private final PurchaseOrderRepository purchaseOrderRepository;

	private final PurchaseOrderItemRepository purchaseOrderItemRepository;

	private final SupplierRepository supplierRepository;

	private final GoodsReceiptRepository goodsReceiptRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String create(PoCreateCmd cmd) {
		// BR-09：供应商须合作中、审核通过且主体资质未过期（PUR_001）
		TSupplier supplier = supplierRepository.findBySupplierCode(cmd.getSupplierCode())
			.orElseThrow(() -> new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商不存在"));
		if (supplier.getCoopStatus() != PurConstants.SUPPLIER_COOP_ACTIVE
				|| supplier.getAuditStatus() != PurConstants.SUPPLIER_AUDIT_PASS) {
			throw new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商不可下单（暂停合作或未过审核）");
		}
		LocalDate today = LocalDate.now();
		if (supplier.getQualificationExpireDate() != null
				&& supplier.getQualificationExpireDate().isBefore(today)) {
			throw new BizException(PurConstants.ERR_SUPPLIER_NOT_ORDERABLE, "供应商主体资质已过期，禁止下单");
		}

		// BR-08 明细合计（含税）
		BigDecimal totalAmount = BigDecimal.ZERO;
		BigDecimal taxAmount = BigDecimal.ZERO;
		for (PoItemCmd item : cmd.getItems()) {
			// TODO(ART 商品域)：校验 skuId 存在且在售，等级要求须命中分级标准（REQ-PROD-003）
			BigDecimal amount = item.getAmount();
			if (amount == null) {
				amount = item.getPurchaseQty().multiply(item.getTaxPrice());
			}
			item.setAmount(amount);
			totalAmount = totalAmount.add(amount);
			if (item.getNoTaxPrice() != null) {
				taxAmount = taxAmount.add(amount.subtract(item.getPurchaseQty().multiply(item.getNoTaxPrice())));
			}
		}

		// BR-07：金额超授权额度须先审批（PUR_002）。审批中心对接 employee 审批中心，TODO 占位：
		//   审批额度查询与提交审批走 RemoteEmployeeService，接口就绪前以 approvalId 透传保存。
		// TODO(STORE 门店域)：校验 storeId 存在且营业中
		Long creatorEmpId = OperatorContext.currentEmpId();
		if (creatorEmpId == null) {
			throw new BizException(ErrorCode.COMMON_401, "未登录，无法确定创建人");
		}

		TPurchaseOrder order = new TPurchaseOrder();
		order.setPoNo(nextPoNo());
		order.setSupplierId(supplier.getId());
		order.setStoreId(cmd.getStoreId());
		order.setOrderType(cmd.getOrderType() == null ? PurConstants.PO_TYPE_CENTER : cmd.getOrderType());
		order.setSuggestSource(cmd.getSuggestSource());
		order.setExpectArriveDate(cmd.getExpectArriveDate());
		order.setArriveWindow(cmd.getArriveWindow());
		order.setTotalAmount(totalAmount);
		order.setTaxAmount(taxAmount);
		order.setFreightAmount(cmd.getFreightAmount() == null ? BigDecimal.ZERO : cmd.getFreightAmount());
		order.setArrivedAmount(BigDecimal.ZERO);
		order.setCreditDays(supplier.getCreditDays());
		order.setApprovalId(cmd.getApprovalId());
		order.setCreatorEmpId(creatorEmpId);
		order.setStatus(PurConstants.PO_DRAFT);
		Instant now = Instant.now();
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted((byte) 0);
		purchaseOrderRepository.save(order);

		List<TPurchaseOrderItem> items = new ArrayList<>();
		for (PoItemCmd itemCmd : cmd.getItems()) {
			TPurchaseOrderItem item = new TPurchaseOrderItem();
			item.setPoId(order.getId());
			item.setSkuId(itemCmd.getSkuId());
			item.setGradeRequired(itemCmd.getGradeRequired());
			item.setPurchaseQty(itemCmd.getPurchaseQty());
			item.setTaxPrice(itemCmd.getTaxPrice());
			item.setNoTaxPrice(itemCmd.getNoTaxPrice());
			item.setAmount(itemCmd.getAmount());
			item.setArrivedQty(BigDecimal.ZERO);
			item.setRejectedQty(BigDecimal.ZERO);
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted((byte) 0);
			items.add(item);
		}
		purchaseOrderItemRepository.saveAll(items);
		return order.getPoNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void release(String poNo) {
		TPurchaseOrder order = requirePo(poNo);
		if (order.getStatus() != PurConstants.PO_DRAFT && order.getStatus() != PurConstants.PO_PENDING_APPROVAL) {
			throw new BizException(ErrorCode.COMMON_409, "当前状态不允许下达：" + order.getStatus());
		}
		order.setStatus(PurConstants.PO_RELEASED);
		order.setUpdateTime(Instant.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void close(String poNo, String reason) {
		TPurchaseOrder order = requirePo(poNo);
		// PUR_006：存在未完结验收单不得关闭
		boolean hasPendingReceipt = goodsReceiptRepository.findByPoId(poIdOf(order), PageRequest.of(0, 1))
			.stream()
			.anyMatch(r -> r.getStatus() == PurConstants.RECEIPT_PENDING);
		if (hasPendingReceipt) {
			throw new BizException(PurConstants.ERR_UNFINISHED_RECEIPT, "存在未完结验收单，不得关闭");
		}
		order.setStatus(PurConstants.PO_CLOSED);
		order.setCancelReason(reason);
		order.setUpdateTime(Instant.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void voidPo(String poNo, String reason) {
		TPurchaseOrder order = requirePo(poNo);
		if (order.getStatus() != PurConstants.PO_DRAFT && order.getStatus() != PurConstants.PO_PENDING_APPROVAL) {
			throw new BizException(ErrorCode.COMMON_409, "仅草稿或待审批状态可作废");
		}
		order.setStatus(PurConstants.PO_VOIDED);
		order.setCancelReason(reason);
		order.setUpdateTime(Instant.now());
		purchaseOrderRepository.save(order);
	}

	@Override
	public PurchaseOrderVO getByPoNo(String poNo) {
		TPurchaseOrder order = requirePo(poNo);
		return toVO(order);
	}

	@Override
	public Page<PurchaseOrderVO> list(Byte status, Long storeId, Long supplierId, int page, int size) {
		PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.max(size, 1),
				Sort.by(Sort.Direction.DESC, "createTime"));
		Page<TPurchaseOrder> data;
		if (supplierId != null) {
			data = purchaseOrderRepository.findBySupplierId(supplierId, pageRequest);
		}
		else if (storeId != null) {
			data = purchaseOrderRepository.findByStoreId(storeId, pageRequest);
		}
		else if (status != null) {
			data = purchaseOrderRepository.findByStatus(status, pageRequest);
		}
		else {
			data = purchaseOrderRepository.findAll(pageRequest);
		}
		return data.map(this::toVO);
	}

	@Override
	public List<String> suggestReplenish(Long storeId) {
		// TODO(STK 库存域)：补货建议需要 fci-stk 提供「SKU×门店可用量与安全余量」查询接口；
		// TODO(ART 商品域)：近 7 日/同期销量与季节系数因子；
		// TODO(STORE 门店域)：天气与活动系数。
		// 接口就绪前返回空清单，见 fci-pur/docs/api-contract.md REQ-SCM-001 小节。
		if (storeId == null) {
			throw new BizException(ErrorCode.COMMON_400, "门店ID不能为空");
		}
		return List.of();
	}

	private TPurchaseOrder requirePo(String poNo) {
		if (StrUtil.isBlank(poNo)) {
			throw new BizException(ErrorCode.COMMON_400, "采购单号不能为空");
		}
		return purchaseOrderRepository.findByPoNo(poNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "采购单不存在：" + poNo));
	}

	private Long poIdOf(TPurchaseOrder order) {
		return order.getId();
	}

	private String nextPoNo() {
		return "PO" + LocalDate.now().format(PO_NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
	}

	private PurchaseOrderVO toVO(TPurchaseOrder order) {
		PurchaseOrderVO vo = new PurchaseOrderVO();
		vo.setId(order.getId());
		vo.setPoNo(order.getPoNo());
		vo.setSupplierId(order.getSupplierId());
		supplierRepository.findById(order.getSupplierId())
			.ifPresent(s -> vo.setSupplierName(s.getSupplierName()));
		vo.setStoreId(order.getStoreId());
		vo.setOrderType(order.getOrderType());
		vo.setSuggestSource(order.getSuggestSource());
		vo.setExpectArriveDate(order.getExpectArriveDate());
		vo.setArriveWindow(order.getArriveWindow());
		vo.setTotalAmount(order.getTotalAmount());
		vo.setTaxAmount(order.getTaxAmount());
		vo.setFreightAmount(order.getFreightAmount());
		vo.setArrivedAmount(order.getArrivedAmount());
		vo.setCreditDays(order.getCreditDays());
		vo.setApprovalId(order.getApprovalId());
		vo.setCreatorEmpId(order.getCreatorEmpId());
		vo.setStatus(order.getStatus());
		vo.setCancelReason(order.getCancelReason());
		vo.setItems(purchaseOrderItemRepository.findByPoId(order.getId()).stream().map(this::toItemVO).toList());
		vo.setCreateTime(order.getCreateTime());
		return vo;
	}

	private PoItemVO toItemVO(TPurchaseOrderItem item) {
		PoItemVO vo = new PoItemVO();
		vo.setId(item.getId());
		vo.setSkuId(item.getSkuId());
		vo.setGradeRequired(item.getGradeRequired());
		vo.setPurchaseQty(item.getPurchaseQty());
		vo.setTaxPrice(item.getTaxPrice());
		vo.setNoTaxPrice(item.getNoTaxPrice());
		vo.setAmount(item.getAmount());
		vo.setArrivedQty(item.getArrivedQty());
		vo.setRejectedQty(item.getRejectedQty());
		vo.setLastArriveTime(item.getLastArriveTime());
		return vo;
	}

}