package com.fci.store.repository;

import com.fci.store.entity.CounterShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CounterShiftRepository extends JpaRepository<CounterShift, Long> {

    List<CounterShift> findByStoreId(Long storeId);

    Optional<CounterShift> findByCounterIdAndShiftDateAndShiftTime(Long counterId, LocalDate shiftDate, String shiftTime);

    @Modifying
    @Query("update CounterShift s set s.isDeleted = 1 where s.id = :id")
    int softDelete(@Param("id") Long id);
}