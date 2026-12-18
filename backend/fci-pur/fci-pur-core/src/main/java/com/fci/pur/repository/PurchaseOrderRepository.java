package com.fci.pur.repository;

import com.fci.pur.entity.TPurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<TPurchaseOrder, Long> {

	Optional<TPurchaseOrder> findByPoNo(String poNo);

	Page<TPurchaseOrder> findByStatus(Byte status, Pageable pageable);

	Page<TPurchaseOrder> findBySupplierId(Long supplierId, Pageable pageable);

	Page<TPurchaseOrder> findByStoreId(Long storeId, Pageable pageable);

}