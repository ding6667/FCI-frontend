package com.fci.employee.repository;

import com.fci.employee.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByOrderBySortOrderAscIdAsc();

    List<Permission> findAllByIdIn(Collection<Long> ids);
}