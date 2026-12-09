package com.fci.pur.repository;

import com.fci.pur.entity.TPurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseOrderItemRepository extends JpaRepository<TPurchaseOrderItem, Long> {

	List<TPurchaseOrderItem> findByPoId(Long poId);

	List<TPurchaseOrderItem> findBySkuId(Long skuId);

}