package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.WasteRecordSaveCmd;
import com.fci.stk.dto.WasteRecordVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.WasteRecordRepository;
import com.fci.stk.service.WasteRecordService;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TWasteRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 报损与转制果切记录实现（BR-05/BR-14）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class WasteRecordServiceImpl implements WasteRecordService {

	private static final Byte HANDLE_STATUS_PENDING = (byte) 0;

	private final WasteRecordRepository wasteRecordRepository;

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(WasteRecordSaveCmd cmd) {
		wasteRecordRepository.findByWasteNo(cmd.getWasteNo())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "报损单号已存在"); });
		if (cmd.getWasteQty().signum() <= 0) {
			throw new BizException(ErrorCode.COMMON_400, "损耗数量必须大于0");
		}
		TBatch batch = batchRepository.findById(cmd.getBatchId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在"));
		if (batch.getAvailableQty().compareTo(cmd.getWasteQty()) < 0) {
			throw new BizException(ErrorCode.COMMON_400, "批次可用量不足，无法报损");
		}

		// 同步批次损耗量与可售量
		batch.setWasteQty(batch.getWasteQty().add(cmd.getWasteQty()));
		batch.setAvailableQty(batch.getAvailableQty().subtract(cmd.getWasteQty()));
		batch.setUpdateTime(Instant.now());
		batchRepository.save(batch);

		// 损耗金额按批次成本折算（进入BI损耗率分子）
		BigDecimal unitCost = batch.getCostPrice() == null ? BigDecimal.ZERO : batch.getCostPrice();
		TWasteRecord record = new TWasteRecord();
		record.setWasteNo(cmd.getWasteNo());
		record.setStoreId(cmd.getStoreId());
		record.setSkuId(cmd.getSkuId());
		record.setBatch(batch);
		record.setTargetSkuId(cmd.getTargetSkuId());
		record.setWasteType(cmd.getWasteType());
		record.setWasteQty(cmd.getWasteQty());
		record.setNetWeight(cmd.getNetWeight());
		record.setUnitCost(unitCost);
		record.setWasteAmount(unitCost.multiply(cmd.getWasteQty()));
		record.setReasonCode(cmd.getReasonCode());
		record.setEvidenceUrl(cmd.getEvidenceUrl());
		record.setApprovalId(cmd.getApprovalId());
		record.setOperatorEmpId(cmd.getOperatorEmpId());
		record.setOccurTime(cmd.getOccurTime());
		record.setHandleStatus(HANDLE_STATUS_PENDING);
		Instant now = Instant.now();
		record.setCreateTime(now);
		record.setUpdateTime(now);
		record.setIsDeleted((byte) 0);
		wasteRecordRepository.save(record);
		return record.getId();
	}

	@Override
	public WasteRecordVO getById(Long id) {
		TWasteRecord record = wasteRecordRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "报损记录不存在"));
		return toVO(record);
	}

	@Override
	public List<WasteRecordVO> listByStore(Long storeId) {
		return wasteRecordRepository.findByStoreIdOrderByOccurTimeDesc(storeId).stream()
				.map(this::toVO).toList();
	}

	@Override
	public List<WasteRecordVO> listByStoreAndType(Long storeId, Byte wasteType) {
		return wasteRecordRepository.findByStoreIdAndWasteTypeOrderByOccurTimeDesc(storeId, wasteType)
				.stream().map(this::toVO).toList();
	}

	private WasteRecordVO toVO(TWasteRecord record) {
		WasteRecordVO vo = new WasteRecordVO();
		vo.setId(record.getId());
		vo.setWasteNo(record.getWasteNo());
		vo.setStoreId(record.getStoreId());
		vo.setSkuId(record.getSkuId());
		vo.setBatchId(record.getBatch().getId());
		vo.setTargetSkuId(record.getTargetSkuId());
		vo.setWasteType(record.getWasteType());
		vo.setWasteQty(record.getWasteQty());
		vo.setNetWeight(record.getNetWeight());
		vo.setUnitCost(record.getUnitCost());
		vo.setWasteAmount(record.getWasteAmount());
		vo.setReasonCode(record.getReasonCode());
		vo.setEvidenceUrl(record.getEvidenceUrl());
		vo.setApprovalId(record.getApprovalId());
		vo.setOperatorEmpId(record.getOperatorEmpId());
		vo.setOccurTime(record.getOccurTime());
		vo.setHandleStatus(record.getHandleStatus());
		vo.setCreateTime(record.getCreateTime());
		vo.setUpdateTime(record.getUpdateTime());
		return vo;
	}

}