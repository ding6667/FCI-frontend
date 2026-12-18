package com.fci.store.repository;

import com.fci.store.entity.CashierShiftDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CashierShiftDetailRepository extends JpaRepository<CashierShiftDetail, Long> {

    List<CashierShiftDetail> findByCashierEmpId(Long cashierEmpId);

    Optional<CashierShiftDetail> findByCashierEmpIdAndCounterIdAndShiftDateAndShiftTime(
            Long cashierEmpId, Long counterId, LocalDate shiftDate, String shiftTime);
}