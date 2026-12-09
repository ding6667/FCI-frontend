package com.fci.stk.service.impl;

import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.dto.InventorySaveCmd;
import com.fci.stk.dto.InventoryVO;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.service.InventoryService;
import com.fci.stk.entity.TInventory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 库存汇总实现（SKU×门店）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

	private static final Byte WARN_FLAG_NORMAL = (byte) 0;

	private final InventoryRepository inventoryRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(InventorySaveCmd cmd) {
		inventoryRepository.findBySkuIdAndStoreId(cmd.getSkuId(), cmd.getStoreId())
				.ifPresent(existing -> { throw new BizException(ErrorCode.COMMON_400, "该门店的SKU库存汇总已存在"); });

		TInventory inventory = new TInventory();
		inventory.setSkuId(cmd.getSkuId());
		inventory.setStoreId(cmd.getStoreId());
		inventory.setWarehouseQty(cmd.getWarehouseQty() == null ? BigDecimal.ZERO : cmd.getWarehouseQty());
		inventory.setShelfQty(cmd.getShelfQty() == null ? BigDecimal.ZERO : cmd.getShelfQty());
		inventory.setFrozenQty(BigDecimal.ZERO);
		inventory.setAvailableQty(inventory.getShelfQty().subtract(inventory.getFrozenQty()));
		inventory.setInTransitQty(BigDecimal.ZERO);
		inventory.setSafetyQty(cmd.getSafetyQty() == null ? BigDecimal.ZERO : cmd.getSafetyQty());
		inventory.setWarnFlag(WARN_FLAG_NORMAL);
		inventory.setLastCheckTime(null);
		inventory.setVersion(0);
		Instant now = Instant.now();
		inventory.setCreateTime(now);
		inventory.setUpdateTime(now);
		inventory.setIsDeleted((byte) 0);
		inventoryRepository.save(inventory);
		return inventory.getId();
	}

	@Override
	public InventoryVO getById(Long id) {
		TInventory inventory = inventoryRepository.findById(id)
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "库存汇总不存在"));
		return toVO(inventory);
	}

	@Override
	public InventoryVO getBySkuAndStore(Long skuId, Long storeId) {
		return inventoryRepository.findBySkuIdAndStoreId(skuId, storeId).map(this::toVO).orElse(null);
	}

	@Override
	public List<InventoryVO> listByStore(Long storeId) {
		return inventoryRepository.findByStoreId(storeId).stream().map(this::toVO).toList();
	}

	private InventoryVO toVO(TInventory inventory) {
		InventoryVO vo = new InventoryVO();
		vo.setId(inventory.getId());
		vo.setSkuId(inventory.getSkuId());
		vo.setStoreId(inventory.getStoreId());
		vo.setWarehouseQty(inventory.getWarehouseQty());
		vo.setShelfQty(inventory.getShelfQty());
		vo.setFrozenQty(inventory.getFrozenQty());
		vo.setAvailableQty(inventory.getAvailableQty());
		vo.setInTransitQty(inventory.getInTransitQty());
		vo.setSafetyQty(inventory.getSafetyQty());
		vo.setWarnFlag(inventory.getWarnFlag());
		vo.setLastCheckTime(inventory.getLastCheckTime());
		vo.setVersion(inventory.getVersion());
		vo.setCreateTime(inventory.getCreateTime());
		vo.setUpdateTime(inventory.getUpdateTime());
		return vo;
	}

}