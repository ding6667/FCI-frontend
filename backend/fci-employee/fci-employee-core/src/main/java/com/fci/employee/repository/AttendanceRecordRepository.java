package com.fci.employee.repository;

import com.fci.employee.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    boolean existsByEmployeeIdAndPunchTime(Long employeeId, LocalDateTime punchTime);

    List<AttendanceRecord> findAllByEmployeeIdAndPunchTimeBetweenOrderByPunchTimeAscIdAsc(
            Long employeeId, LocalDateTime start, LocalDateTime end);
}