package com.fci.employee.repository;

import com.fci.employee.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long>, JpaSpecificationExecutor<Role> {

    Optional<Role> findFirstByRoleCode(String roleCode);

    List<Role> findAllByIdInAndStatus(Collection<Long> ids, Integer status);

    long countByIdInAndStatus(Collection<Long> ids, Integer status);

    @Modifying
    @Query("update Role r set r.isDeleted = 1 where r.id = :id")
    int softDeleteById(@Param("id") Long id);
}