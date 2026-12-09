package com.fci.stk.repository;

import com.fci.stk.entity.TInventoryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryLogRepository extends JpaRepository<TInventoryLog, Long> {

    List<TInventoryLog> findBySkuIdOrderByCreateTimeDesc(Long skuId);

    List<TInventoryLog> findByStoreIdAndChangeTypeOrderByCreateTimeDesc(Long storeId, Byte changeType);

    List<TInventoryLog> findByStoreIdOrderByCreateTimeDesc(Long storeId);

    List<TInventoryLog> findByRefTypeAndRefNo(String refType, String refNo);

    List<TInventoryLog> findByStoreIdAndChangeTypeAndCreateTimeAfter(Long storeId, Byte changeType,
            java.time.Instant after);
}