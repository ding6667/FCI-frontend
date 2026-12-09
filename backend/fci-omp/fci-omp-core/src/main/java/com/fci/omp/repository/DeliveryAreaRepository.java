package com.fci.omp.repository;

import com.fci.omp.entity.DeliveryArea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DeliveryAreaRepository extends JpaRepository<DeliveryArea, Long>,
        JpaSpecificationExecutor<DeliveryArea> {

    Optional<DeliveryArea> findByStoreIdAndAreaCode(Long storeId, String areaCode);

    @Modifying
    @Query("update DeliveryArea x set x.isDeleted = 1 where x.id = :id")
    int softDelete(@Param("id") Long id);
}