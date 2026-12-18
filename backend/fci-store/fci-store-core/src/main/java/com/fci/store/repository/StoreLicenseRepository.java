package com.fci.store.repository;

import com.fci.store.entity.StoreLicense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StoreLicenseRepository extends JpaRepository<StoreLicense, Long>, JpaSpecificationExecutor<StoreLicense> {

    List<StoreLicense> findByStoreIdOrderByValidToAsc(Long storeId);

    List<StoreLicense> findAllByOrderByValidToAsc();

    @Modifying
    @Query("update StoreLicense l set l.isDeleted = 1 where l.id = :id")
    int softDelete(@Param("id") Long id);
}