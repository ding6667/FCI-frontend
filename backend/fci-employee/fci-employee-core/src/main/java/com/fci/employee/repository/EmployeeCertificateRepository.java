package com.fci.employee.repository;

import com.fci.employee.entity.EmployeeCertificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface EmployeeCertificateRepository extends JpaRepository<EmployeeCertificate, Long> {

    List<EmployeeCertificate> findAllByEmployeeIdOrderByValidToDesc(Long employeeId);

    long countByEmployeeIdAndCertTypeAndValidToGreaterThanEqual(
            Long employeeId, String certType, LocalDate validTo);

    long countByEmployeeIdAndCertType(Long employeeId, String certType);

    List<EmployeeCertificate> findAllByValidToBetweenOrderByValidToAsc(LocalDate from, LocalDate to);

    List<EmployeeCertificate> findAllByValidToBetweenAndEmployeeIdInOrderByValidToAsc(
            LocalDate from, LocalDate to, Collection<Long> employeeIds);
}