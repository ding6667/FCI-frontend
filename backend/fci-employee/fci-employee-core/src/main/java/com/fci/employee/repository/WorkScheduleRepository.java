package com.fci.employee.repository;

import com.fci.employee.entity.WorkSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Long> {

    Optional<WorkSchedule> findFirstByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    List<WorkSchedule> findAllByEmployeeIdAndWorkDateBetweenOrderByWorkDateAsc(
            Long employeeId, LocalDate start, LocalDate end);

    List<WorkSchedule> findAllByStoreIdAndWorkDateBetween(
            Long storeId, LocalDate start, LocalDate end);

    boolean existsByEmployeeIdAndWorkDate(Long employeeId, LocalDate workDate);

    boolean existsByEmployeeIdAndWorkDateAndIdNot(Long employeeId, LocalDate workDate, Long id);

    long countByShiftId(Long shiftId);
}