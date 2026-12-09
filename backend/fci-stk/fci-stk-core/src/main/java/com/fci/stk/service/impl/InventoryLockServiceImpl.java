package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.InventoryLockSaveCmd;
import com.fci.stk.dto.InventoryLockVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.service.InventoryLockService;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventoryLock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 库存锁定实现（BR-11 批次锁定、BR-16 T+10min 自动释放）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class InventoryLockServiceImpl implements InventoryLockService {

	private static final int RELEASE_DELAY_MINUTES = 10;

	private static final Byte STATUS_LOCKING = (byte) 0;

	private final InventoryLockRepository lockRepository;

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(InventoryLockSaveCmd cmd) {
		lockRepository.findByLockNo(cmd.getLockNo())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "锁定流水号已存在"); });
		if (cmd.getLockQty().signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "锁定量必须大于0");
		}
		TBatch batch = batchRepository.findById(cmd.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		if (batch.getAvailableQty().compareTo(cmd.getLockQty()) < 0) {
			throw new BizException(ErrorCode.COMMON_400, "批次可用量不足");
		}

		// 同步批次可售量与锁定量
		batch.setAvailableQty(batch.getAvailableQty().subtract(cmd.getLockQty()));
		batch.setLockedQty(batch.getLockedQty().add(cmd.getLockQty()));
		batch.setUpdateTime(Instant.now());
		batchRepository.save(batch);

		Instant now = Instant.now();
		TInventoryLock lock = new TInventoryLock();
		lock.setLockNo(cmd.getLockNo());
		lock.setOrderId(cmd.getOrderId());
		lock.setOrderNo(cmd.getOrderNo());
		lock.setBatch(batch);
		lock.setSkuId(batch.getSkuId());
		lock.setStoreId(batch.getStoreId());
		lock.setLockQty(cmd.getLockQty());
		lock.setReleasedQty(java.math.BigDecimal.ZERO);
		lock.setDeductedQty(java.math.BigDecimal.ZERO);
		lock.setLockTime(now);
		lock.setReleaseTime(now.plus(RELEASE_DELAY_MINUTES, ChronoUnit.MINUTES));
		lock.setStatus(STATUS_LOCKING);
		lock.setCreateTime(now);
		lock.setUpdateTime(now);
		lock.setIsDeleted((byte) 0);
		lockRepository.save(lock);
		return lock.getId();
	}

	@Override
	public InventoryLockVO getById(Long id) {
		TInventoryLock lock = lockRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "锁定记录不存在"));
		return toVO(lock);
	}

	@Override
	public List<InventoryLockVO> listByBatch(Long batchId) {
		return lockRepository.findByBatchId(batchId).stream().map(this::toVO).toList();
	}

	@Override
	public List<InventoryLockVO> listByStoreAndStatus(Long storeId, Byte status) {
		return lockRepository.findByStoreIdAndStatus(storeId, status).stream().map(this::toVO).toList();
	}

	private InventoryLockVO toVO(TInventoryLock lock) {
		InventoryLockVO vo = new InventoryLockVO();
		vo.setId(lock.getId());
		vo.setLockNo(lock.getLockNo());
		vo.setOrderId(lock.getOrderId());
		vo.setOrderNo(lock.getOrderNo());
		vo.setBatchId(lock.getBatch().getId());
		vo.setSkuId(lock.getSkuId());
		vo.setStoreId(lock.getStoreId());
		vo.setLockQty(lock.getLockQty());
		vo.setReleasedQty(lock.getReleasedQty());
		vo.setDeductedQty(lock.getDeductedQty());
		vo.setLockTime(lock.getLockTime());
		vo.setReleaseTime(lock.getReleaseTime());
		vo.setStatus(lock.getStatus());
		vo.setReleaseReason(lock.getReleaseReason());
		vo.setCreateTime(lock.getCreateTime());
		vo.setUpdateTime(lock.getUpdateTime());
		return vo;
	}

}