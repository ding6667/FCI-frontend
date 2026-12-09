package com.fci.stk.repository;

import com.fci.stk.entity.TBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<TBatch, Long> {

    Optional<TBatch> findByBatchNo(String batchNo);

    List<TBatch> findByStoreIdOrderByExpireDateAsc(Long storeId);

    List<TBatch> findBySkuIdAndStoreIdOrderByExpireDateAsc(Long skuId, Long storeId);

    List<TBatch> findByStoreIdAndStatusOrderByExpireDateAsc(Long storeId, Byte status);

    List<TBatch> findBySkuIdAndStoreIdAndStatusOrderByRemainingDaysAsc(Long skuId, Long storeId, Byte status);

    List<TBatch> findByStoreIdAndRemainingDaysLessThanEqualOrderByExpireDateAsc(Long storeId, Integer remainingDays);

    List<TBatch> findBySkuIdAndStoreIdAndAvailableQtyGreaterThan(Long skuId, Long storeId,
            java.math.BigDecimal availableQty);

    Optional<TBatch> findByBatchNoAndStoreId(String batchNo, Long storeId);
}