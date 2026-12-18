package com.fci.store.repository;

import com.fci.store.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StoreRepository extends JpaRepository<Store, Long>, JpaSpecificationExecutor<Store> {

    boolean existsByStoreCode(String storeCode);

    boolean existsByStoreCodeAndIdNot(String storeCode, Long id);

    @Modifying
    @Query("update Store s set s.isDeleted = 1 where s.id = :id")
    int softDelete(@Param("id") Long id);
}