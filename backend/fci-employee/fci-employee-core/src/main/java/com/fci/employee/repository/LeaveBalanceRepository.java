package com.fci.employee.repository;

import com.fci.employee.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    Optional<LeaveBalance> findFirstByEmployeeIdAndLeaveTypeAndYear(
            Long employeeId, String leaveType, Integer year);

    List<LeaveBalance> findAllByEmployeeIdAndYearOrderByLeaveTypeAsc(Long employeeId, Integer year);

    @Modifying
    @Query("update LeaveBalance b set b.usedHours = b.usedHours + :hours where b.id = :id")
    int incrementUsedHours(@Param("id") Long id, @Param("hours") BigDecimal hours);
}