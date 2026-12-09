package com.fci.store.repository;

import com.fci.store.entity.FoodSafetyLedger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FoodSafetyLedgerRepository extends JpaRepository<FoodSafetyLedger, Long>, JpaSpecificationExecutor<FoodSafetyLedger> {

    @Modifying
    @Query("update FoodSafetyLedger l set l.isDeleted = 1 where l.id = :id")
    int softDelete(@Param("id") Long id);
}