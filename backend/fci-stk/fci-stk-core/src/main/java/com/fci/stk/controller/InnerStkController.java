package com.fci.stk.controller;


import com.fci.stk.api.BatchCreateCmd;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.api.StockAdjustCmd;
import com.fci.stk.entity.TInventory;
import com.fci.stk.repository.InventoryRepository;
import com.fci.stk.service.contract.StockContractService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 库存域内部接口，仅服务间调用（/inner/stk/**），实现
 * {@link RemoteStkBatchService} 契约，供 fci-pur 验收入库等消费。
 *
 * @author fci
 */
@RestController

@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerStkController {

	private final StockContractService stockContractService;

	private final InventoryRepository inventoryRepository;

	@PostMapping("/inner/stk/batch/create")
	@Operation(summary = "验收合格行生成批次（BR-12，批次号由库存域生成）")
	public BatchSummaryVO createBatch(@Valid @RequestBody BatchCreateCmd cmd) {
		return stockContractService.createBatchForReceipt(cmd);
	}

	@PostMapping("/inner/stk/batch/stock-in")
	@Operation(summary = "批次入库并写库存流水（t_inventory_log type=1）")
	public void stockIn(@Valid @RequestBody StockAdjustCmd cmd) {
		stockContractService.stockInFromReceipt(cmd);
	}

	@GetMapping("/inner/stk/inventory")
	@Operation(summary = "按 SKU×门店查询库存汇总（补货建议引用）")
	public Map<String, Object> getInventory(
			@RequestParam("skuId") Long skuId, @RequestParam("storeId") Long storeId) {
		TInventory inventory = inventoryRepository.findBySkuIdAndStoreId(skuId, storeId).orElse(null);
		if (inventory == null) {
			return null;
		}
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("skuId", inventory.getSkuId());
		data.put("storeId", inventory.getStoreId());
		data.put("warehouseQty", inventory.getWarehouseQty());
		data.put("shelfQty", inventory.getShelfQty());
		data.put("frozenQty", inventory.getFrozenQty());
		data.put("availableQty", inventory.getShelfQty().subtract(inventory.getFrozenQty()));
		data.put("inTransitQty", inventory.getInTransitQty());
		data.put("safetyQty", inventory.getSafetyQty());
		data.put("warnFlag", inventory.getWarnFlag());
		return data;
	}


}