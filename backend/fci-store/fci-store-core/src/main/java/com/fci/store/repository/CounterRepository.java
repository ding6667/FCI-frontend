package com.fci.store.repository;

import com.fci.store.entity.Counter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CounterRepository extends JpaRepository<Counter, Long> {

    List<Counter> findByStoreId(Long storeId);

    Optional<Counter> findByStoreIdAndCounterCode(Long storeId, String counterCode);

    @Modifying
    @Query("update Counter c set c.isDeleted = 1 where c.id = :id")
    int softDelete(@Param("id") Long id);
}