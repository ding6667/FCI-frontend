package com.fci.store.repository;

import com.fci.store.entity.DailySettlement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface DailySettlementRepository extends JpaRepository<DailySettlement, Long> {

    Optional<DailySettlement> findByStore_IdAndCounterIdAndBizDateAndCashierEmpId(
            Long storeId, Long counterId, LocalDate bizDate, Long cashierEmpId);

    @Query("select d from DailySettlement d "
            + "where (:storeId is null or d.store.id = :storeId) "
            + "and (:counterId is null or d.counterId = :counterId) "
            + "and (:bizDate is null or d.bizDate = :bizDate) "
            + "and (:status is null or d.status = :status) "
            + "and (:diffLevel is null or d.diffLevel = :diffLevel)")
    Page<DailySettlement> search(@Param("storeId") Long storeId,
                                 @Param("counterId") Long counterId,
                                 @Param("bizDate") LocalDate bizDate,
                                 @Param("status") Integer status,
                                 @Param("diffLevel") Integer diffLevel,
                                 Pageable pageable);
}