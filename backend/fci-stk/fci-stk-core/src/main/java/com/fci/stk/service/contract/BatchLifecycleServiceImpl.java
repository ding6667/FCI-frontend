package com.fci.stk.service.contract;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.stk.api.BatchSummaryVO;
import com.fci.stk.dto.BatchTraceVO;
import com.fci.pur.api.PurchaseOrderSummaryVO;
import com.fci.pur.api.ReceiptSummaryVO;
import com.fci.pur.api.RemotePurchaseService;
import com.fci.pur.api.SupplierSummaryVO;
import com.fci.stk.entity.TBatch;
import com.fci.stk.entity.TInventoryLock;
import com.fci.stk.repository.BatchRepository;
import com.fci.stk.repository.InventoryLockRepository;
import com.fci.stk.repository.InventoryLogRepository;
import com.fci.stk.repository.StocktakeItemRepository;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 批次生命周期契约实现（BatchService 方法级契约、BR-05/BR-11/BR-12/BR-13）。
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class BatchLifecycleServiceImpl implements BatchLifecycleService {

	private static final int DEFAULT_NEAR_EXPIRY_DAYS = 3;

	private static final byte STATUS_IN_STOCK = 0;

	private static final byte STATUS_NEAR_EXPIRY = 1;

	private static final byte STATUS_STOP_SALE = 3;

	private final BatchRepository batchRepository;

	private final InventoryLockRepository lockRepository;

	private final InventoryLogRepository inventoryLogRepository;

	private final StocktakeItemRepository stocktakeItemRepository;

	private final RemotePurchaseService remotePurchaseService;

	@Override
	public List<BatchSummaryVO> listByExpiry(Long skuId, Long storeId) {
		return batchRepository.findBySkuIdAndStoreIdOrderByExpireDateAsc(skuId, storeId)
			.stream()
			.filter(batch -> batch.getStatus() != STATUS_STOP_SALE)
			.map(this::toSummary)
			.toList();
	}

	@Override
	public List<BatchSummaryVO> scanNearExpiry(Long storeId) {
		// TODO(ART 商品域)：临期阈值按品类配置（REQ-PROD-002 分类属性），当前统一 3 天
		return batchRepository
			.findByStoreIdAndRemainingDaysLessThanEqualOrderByExpireDateAsc(storeId, DEFAULT_NEAR_EXPIRY_DAYS)
			.stream()
			.filter(batch -> batch.getStatus() == STATUS_IN_STOCK || batch.getStatus() == STATUS_NEAR_EXPIRY)
			.map(this::toSummary)
			.toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public int refreshRemainingDays() {
		LocalDate today = LocalDate.now();
		int updated = 0;
		for (TBatch batch : batchRepository.findAll()) {
			if (batch.getStatus() == STATUS_STOP_SALE) {
				continue;
			}
			int remaining = (int) java.time.temporal.ChronoUnit.DAYS.between(today, batch.getExpireDate());
			byte flag = remaining <= DEFAULT_NEAR_EXPIRY_DAYS ? (byte) 1 : (byte) 0;
			if (batch.getRemainingDays() != remaining || batch.getNearExpiryFlag() != flag) {
				batch.setRemainingDays(remaining);
				batch.setNearExpiryFlag(flag);
				batch.setUpdateTime(Instant.now());
				if (flag == 1 && batch.getStatus() == STATUS_IN_STOCK) {
					batch.setStatus(STATUS_NEAR_EXPIRY);
				}
				batchRepository.save(batch);
				updated++;
			}
		}
		return updated;
	}

	@Override
	public BatchTraceVO traceBatch(String batchNo) {
		if (StrUtil.isBlank(batchNo)) {
			throw new BizException(ErrorCode.COMMON_400, "批次号不能为空");
		}
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在：" + batchNo));
		BatchTraceVO vo = new BatchTraceVO();
		vo.setBatchId(batch.getId());
		vo.setBatchNo(batch.getBatchNo());
		vo.setSkuId(batch.getSkuId());
		vo.setStoreId(batch.getStoreId());
		vo.setStatus(batch.getStatus());

		// BR-12 上游追溯：跨域调用 fci-pur（Feign，摘要字段以 Map 透传）
		if (batch.getSupplierId() != null) {
			SupplierSummaryVO supplier = remotePurchaseService.getSupplier(batch.getSupplierId());
			vo.setSupplier(toMap(supplier));
		}
		if (batch.getReceiptId() != null) {
			ReceiptSummaryVO receipt = remotePurchaseService.getReceipt(batch.getReceiptId());
			vo.setReceipt(toMap(receipt));
		}
		if (batch.getPoId() != null) {
			PurchaseOrderSummaryVO po = remotePurchaseService.getPurchaseOrder(batch.getPoId());
			vo.setPurchaseOrder(toMap(po));
		}
		vo.setAffectedOrderIds(lockRepository.findByBatchId(batch.getId())
			.stream()
			.map(TInventoryLock::getOrderId)
			.distinct()
			.toList());
		return vo;
	}

	@Override
	public List<Long> listAffectedOrders(String batchNo) {
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在：" + batchNo));
		return lockRepository.findByBatchId(batch.getId())
			.stream()
			.map(TInventoryLock::getOrderId)
			.distinct()
			.toList();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void markStopSale(String batchNo, String reason) {
		TBatch batch = batchRepository.findByBatchNo(batchNo)
			.orElseThrow(() -> new BizException("BAT_001", "批次不存在：" + batchNo));
		if (batch.getStatus() != STATUS_IN_STOCK && batch.getStatus() != STATUS_NEAR_EXPIRY
				&& batch.getStatus() != 2) {
			throw new BizException("BAT_002", "批次状态不允许停售：" + batch.getStatus());
		}
		batch.setStatus(STATUS_STOP_SALE);
		batch.setUpdateTime(Instant.now());
		batchRepository.save(batch);
		// TODO(OMP 渠道域)：停售触发渠道下架（BR-18 保守下发），经渠道同步服务为 TODO 占位
	}

	private BatchSummaryVO toSummary(TBatch batch) {
		BatchSummaryVO vo = new BatchSummaryVO();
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

	private Map<String, Object> toMap(Object value) {
		if (value == null) {
			return null;
		}
		return JSONUtil.parseObj(JSONUtil.toJsonStr(value));
	}

}