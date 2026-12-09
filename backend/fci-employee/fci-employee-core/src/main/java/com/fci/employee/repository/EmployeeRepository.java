package com.fci.employee.repository;

import com.fci.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findFirstByLoginNameOrEmpNoOrPhone(String loginName, String empNo, String phone);

    boolean existsByEmpNo(String empNo);

    boolean existsByPhone(String phone);

    boolean existsByLoginName(String loginName);

    List<Employee> findAllByStoreId(Long storeId);

    List<Employee> findAllByStatusAndStoreIdAndApprovalLimitGreaterThanEqualOrderByApprovalLimitAscIdAsc(
            Integer status, Long storeId, BigDecimal approvalLimit);

    List<Employee> findAllByIdInAndStatusAndApprovalLimitGreaterThanEqualOrderByApprovalLimitAscIdAsc(
            Collection<Long> ids, Integer status, BigDecimal approvalLimit);
}