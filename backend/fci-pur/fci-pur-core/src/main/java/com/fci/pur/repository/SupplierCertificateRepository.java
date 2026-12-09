package com.fci.pur.repository;

import com.fci.pur.entity.TSupplierCertificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SupplierCertificateRepository extends JpaRepository<TSupplierCertificate, Long> {

	List<TSupplierCertificate> findBySupplierId(Long supplierId);

	List<TSupplierCertificate> findBySupplierIdInAndCertTypeIn(List<Long> supplierIds, List<String> certTypes);

	List<TSupplierCertificate> findByValidToBetween(LocalDate from, LocalDate to);

	List<TSupplierCertificate> findBySupplierIdAndCertType(Long supplierId, String certType);

}