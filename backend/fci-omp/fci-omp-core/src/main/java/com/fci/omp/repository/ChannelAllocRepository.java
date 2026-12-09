package com.fci.omp.repository;

import com.fci.omp.entity.ChannelAlloc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ChannelAllocRepository extends JpaRepository<ChannelAlloc, Long>,
        JpaSpecificationExecutor<ChannelAlloc> {

    Optional<ChannelAlloc> findBySkuIdAndStoreIdAndChannel(Long skuId, Long storeId, String channel);

    @Modifying
    @Query("update ChannelAlloc x set x.isDeleted = 1 where x.id = :id")
    int softDelete(@Param("id") Long id);
}