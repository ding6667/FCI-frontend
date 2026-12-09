package com.fci.store.repository;

import com.fci.store.entity.WeighingRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WeighingRecordRepository extends JpaRepository<WeighingRecord, Long> {

    boolean existsByWeighNo(String weighNo);

    @Query("select w from WeighingRecord w "
            + "where (:storeId is null or w.store.id = :storeId) "
            + "and (:skuId is null or w.skuId = :skuId) "
            + "and (:orderId is null or w.orderId = :orderId) "
            + "and (:weighSource is null or w.weighSource = :weighSource)")
    Page<WeighingRecord> search(@Param("storeId") Long storeId,
                                @Param("skuId") Long skuId,
                                @Param("orderId") Long orderId,
                                @Param("weighSource") Integer weighSource,
                                Pageable pageable);
}