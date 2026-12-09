package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.StocktakeItemCmd;
import com.fci.stk.dto.StocktakeItemVO;
import com.fci.stk.dto.StocktakeSaveCmd;
import com.fci.stk.dto.StocktakeVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.StocktakeItemRepository;
import com.fci.stk.repository.StocktakeRepository;
import com.fci.stk.service.StocktakeService;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TStocktake;
import com.fci.stk.entity.TStocktakeItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 盘点单实现（单头+明细）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class StocktakeServiceImpl implements StocktakeService {

	private final StocktakeRepository stocktakeRepository;

	private final StocktakeItemRepository stocktakeItemRepository;

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(StocktakeSaveCmd cmd) {
		stocktakeRepository.findByStocktakeNo(cmd.getStocktakeNo())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "盘点单号已存在"); });

		Instant now = Instant.now();
		TStocktake stocktake = new TStocktake();
		stocktake.setStocktakeNo(cmd.getStocktakeNo());
		stocktake.setStoreId(cmd.getStoreId());
		stocktake.setStocktakeType(cmd.getStocktakeType() == null ? (byte) 1 : cmd.getStocktakeType());
		stocktake.setScopeJson(cmd.getScopeJson());
		stocktake.setPlanDate(cmd.getPlanDate());
		stocktake.setDiffCount(0);
		stocktake.setDiffAmount(BigDecimal.ZERO);
		stocktake.setOperatorEmpId(cmd.getOperatorEmpId());
		stocktake.setStatus((byte) 0);
		stocktake.setCreateTime(now);
		stocktake.setUpdateTime(now);
		stocktake.setIsDeleted((byte) 0);
		stocktakeRepository.save(stocktake);

		// 明细逐条保存，差异量＝实盘-账面，差异金额按批次成本折算
		int diffCount = 0;
		BigDecimal diffAmount = BigDecimal.ZERO;
		for (StocktakeItemCmd itemCmd : cmd.getItems()) {
			TBatch batch = batchRepository.findById(itemCmd.getBatchId())
					.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在："
							+ itemCmd.getBatchId()));
			TStocktakeItem item = new TStocktakeItem();
			item.setStocktake(stocktake);
			item.setSkuId(itemCmd.getSkuId());
			item.setBatch(batch);
			item.setShelfPositionId(itemCmd.getShelfPositionId());
			item.setBookQty(itemCmd.getBookQty());
			item.setRealQty(itemCmd.getRealQty());
			BigDecimal diffQty = itemCmd.getRealQty().subtract(itemCmd.getBookQty());
			item.setDiffQty(diffQty);
			item.setUnitCost(batch.getCostPrice());
			BigDecimal itemDiffAmount = batch.getCostPrice() == null
					? BigDecimal.ZERO : diffQty.multiply(batch.getCostPrice());
			item.setDiffAmount(itemDiffAmount);
			item.setReason(itemCmd.getReason());
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted((byte) 0);
			stocktakeItemRepository.save(item);
			stocktake.getStocktakeItems().add(item);
			if (diffQty.signum() != 0) {
				diffCount++;
				diffAmount = diffAmount.add(itemDiffAmount);
			}
		}
		stocktake.setDiffCount(diffCount);
		stocktake.setDiffAmount(diffAmount);
		stocktakeRepository.save(stocktake);
		return stocktake.getId();
	}

	@Override
	public StocktakeVO getById(Long id) {
		TStocktake stocktake = stocktakeRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "盘点单不存在"));
		List<TStocktakeItem> items = stocktakeItemRepository.findByStocktake_Id(id);
		return toVO(stocktake, items);
	}

	@Override
	public List<StocktakeVO> listByStore(Long storeId) {
		return stocktakeRepository.findByStoreIdOrderByCreateTimeDesc(storeId).stream()
				.map(stocktake -> toVO(stocktake, List.of())).toList();
	}

	@Override
	public List<StocktakeVO> listByStatus(Byte status) {
		return stocktakeRepository.findByStatusOrderByCreateTimeDesc(status).stream()
				.map(stocktake -> toVO(stocktake, List.of())).toList();
	}

	private StocktakeVO toVO(TStocktake stocktake, List<TStocktakeItem> items) {
		StocktakeVO vo = new StocktakeVO();
		vo.setId(stocktake.getId());
		vo.setStocktakeNo(stocktake.getStocktakeNo());
		vo.setStoreId(stocktake.getStoreId());
		vo.setStocktakeType(stocktake.getStocktakeType());
		vo.setScopeJson(stocktake.getScopeJson());
		vo.setPlanDate(stocktake.getPlanDate());
		vo.setStartTime(stocktake.getStartTime());
		vo.setEndTime(stocktake.getEndTime());
		vo.setDiffCount(stocktake.getDiffCount());
		vo.setDiffAmount(stocktake.getDiffAmount());
		vo.setOperatorEmpId(stocktake.getOperatorEmpId());
		vo.setCheckerEmpId(stocktake.getCheckerEmpId());
		vo.setApprovalId(stocktake.getApprovalId());
		vo.setStatus(stocktake.getStatus());
		vo.setCreateTime(stocktake.getCreateTime());
		vo.setUpdateTime(stocktake.getUpdateTime());
		vo.setItems(items.stream().map(this::toItemVO).toList());
		return vo;
	}

	private StocktakeItemVO toItemVO(TStocktakeItem item) {
		StocktakeItemVO vo = new StocktakeItemVO();
		vo.setId(item.getId());
		vo.setSkuId(item.getSkuId());
		vo.setBatchId(item.getBatch().getId());
		vo.setShelfPositionId(item.getShelfPositionId());
		vo.setBookQty(item.getBookQty());
		vo.setRealQty(item.getRealQty());
		vo.setDiffQty(item.getDiffQty());
		vo.setUnitCost(item.getUnitCost());
		vo.setDiffAmount(item.getDiffAmount());
		vo.setReason(item.getReason());
		vo.setHandleType(item.getHandleType());
		return vo;
	}

}