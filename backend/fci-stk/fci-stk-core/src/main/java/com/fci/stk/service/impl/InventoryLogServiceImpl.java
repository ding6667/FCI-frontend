package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.InventoryLogCmd;
import com.fci.stk.dto.InventoryLogVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.service.InventoryLogService;
import com.fci.stk.entity.TInventoryLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 库存变动流水实现（审计与BI数据源）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class InventoryLogServiceImpl implements InventoryLogService {

	private final InventoryLogRepository logRepository;

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(InventoryLogCmd cmd) {
		TInventoryLog log = new TInventoryLog();
		log.setSkuId(cmd.getSkuId());
		log.setStoreId(cmd.getStoreId());
		if (cmd.getBatchId() != null) {
			log.setBatch(batchRepository.findById(cmd.getBatchId())
					.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在")));
		}
		log.setChangeType(cmd.getChangeType());
		log.setBeforeQty(cmd.getBeforeQty());
		log.setChangeQty(cmd.getChangeQty());
		log.setAfterQty(cmd.getAfterQty());
		log.setRefType(cmd.getRefType());
		log.setRefNo(cmd.getRefNo());
		log.setOperatorEmpId(cmd.getOperatorEmpId());
		log.setRemark(cmd.getRemark());
		log.setCreateTime(java.time.Instant.now());
		logRepository.save(log);
		return log.getId();
	}

	@Override
	public List<InventoryLogVO> listBySku(Long skuId) {
		return logRepository.findBySkuIdOrderByCreateTimeDesc(skuId).stream().map(this::toVO).toList();
	}

	@Override
	public List<InventoryLogVO> listByStore(Long storeId, Byte changeType) {
		List<TInventoryLog> logs = changeType == null
				? logRepository.findByStoreIdOrderByCreateTimeDesc(storeId)
				: logRepository.findByStoreIdAndChangeTypeOrderByCreateTimeDesc(storeId, changeType);
		return logs.stream().map(this::toVO).toList();
	}

	private InventoryLogVO toVO(TInventoryLog log) {
		InventoryLogVO vo = new InventoryLogVO();
		vo.setId(log.getId());
		vo.setSkuId(log.getSkuId());
		vo.setStoreId(log.getStoreId());
		vo.setBatchId(log.getBatch() == null ? null : log.getBatch().getId());
		vo.setChangeType(log.getChangeType());
		vo.setBeforeQty(log.getBeforeQty());
		vo.setChangeQty(log.getChangeQty());
		vo.setAfterQty(log.getAfterQty());
		vo.setRefType(log.getRefType());
		vo.setRefNo(log.getRefNo());
		vo.setOperatorEmpId(log.getOperatorEmpId());
		vo.setRemark(log.getRemark());
		vo.setCreateTime(log.getCreateTime());
		return vo;
	}

}