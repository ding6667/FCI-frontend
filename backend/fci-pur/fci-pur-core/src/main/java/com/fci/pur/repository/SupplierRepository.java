package com.fci.pur.repository;

import com.fci.pur.entity.TSupplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<TSupplier, Long> {

	Optional<TSupplier> findBySupplierCode(String supplierCode);

	List<TSupplier> findByCoopStatusAndAuditStatus(Byte coopStatus, Byte auditStatus);

	List<TSupplier> findBySupplierNameContaining(String keyword);

}