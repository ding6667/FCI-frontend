package com.fci.employee.repository;

import com.fci.employee.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface AttendanceRepository
        extends JpaRepository<Attendance, Long>, JpaSpecificationExecutor<Attendance> {

    Optional<Attendance> findFirstByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    @Modifying
    @Query("update Attendance a set " +
            "a.shouldMinutes = coalesce(:shouldMinutes, a.shouldMinutes), " +
            "a.actualMinutes = coalesce(:actualMinutes, a.actualMinutes), " +
            "a.lateMinutes = coalesce(:lateMinutes, a.lateMinutes), " +
            "a.earlyMinutes = coalesce(:earlyMinutes, a.earlyMinutes), " +
            "a.absentFlag = coalesce(:absentFlag, a.absentFlag), " +
            "a.overtimeMinutes = coalesce(:overtimeMinutes, a.overtimeMinutes), " +
            "a.source = :source where a.id = :id and a.lockedFlag = :unlocked and a.isDeleted = 0")
    int fixIfUnlocked(@Param("id") Long id, @Param("shouldMinutes") Integer shouldMinutes,
            @Param("actualMinutes") Integer actualMinutes, @Param("lateMinutes") Integer lateMinutes,
            @Param("earlyMinutes") Integer earlyMinutes, @Param("absentFlag") Integer absentFlag,
            @Param("overtimeMinutes") Integer overtimeMinutes, @Param("source") Integer source,
            @Param("unlocked") Integer unlocked);
}