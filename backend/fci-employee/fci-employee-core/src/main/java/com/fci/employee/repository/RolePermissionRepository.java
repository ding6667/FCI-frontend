package com.fci.employee.repository;

import com.fci.employee.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    List<RolePermission> findAllByRoleId(Long roleId);

    List<RolePermission> findAllByRoleIdIn(Collection<Long> roleIds);

    @Modifying
    @Query("delete from RolePermission rp where rp.roleId = :roleId")
    int physicalDeleteByRoleId(@Param("roleId") Long roleId);
}