package com.fci.employee.repository;

import com.fci.employee.entity.ApprovalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface ApprovalRecordRepository
        extends JpaRepository<ApprovalRecord, Long>, JpaSpecificationExecutor<ApprovalRecord> {

    Optional<ApprovalRecord> findFirstByApprovalNo(String approvalNo);

    Optional<ApprovalRecord> findFirstByBizTypeAndBizIdAndApproveResultOrderByIdDesc(
            String bizType, Long bizId, Integer approveResult);

    Optional<ApprovalRecord> findFirstByBizTypeAndBizIdAndApproveResult(
            String bizType, Long bizId, Integer approveResult);

    boolean existsByBizTypeAndBizIdAndApproveResult(String bizType, Long bizId, Integer approveResult);

    @Modifying
    @Query("update ApprovalRecord r set r.approveResult = :result, r.approveTime = :time, " +
            "r.approveRemark = :remark where r.approvalNo = :approvalNo and r.approveResult = :expected " +
            "and r.approverEmpId = :approverEmpId")
    int decideIfPending(@Param("approvalNo") String approvalNo, @Param("result") Integer result,
            @Param("time") LocalDateTime time, @Param("remark") String remark,
            @Param("expected") Integer expected, @Param("approverEmpId") Long approverEmpId);
}