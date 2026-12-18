package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.TransferItemCmd;
import com.fci.stk.dto.TransferItemVO;
import com.fci.stk.dto.TransferOrderSaveCmd;
import com.fci.stk.dto.TransferOrderVO;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.TransferItemRepository;
import com.fci.stk.repository.TransferOrderRepository;
import com.fci.stk.service.TransferOrderService;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TTransferItem;
import com.fci.stk.entity.TTransferOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 库存调拨单实现（单头+明细）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class TransferOrderServiceImpl implements TransferOrderService {

	private final TransferOrderRepository transferOrderRepository;

	private final TransferItemRepository transferItemRepository;

	private final BatchRepository batchRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(TransferOrderSaveCmd cmd) {
		transferOrderRepository.findByTransferNo(cmd.getTransferNo())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "调拨单号已存在"); });
		if (cmd.getFromStoreId().equals(cmd.getToStoreId())) {
			throw new BizException(ErrorCode.COMMON_400, "调出与调入门店不能相同");
		}

		Instant now = Instant.now();
		TTransferOrder order = new TTransferOrder();
		order.setTransferNo(cmd.getTransferNo());
		order.setFromStoreId(cmd.getFromStoreId());
		order.setToStoreId(cmd.getToStoreId());
		order.setTransferType(cmd.getTransferType() == null ? (byte) 1 : cmd.getTransferType());
		order.setApplyReason(cmd.getApplyReason());
		order.setApplyEmpId(cmd.getApplyEmpId());
		order.setTotalApplyQty(BigDecimal.ZERO);
		order.setTotalOutQty(BigDecimal.ZERO);
		order.setTotalInQty(BigDecimal.ZERO);
		order.setDiffQty(BigDecimal.ZERO);
		order.setStatus((byte) 0);
		order.setCreateTime(now);
		order.setUpdateTime(now);
		order.setIsDeleted((byte) 0);
		transferOrderRepository.save(order);

		// 明细逐条保存，并同步双向关联
		BigDecimal totalApplyQty = BigDecimal.ZERO;
		for (TransferItemCmd itemCmd : cmd.getItems()) {
			TBatch batch = batchRepository.findById(itemCmd.getBatchId())
					.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "批次不存在："
							+ itemCmd.getBatchId()));
			TTransferItem item = new TTransferItem();
			item.setTransferOrder(order);
			item.setSkuId(itemCmd.getSkuId());
			item.setBatch(batch);
			item.setApplyQty(itemCmd.getApplyQty());
			item.setOutQty(itemCmd.getOutQty() == null ? BigDecimal.ZERO : itemCmd.getOutQty());
			item.setInQty(itemCmd.getInQty() == null ? BigDecimal.ZERO : itemCmd.getInQty());
			item.setDiffQty(itemCmd.getDiffQty() == null ? BigDecimal.ZERO : itemCmd.getDiffQty());
			item.setCostPrice(itemCmd.getCostPrice() == null ? batch.getCostPrice() : itemCmd.getCostPrice());
			item.setDiffReason(itemCmd.getDiffReason());
			item.setHandleType(itemCmd.getHandleType());
			item.setCreateTime(now);
			item.setUpdateTime(now);
			item.setIsDeleted((byte) 0);
			transferItemRepository.save(item);
			order.getTransferItems().add(item);
			totalApplyQty = totalApplyQty.add(itemCmd.getApplyQty());
		}
		order.setTotalApplyQty(totalApplyQty);
		transferOrderRepository.save(order);
		return order.getId();
	}

	@Override
	public TransferOrderVO getById(Long id) {
		TTransferOrder order = transferOrderRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "调拨单不存在"));
		List<TTransferItem> items = transferItemRepository.findByTransferOrder_Id(id);
		return toVO(order, items);
	}

	@Override
	public List<TransferOrderVO> listByFromStore(Long fromStoreId) {
		return transferOrderRepository.findByFromStoreIdOrderByCreateTimeDesc(fromStoreId).stream()
				.map(order -> toVO(order, List.of())).toList();
	}

	@Override
	public List<TransferOrderVO> listByStatus(Byte status) {
		return transferOrderRepository.findByStatusOrderByCreateTimeDesc(status).stream()
				.map(order -> toVO(order, List.of())).toList();
	}

	private TransferOrderVO toVO(TTransferOrder order, List<TTransferItem> items) {
		TransferOrderVO vo = new TransferOrderVO();
		vo.setId(order.getId());
		vo.setTransferNo(order.getTransferNo());
		vo.setFromStoreId(order.getFromStoreId());
		vo.setToStoreId(order.getToStoreId());
		vo.setTransferType(order.getTransferType());
		vo.setApplyReason(order.getApplyReason());
		vo.setApplyEmpId(order.getApplyEmpId());
		vo.setApprovalId(order.getApprovalId());
		vo.setTotalApplyQty(order.getTotalApplyQty());
		vo.setTotalOutQty(order.getTotalOutQty());
		vo.setTotalInQty(order.getTotalInQty());
		vo.setDiffQty(order.getDiffQty());
		vo.setCarrier(order.getCarrier());
		vo.setOutTime(order.getOutTime());
		vo.setInTime(order.getInTime());
		vo.setDeadline(order.getDeadline());
		vo.setStatus(order.getStatus());
		vo.setCreateTime(order.getCreateTime());
		vo.setUpdateTime(order.getUpdateTime());
		vo.setItems(items.stream().map(this::toItemVO).toList());
		return vo;
	}

	private TransferItemVO toItemVO(TTransferItem item) {
		TransferItemVO vo = new TransferItemVO();
		vo.setId(item.getId());
		vo.setSkuId(item.getSkuId());
		vo.setBatchId(item.getBatch().getId());
		vo.setApplyQty(item.getApplyQty());
		vo.setOutQty(item.getOutQty());
		vo.setInQty(item.getInQty());
		vo.setDiffQty(item.getDiffQty());
		vo.setCostPrice(item.getCostPrice());
		vo.setDiffReason(item.getDiffReason());
		vo.setHandleType(item.getHandleType());
		return vo;
	}

}