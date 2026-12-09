package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.BatchSaveCmd;
import com.fci.stk.dto.BatchVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.service.BatchService;
import com.fci.stk.entity.TBatch;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 库存批次实现。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class BatchServiceImpl implements BatchService {

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(BatchSaveCmd cmd) {
		batchRepository.findByBatchNo(cmd.getBatchNo())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "批次号已存在"); });

		TBatch batch = new TBatch();
		batch.setBatchNo(cmd.getBatchNo());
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
		batch.setNearExpiryFlag((byte) 0);
		batch.setStatus((byte) 0);
		Instant now = Instant.now();
		batch.setCreateTime(now);
		batch.setUpdateTime(now);
		batch.setIsDeleted((byte) 0);
		batchRepository.save(batch);
		return batch.getId();
	}

	@Override
	public BatchVO getById(Long id) {
		TBatch batch = batchRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		return toVO(batch);
	}

	@Override
	public List<BatchVO> listByStore(Long storeId) {
		return batchRepository.findByStoreIdOrderByExpireDateAsc(storeId).stream().map(this::toVO).toList();
	}

	@Override
	public List<BatchVO> listBySkuAndStore(Long skuId, Long storeId) {
		return batchRepository.findBySkuIdAndStoreIdOrderByExpireDateAsc(skuId, storeId).stream()
				.map(this::toVO).toList();
	}

	private BatchVO toVO(TBatch batch) {
		BatchVO vo = new BatchVO();
		vo.setId(batch.getId());
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setStoreId(batch.getStoreId());
		vo.setShelfPositionId(batch.getShelfPositionId());
		vo.setReceiptId(batch.getReceiptId());
		vo.setPoId(batch.getPoId());
		vo.setSupplierId(batch.getSupplierId());
		vo.setGrade(batch.getGrade());
		vo.setInQty(batch.getInQty());
		vo.setAvailableQty(batch.getAvailableQty());
		vo.setLockedQty(batch.getLockedQty());
		vo.setSoldQty(batch.getSoldQty());
		vo.setWasteQty(batch.getWasteQty());
		vo.setProductionDate(batch.getProductionDate());
		vo.setExpireDate(batch.getExpireDate());
		vo.setRemainingDays(batch.getRemainingDays());
		vo.setNearExpiryFlag(batch.getNearExpiryFlag());
		vo.setDiscountRate(batch.getDiscountRate());
		vo.setCostPrice(batch.getCostPrice());
		vo.setStatus(batch.getStatus());
		vo.setCreateTime(batch.getCreateTime());
		vo.setUpdateTime(batch.getUpdateTime());
		return vo;
	}

}