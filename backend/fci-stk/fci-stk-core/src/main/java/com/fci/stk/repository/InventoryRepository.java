package com.fci.stk.repository;

import com.fci.stk.entity.TInventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<TInventory, Long> {

    Optional<TInventory> findBySkuIdAndStoreId(Long skuId, Long storeId);

    List<TInventory> findByStoreId(Long storeId);

    List<TInventory> findByStoreIdAndWarnFlag(Long storeId, Byte warnFlag);
}