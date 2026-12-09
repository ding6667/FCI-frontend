package com.fci.employee.repository;

import com.fci.employee.entity.EmployeeRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface EmployeeRoleRepository extends JpaRepository<EmployeeRole, Long> {

    List<EmployeeRole> findAllByEmployeeId(Long employeeId);

    List<EmployeeRole> findAllByEmployeeIdIn(Collection<Long> employeeIds);

    List<EmployeeRole> findAllByRoleId(Long roleId);

    List<EmployeeRole> findAllByRoleIdIn(Collection<Long> roleIds);

    long countByRoleId(Long roleId);

    boolean existsByEmployeeIdAndRoleId(Long employeeId, Long roleId);

    @Modifying
    @Query("update EmployeeRole e set e.isDeleted = 1 where e.employeeId = :employeeId")
    int softDeleteByEmployeeId(@Param("employeeId") Long employeeId);

    @Modifying
    @Query("update EmployeeRole e set e.isDeleted = 1 where e.id = :id")
    int softDeleteById(@Param("id") Long id);
}