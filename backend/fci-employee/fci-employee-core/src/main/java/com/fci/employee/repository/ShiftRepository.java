package com.fci.employee.repository;

import com.fci.employee.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    List<Shift> findAllByOrderByStoreIdAscShiftCodeAsc();

    List<Shift> findAllByStoreIdOrderByStoreIdAscShiftCodeAsc(Long storeId);

    boolean existsByStoreIdAndShiftCode(Long storeId, String shiftCode);

    boolean existsByStoreIdAndShiftCodeAndIdNot(Long storeId, String shiftCode, Long id);

    @Modifying
    @Query("update Shift s set s.isDeleted = 1 where s.id = :id")
    int softDeleteById(@Param("id") Long id);
}