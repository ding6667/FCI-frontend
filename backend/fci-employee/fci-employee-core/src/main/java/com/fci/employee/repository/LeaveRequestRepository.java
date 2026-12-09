package com.fci.employee.repository;

import com.fci.employee.entity.LeaveRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LeaveRequestRepository
        extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {

    List<LeaveRequest> findAllByStatusAndApprovalNoIsNotNullOrderByIdAsc(
            Integer status, Pageable pageable);

    @Modifying
    @Query("update LeaveRequest l set l.status = :target where l.id = :id and l.status = :expected")
    int updateStatusIfCurrent(@Param("id") Long id, @Param("target") Integer target,
            @Param("expected") Integer expected);
}