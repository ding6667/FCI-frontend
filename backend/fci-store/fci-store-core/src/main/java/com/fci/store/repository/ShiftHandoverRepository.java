package com.fci.store.repository;

import com.fci.store.entity.ShiftHandover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShiftHandoverRepository extends JpaRepository<ShiftHandover, Long> {

    List<ShiftHandover> findByStoreId(Long storeId);

    Optional<ShiftHandover> findByCounterIdAndShiftDateAndShiftTime(Long counterId, LocalDate shiftDate, String shiftTime);
}