package com.fci.stk.service.contract;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.LockResult;
import com.fci.stk.dto.WasteRecordSaveCmd;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventory;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.entity.TInventoryLog;
import com.fci.stk.entity.TWasteRecord;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.repository.WasteRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 库存契约实现（InventoryService 方法级契约、BR-03/BR-11/BR-16）。
 *
 * <p>
 * 防超卖口径：批次数与库存汇总数在同一个本地事务内变更（分库单库），
 * 跨渠道可售量最终一致由渠道同步服务承担（BR-18 保守下发，TODO 占位）。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class StockContractServiceImpl implements StockContractService {

	private static final DateTimeFormatter LOCK_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

	private static final DateTimeFormatter WASTE_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

	private static final int RELEASE_DELAY_MINUTES = 10;

	private static final byte BATCH_STATUS_IN_STOCK = 0;

	private static final byte BATCH_STATUS_NEAR_EXPIRY = 1;

	private static final byte BATCH_STATUS_DISCOUNTING = 2;

	private static final byte LOCK_STATUS_LOCKING = 0;

	private static final byte LOCK_STATUS_DEDUCTED = 1;

	private static final byte LOCK_STATUS_RELEASED = 2;

	private static final byte LOG_LOCK = 3;

	private static final byte LOG_DEDUCT = 2;

	private static final byte LOG_RELEASE = 4;

	private static final byte LOG_WASTE = 7;

	private static final byte WASTE_TYPE_SCRAP = 1;

	private final BatchRepository batchRepository;

	private final InventoryRepository inventoryRepository;

	private final InventoryLockRepository lockRepository;

	private final InventoryLogRepository inventoryLogRepository;

	private final WasteRecordRepository wasteRecordRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public List<LockResult> lockInventory(Long skuId, Long storeId, BigDecimal quantity, Long orderId,
			String orderNo) {
		if (skuId == null || storeId == null || quantity == null || quantity.signum() <= 0 || orderId == null) {
			throw new BizException(ErrorCode.COMMON_400, "锁定参数不完整");
		}
		List<TBatch> batches = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_IN_STOCK);
		// BR-11：临期与折价中批次同样可参与分摊，按剩余效期升序合并
		List<TBatch> nearExpiry = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_NEAR_EXPIRY);
		List<TBatch> discounting = batchRepository
			.findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(skuId, storeId, BATCH_STATUS_DISCOUNTING);
		List<TBatch> candidates = new ArrayList<>();
		candidates.addAll(batches);
		candidates.addAll(nearExpiry);
		candidates.addAll(discounting);

		BigDecimal remaining = quantity;
		Instant now = Instant.now();
		List<LockResult> results = new ArrayList<>();
		for (TBatch batch : candidates) {
			if (remaining.signum() <= 0) {
				break;
			}
			BigDecimal take = batch.getAvailableQty().min(remaining);
			if (take.signum() <= 0) {
				continue;
			}
			batch.setAvailableQty(batch.getAvailableQty().subtract(take));
			batch.setLockedQty(batch.getLockedQty().add(take));
			batch.setUpdateTime(now);
			batchRepository.save(batch);

			TInventoryLock lock = new TInventoryLock();
			lock.setLockNo("LK" + LocalDateTime.now().format(LOCK_NO_FMT)
					+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
			lock.setOrderId(orderId);
			lock.setOrderNo(orderNo);
			lock.setBatch(batch);
			lock.setSkuId(batch.getSkuId());
			lock.setStoreId(batch.getStoreId());
			lock.setLockQty(take);
			lock.setReleasedQty(BigDecimal.ZERO);
			lock.setDeductedQty(BigDecimal.ZERO);
			lock.setLockTime(now);
			lock.setReleaseTime(now.plus(RELEASE_DELAY_MINUTES, ChronoUnit.MINUTES));
			lock.setStatus(LOCK_STATUS_LOCKING);
			lock.setCreateTime(now);
			lock.setUpdateTime(now);
			lock.setIsDeleted((byte) 0);
			lockRepository.save(lock);

			writeLog(batch.getSkuId(), batch.getStoreId(), batch.getId(), LOG_LOCK,
					batch.getAvailableQty().add(take), take.negate(), batch.getAvailableQty(), "ORDER", orderNo, null,
					"订单锁定批次 " + batch.getBatchNo());
			results.add(new LockResult(lock.getId(), lock.getLockNo(), batch.getId(), batch.getSkuId(), take,
					batch.getRemainingDays()));
			remaining = remaining.subtract(take);
		}
		if (remaining.signum() > 0) {
			// INV_001：库存不足（BR-03 防超卖，宁可少卖）
			throw new BizException("INV_001", "库存不足：需求 " + quantity + "，缺口 " + remaining);
		}
		return results;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deductInventory(Long orderId, String orderNo) {
		List<TInventoryLock> locks = lockRepository.findByOrderIdAndStatus(orderId, LOCK_STATUS_LOCKING);
		if (locks.isEmpty()) {
			// INV_003：锁定记录不存在
			throw new BizException("INV_003", "订单无锁定中的库存记录：" + orderNo);
		}
		Instant now = Instant.now();
		for (TInventoryLock lock : locks) {
			TBatch batch = lock.getBatch();
			BigDecimal qty = lock.getLockQty();
			batch.setLockedQty(batch.getLockedQty().subtract(qty));
			batch.setSoldQty(batch.getSoldQty().add(qty));
			batch.setUpdateTime(now);
			if (batch.getAvailableQty().signum() == 0 && batch.getLockedQty().signum() == 0) {
				batch.setStatus((byte) 4);
			}
			batchRepository.save(batch);

			TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(lock.getSkuId(), lock.getStoreId())
				.orElse(null);
			if (inventory != null) {
				inventory.setShelfQty(inventory.getShelfQty().subtract(qty));
				inventory.setFrozenQty(inventory.getFrozenQty().subtract(qty));
				inventory.setUpdateTime(now);
				inventoryRepository.save(inventory);
				writeLog(lock.getSkuId(), lock.getStoreId(), batch.getId(), LOG_DEDUCT,
						inventory.getShelfQty().add(qty), qty.negate(), inventory.getShelfQty(), "ORDER", orderNo,
						null, "订单扣减 " + lock.getLockNo());
			}
			lock.setDeductedQty(qty);
			lock.setStatus(LOCK_STATUS_DEDUCTED);
			lock.setUpdateTime(now);
			lockRepository.save(lock);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int releaseByOrder(Long orderId, String reason) {
		List<TInventoryLock> locks = lockRepository.findByOrderIdAndStatus(orderId, LOCK_STATUS_LOCKING);
		Instant now = Instant.now();
		for (TInventoryLock lock : locks) {
			TBatch batch = lock.getBatch();
			BigDecimal qty = lock.getLockQty();
			batch.setLockedQty(batch.getLockedQty().subtract(qty));
			batch.setAvailableQty(batch.getAvailableQty().add(qty));
			batch.setUpdateTime(now);
			batchRepository.save(batch);

			TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(lock.getSkuId(), lock.getStoreId())
				.orElse(null);
			if (inventory != null) {
				inventory.setFrozenQty(inventory.getFrozenQty().subtract(qty));
				inventory.setUpdateTime(now);
				inventoryRepository.save(inventory);
				writeLog(lock.getSkuId(), lock.getStoreId(), batch.getId(), LOG_RELEASE,
						inventory.getShelfQty(), qty, inventory.getShelfQty(), "ORDER",
						lock.getOrderNo(), null, "释放锁定 " + lock.getLockNo() + "：" + reason);
			}
			lock.setReleasedQty(qty);
			lock.setStatus(LOCK_STATUS_RELEASED);
			lock.setReleaseReason(reason);
			lock.setUpdateTime(now);
			lockRepository.save(lock);
		}
		return locks.size();
	}

	@Override
	public BigDecimal calcSellable(Long skuId, Long storeId, String channel) {
		// TODO(OMP 渠道域)：渠道分配比例与安全余量来自渠道同步配置（BR-10），当前比例恒为 1
		BigDecimal ratio = BigDecimal.ONE;
		return inventoryRepository.findBySkuIdAndStoreId(skuId, storeId)
			.map(inventory -> inventory.getShelfQty()
				.subtract(inventory.getFrozenQty())
				.subtract(inventory.getSafetyQty())
				.multiply(ratio)
				.max(BigDecimal.ZERO))
			.orElse(BigDecimal.ZERO);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long recordWaste(WasteRecordSaveCmd cmd) {
		// STK_001：报损须先审批（审批中心对接 employee 审批中心，TODO 占位，当前校验 approvalId 非空）
		if (cmd.getApprovalId() == null) {
			throw new BizException("STK_001", "报损未经审批，不得入账");
		}
		if (cmd.getBatchId() == null) {
			throw new BizException(ErrorCode.COMMON_400, "报损必须关联批次");
		}
		TBatch batch = batchRepository.findById(cmd.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		if (batch.getAvailableQty().compareTo(cmd.getWasteQty()) < 0) {
			// STK_002：损耗量超过在库量
			throw new BizException("STK_002", "损耗量超过批次在库量：" + batch.getAvailableQty());
		}
		Instant now = Instant.now();
		TWasteRecord record = new TWasteRecord();
		record.setWasteNo("WS" + LocalDate.now().format(WASTE_NO_FMT)
				+ String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
		record.setStoreId(cmd.getStoreId());
		record.setSkuId(cmd.getSkuId());
		record.setBatch(batch);
		record.setTargetSkuId(cmd.getTargetSkuId());
		record.setWasteType(cmd.getWasteType() == null ? WASTE_TYPE_SCRAP : cmd.getWasteType());
		record.setWasteQty(cmd.getWasteQty());
		record.setNetWeight(cmd.getNetWeight());
		if (batch != null) {
			record.setUnitCost(batch.getCostPrice());
			batch.setAvailableQty(batch.getAvailableQty().subtract(cmd.getWasteQty()));
			batch.setWasteQty(batch.getWasteQty().add(cmd.getWasteQty()));
			batch.setUpdateTime(now);
			if (batch.getAvailableQty().signum() == 0 && batch.getLockedQty().signum() == 0) {
				batch.setStatus((byte) 5);
			}
			batchRepository.save(batch);
		}
		record.setWasteAmount(record.getUnitCost() == null ? BigDecimal.ZERO
				: cmd.getWasteQty().multiply(record.getUnitCost()).setScale(2, java.math.RoundingMode.HALF_UP));
		record.setReasonCode(cmd.getReasonCode());
		record.setEvidenceUrl(cmd.getEvidenceUrl());
		record.setApprovalId(cmd.getApprovalId());
		record.setOperatorEmpId(cmd.getOperatorEmpId());
		record.setOccurTime(cmd.getOccurTime() == null ? now : cmd.getOccurTime());
		record.setHandleStatus((byte) 0);
		record.setCreateTime(now);
		record.setUpdateTime(now);
		record.setIsDeleted((byte) 0);
		wasteRecordRepository.save(record);

		if (batch != null) {
			writeLog(cmd.getSkuId(), cmd.getStoreId(), batch.getId(), LOG_WASTE,
					batch.getAvailableQty().add(cmd.getWasteQty()), cmd.getWasteQty().negate(),
					batch.getAvailableQty(), "WASTE", record.getWasteNo(), cmd.getOperatorEmpId(),
					"报损 " + record.getWasteNo());
		}
		return record.getId();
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

	@Override
	@Transactional(rollbackFor = Exception.class)
	public com.fci.stk.api.BatchSummaryVO createBatchForReceipt(com.fci.stk.api.BatchCreateCmd cmd) {
		Instant now = Instant.now();
		TBatch batch = new TBatch();
		batch.setBatchNo(nextBatchNo(cmd));
		batch.setSkuId(cmd.getSkuId());
		batch.setStoreId(cmd.getStoreId());
		batch.setShelfPositionId(cmd.getShelfPositionId());
		batch.setReceiptId(cmd.getReceiptId());
		batch.setPoId(cmd.getPoId());
		batch.setSupplierId(cmd.getSupplierId());
		batch.setGrade(cmd.getGrade());
		batch.setInQty(cmd.getInQty());
		batch.setAvailableQty(cmd.getInQty());
		batch.setLockedQty(BigDecimal.ZERO);
		batch.setSoldQty(BigDecimal.ZERO);
		batch.setWasteQty(BigDecimal.ZERO);
		batch.setProductionDate(cmd.getProductionDate());
		batch.setExpireDate(cmd.getExpireDate());
		batch.setRemainingDays((int) ChronoUnit.DAYS.between(LocalDate.now(), cmd.getExpireDate()));
		batch.setNearExpiryFlag((byte) (batch.getRemainingDays() <= 3 ? 1 : 0));
		batch.setStatus((byte) 0);
		if (cmd.getCostPrice() != null) {
			batch.setCostPrice(cmd.getCostPrice());
		}
		batch.setCreateTime(now);
		batch.setUpdateTime(now);
		batch.setIsDeleted((byte) 0);
		batchRepository.save(batch);
		return toSummary(batch);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void stockInFromReceipt(com.fci.stk.api.StockAdjustCmd cmd) {
		Instant now = Instant.now();
		TBatch batch = cmd.getBatchId() == null ? null
				: batchRepository.findById(cmd.getBatchId())
					.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		BigDecimal before = BigDecimal.ZERO;
		if (batch != null) {
			before = batch.getAvailableQty();
			batch.setAvailableQty(batch.getAvailableQty().add(cmd.getChangeQty()));
			batch.setInQty(batch.getInQty().add(cmd.getChangeQty()));
			batch.setUpdateTime(now);
			batchRepository.save(batch);
		}
		TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(cmd.getSkuId(), cmd.getStoreId())
			.orElseGet(() -> {
				TInventory created = new TInventory();
				created.setSkuId(cmd.getSkuId());
				created.setStoreId(cmd.getStoreId());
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
		inventory.setWarehouseQty(inventory.getWarehouseQty().add(cmd.getChangeQty()));
		inventory.setShelfQty(inventory.getShelfQty().add(cmd.getChangeQty()));
		inventory.setUpdateTime(now);
		inventoryRepository.save(inventory);
		writeLog(cmd.getSkuId(), cmd.getStoreId(), cmd.getBatchId(), cmd.getChangeType() == null ? (byte) 1
				: cmd.getChangeType(), before, cmd.getChangeQty(), before.add(cmd.getChangeQty()), cmd.getRefType(),
				cmd.getRefNo(), cmd.getOperatorEmpId(), cmd.getRemark());
	}

	private com.fci.stk.api.BatchSummaryVO toSummary(TBatch batch) {
		com.fci.stk.api.BatchSummaryVO vo = new com.fci.stk.api.BatchSummaryVO();
		vo.setId(batch.getId());
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setStoreId(batch.getStoreId());
		vo.setSupplierId(batch.getSupplierId());
		vo.setGrade(batch.getGrade());
		vo.setInQty(batch.getInQty());
		vo.setAvailableQty(batch.getAvailableQty());
		vo.setExpireDate(batch.getExpireDate());
		vo.setRemainingDays(batch.getRemainingDays());
		vo.setStatus(batch.getStatus());
		return vo;
	}

	private String nextBatchNo(com.fci.stk.api.BatchCreateCmd cmd) {
		// 批次号＝B + yyMMdd + SKU(3位) + 序号(4位)，共 14 位（≤18）
		String seq = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
		return "B" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"))
				+ String.format("%03d", cmd.getSkuId() % 1000) + seq;
	}

}