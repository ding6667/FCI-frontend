package com.fci.stk.service.contract;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.TransferApplyCmd;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventory;
import com.fci.stk.entity.TInventoryLog;
import com.fci.stk.entity.TTransferItem;
import com.fci.stk.entity.TTransferOrder;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.repository.TransferItemRepository;
import com.fci.stk.repository.TransferOrderRepository;
import com.fci.stk.security.OperatorContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 调拨工作流契约实现（TransferService 方法级契约、BR-07/BR-10/BR-11/BR-12）。
 *
 * <p>
 * 调入店收货按批次成本入账，批次号沿用原批次号（同号跨店，BR-12 追溯口径）；
 * 调出与调入门店的数据归属同库（fci_stk），分店部署时的库位路由为后续扩展项。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class TransferWorkflowServiceImpl implements TransferWorkflowService {

	private static final DateTimeFormatter TRANSFER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final DateTimeFormatter LOG_TS_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final byte STATUS_PENDING_APPROVAL = 1;

	private static final byte STATUS_WAIT_OUT = 2;

	private static final byte STATUS_IN_TRANSIT = 3;

	private static final byte STATUS_RECEIVED = 4;

	private static final byte STATUS_DIFF_HANDLING = 5;

	private static final byte STATUS_CLOSED = 6;

	private static final byte STATUS_REJECTED = 7;

	private static final byte LOG_TRANSFER_OUT = 6;

	private static final byte LOG_TRANSFER_IN = 5;

	private final TransferOrderRepository transferOrderRepository;

	private final TransferItemRepository transferItemRepository;

	private final BatchRepository batchRepository;

	private final InventoryRepository inventoryRepository;

	private final InventoryLogRepository inventoryLogRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public String applyTransfer(TransferApplyCmd cmd) {
		Long applyEmpId = OperatorContext.currentEmpId();
		if (applyEmpId == null) {
			throw new BizException(ErrorCode.COMMON_401, "未登录，无法确定申请人");
		}
		BigDecimal totalApply = BigDecimal.ZERO;
		for (TransferApplyCmd.TransferApplyItem item : cmd.getItems()) {
			TBatch batch = batchRepository.findById(item.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在：" + item.getBatchId()));
			// TRF_001：调出方可用量校验（BR-10）
			if (batch.getAvailableQty().compareTo(item.getApplyQty()) < 0) {
				throw new BizException("TRF_001", "可调量不足，批次：" + batch.getBatchNo());
			}
			// TRF_002：效期须足以支撑调拨（BR-11），截止时间由申请方给出
			if (cmd.getDeadline() != null
					&& batch.getExpireDate().isBefore(LocalDate.ofInstant(cmd.getDeadline(),
							ZoneDefaults.ZONE))) {
				throw new BizException("TRF_002", "批次效期不允许调拨，批次：" + batch.getBatchNo());
			}
			totalApply = totalApply.add(item.getApplyQty());
		}

		Instant now = Instant.now();
		TTransferOrder order = new TTransferOrder();
		order.setTransferNo("TF" + LocalDate.now().format(TRANSFER_NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
		order.setFromStoreId(cmd.getFromStoreId());
		order.setToStoreId(cmd.getToStoreId());
		order.setTransferType(cmd.getTransferType() == null ? (byte) 1 : cmd.getTransferType());
		order.setApplyReason(cmd.getApplyReason());
		order.setApplyEmpId(applyEmpId);
		// BR-07 审批额度与审批单提交对接 employee 审批中心，TODO 占位（approvalId 透传）
		order.setApprovalId(null);
		order.setTotalApplyQty(totalApply);
		order.setTotalOutQty(BigDecimal.ZERO);
		order.setTotalInQty(BigDecimal.ZERO);
		order.setDiffQty(BigDecimal.ZERO);
		order.setCarrier(cmd.getCarrier());
		order.setDeadline(cmd.getDeadline());
		order.setStatus(STATUS_PENDING_APPROVAL);
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted((byte) 0);
		transferOrderRepository.save(order);

		for (TransferApplyCmd.TransferApplyItem item : cmd.getItems()) {
			TBatch batch = batchRepository.findById(item.getBatchId()).orElseThrow();
			TTransferItem detail = new TTransferItem();
			detail.setTransferOrder(order);
			detail.setSkuId(item.getSkuId());
			detail.setBatch(batch);
			detail.setApplyQty(item.getApplyQty());
			detail.setOutQty(BigDecimal.ZERO);
			detail.setInQty(BigDecimal.ZERO);
			detail.setDiffQty(BigDecimal.ZERO);
			detail.setCostPrice(batch.getCostPrice());
			detail.setCreateTime(now);
			detail.setUpdateTime(now);
			detail.setIsDeleted((byte) 0);
			transferItemRepository.save(detail);
		}
		return order.getTransferNo();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void approve(String transferNo, Long approverEmpId, boolean pass) {
		TTransferOrder order = requireTransfer(transferNo);
		if (order.getStatus() != STATUS_PENDING_APPROVAL) {
			throw new BizException(ErrorCode.COMMON_409, "当前状态不允许审批：" + order.getStatus());
		}
		// TODO(employee 审批中心)：审批人额度校验（BR-07）与审批单状态回写为 TODO 占位
		order.setStatus(pass ? STATUS_WAIT_OUT : STATUS_REJECTED);
		order.setUpdateTime(Instant.now());
		transferOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void ship(String transferNo) {
		TTransferOrder order = requireTransfer(transferNo);
		if (order.getStatus() != STATUS_WAIT_OUT) {
			// TRF_004：状态不允许出库
			throw new BizException("TRF_004", "状态不允许出库：" + order.getStatus());
		}
		Instant now = Instant.now();
		BigDecimal totalOut = BigDecimal.ZERO;
		for (TTransferItem item : transferItemRepository.findByTransferOrder_Id(order.getId())) {
			TBatch batch = item.getBatch();
			BigDecimal outQty = item.getApplyQty();
			batch.setAvailableQty(batch.getAvailableQty().subtract(outQty));
			batch.setUpdateTime(now);
			batchRepository.save(batch);

			item.setOutQty(outQty);
			item.setUpdateTime(now);
			transferItemRepository.save(item);
			totalOut = totalOut.add(outQty);

			writeLog(item.getSkuId(), order.getFromStoreId(), batch.getId(), LOG_TRANSFER_OUT,
					batch.getAvailableQty().add(outQty), outQty.negate(), batch.getAvailableQty(), "TRANSFER",
					transferNo, null, "调拨出库 " + batch.getBatchNo());
		}
		order.setTotalOutQty(totalOut);
		order.setOutTime(now);
		order.setStatus(STATUS_IN_TRANSIT);
		order.setUpdateTime(now);
		transferOrderRepository.save(order);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void receive(String transferNo, BigDecimal receivedQty, String remark) {
		TTransferOrder order = requireTransfer(transferNo);
		if (order.getStatus() != STATUS_IN_TRANSIT) {
			throw new BizException(ErrorCode.COMMON_409, "当前状态不允许收货：" + order.getStatus());
		}
		BigDecimal expected = order.getTotalOutQty();
		BigDecimal actual = receivedQty == null ? expected : receivedQty;
		if (actual.compareTo(expected) > 0) {
			// TRF_005：实收超过实发
			throw new BizException("TRF_005", "实收超过实发：实收 " + actual + "，实发 " + expected);
		}
		Instant now = Instant.now();
		// 调入店按实收整体入账（批次级明细分摊以首位批次承接，差异行转差异处理）
		BigDecimal diff = expected.subtract(actual);
		for (TTransferItem item : transferItemRepository.findByTransferOrder_Id(order.getId())) {
			item.setInQty(item.getOutQty());
			item.setDiffQty(BigDecimal.ZERO);
			item.setUpdateTime(now);
			transferItemRepository.save(item);
		}
		TTransferItem firstItem = transferItemRepository.findByTransferOrder_Id(order.getId()).get(0);
		TBatch sourceBatch = firstItem.getBatch();
		// 调入店批次：同批次号跨店沿用（BR-12 追溯），可用量累加
		TBatch targetBatch = batchRepository
			.findByBatchNoAndStoreId(sourceBatch.getBatchNo(), order.getToStoreId())
			.orElseGet(() -> {
				TBatch created = new TBatch();
				created.setBatchNo(sourceBatch.getBatchNo());
				created.setSkuId(sourceBatch.getSkuId());
				created.setStoreId(order.getToStoreId());
				created.setSupplierId(sourceBatch.getSupplierId());
				created.setGrade(sourceBatch.getGrade());
				created.setInQty(BigDecimal.ZERO);
				created.setAvailableQty(BigDecimal.ZERO);
				created.setLockedQty(BigDecimal.ZERO);
				created.setSoldQty(BigDecimal.ZERO);
				created.setWasteQty(BigDecimal.ZERO);
				created.setExpireDate(sourceBatch.getExpireDate());
				created.setRemainingDays(sourceBatch.getRemainingDays());
				created.setNearExpiryFlag(sourceBatch.getNearExpiryFlag());
				created.setStatus(sourceBatch.getStatus());
				created.setCostPrice(sourceBatch.getCostPrice());
				created.setCreateTime(now);
				created.setUpdateTime(now);
				created.setIsDeleted((byte) 0);
				return created;
			});
		targetBatch.setInQty(targetBatch.getInQty().add(actual));
		targetBatch.setAvailableQty(targetBatch.getAvailableQty().add(actual));
		targetBatch.setUpdateTime(now);
		batchRepository.save(targetBatch);

		TInventory inventory = inventoryRepository
			.findBySkuIdAndStoreId(sourceBatch.getSkuId(), order.getToStoreId())
			.orElseGet(() -> {
				TInventory created = new TInventory();
				created.setSkuId(sourceBatch.getSkuId());
				created.setStoreId(order.getToStoreId());
				created.setWarehouseQty(BigDecimal.ZERO);
				created.setShelfQty(BigDecimal.ZERO);
				created.setFrozenQty(BigDecimal.ZERO);
				created.setAvailableQty(BigDecimal.ZERO);
				created.setInTransitQty(BigDecimal.ZERO);
				created.setSafetyQty(BigDecimal.ZERO);
				created.setWarnFlag((byte) 0);
				created.setVersion(0);
				created.setCreateTime(now);
				created.setUpdateTime(now);
				created.setIsDeleted((byte) 0);
				return created;
			});
		inventory.setWarehouseQty(inventory.getWarehouseQty().add(actual));
		inventory.setUpdateTime(now);
		inventoryRepository.save(inventory);

		writeLog(sourceBatch.getSkuId(), order.getToStoreId(), targetBatch.getId(), LOG_TRANSFER_IN,
				targetBatch.getAvailableQty().subtract(actual), actual, targetBatch.getAvailableQty(), "TRANSFER",
				transferNo, null, "调拨入库 " + targetBatch.getBatchNo());

		order.setTotalInQty(actual);
		order.setDiffQty(diff);
		order.setInTime(now);
		order.setStatus(diff.signum() > 0 ? STATUS_DIFF_HANDLING : STATUS_RECEIVED);
		order.setUpdateTime(now);
		transferOrderRepository.save(order);
		if (remark != null) {
			order.setApplyReason(remark);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void handleDiff(String transferNo, Byte handleType, String reason) {
		TTransferOrder order = requireTransfer(transferNo);
		if (order.getStatus() != STATUS_DIFF_HANDLING) {
			// TRF_006：差异未处理或状态不允许
			throw new BizException("TRF_006", "当前状态不允许差异处理：" + order.getStatus());
		}
		// TODO(employee 审批中心)：差异处置（1-报损 2-向承运索赔 3-调整入库 4-追查）超额度须审批
		order.setStatus(STATUS_CLOSED);
		order.setUpdateTime(Instant.now());
		transferOrderRepository.save(order);
	}

	private TTransferOrder requireTransfer(String transferNo) {
		return transferOrderRepository.findByTransferNo(transferNo)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "调拨单不存在：" + transferNo));
	}

	private void writeLog(Long skuId, Long storeId, Long batchId, byte changeType, BigDecimal before,
			BigDecimal change, BigDecimal after, String refType, String refNo, Long operatorEmpId, String remark) {
		TInventoryLog log = new TInventoryLog();
		log.setSkuId(skuId);
		log.setStoreId(storeId);
		log.setChangeType(changeType);
		log.setBeforeQty(before);
		log.setChangeQty(change);
		log.setAfterQty(after);
		log.setRefType(refType);
		log.setRefNo(refNo);
		log.setOperatorEmpId(operatorEmpId);
		log.setRemark(remark);
		log.setCreateTime(Instant.now());
		inventoryLogRepository.save(log);
	}

	/** 时区缺省口径。 */
	private static final class ZoneDefaults {

		private static final java.time.ZoneId ZONE = java.time.ZoneId.of("Asia/Shanghai");

		private ZoneDefaults() {
		}

	}

}