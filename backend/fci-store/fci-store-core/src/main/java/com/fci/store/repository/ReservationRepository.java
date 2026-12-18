package com.fci.store.repository;

import com.fci.store.entity.Reservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByBookNo(String bookNo);

    @Query("select r from Reservation r "
            + "where (:storeId is null or r.store.id = :storeId) "
            + "and (:memberId is null or r.memberId = :memberId) "
            + "and (:status is null or r.status = :status)")
    Page<Reservation> search(@Param("storeId") Long storeId,
                             @Param("memberId") Long memberId,
                             @Param("status") Integer status,
                             Pageable pageable);
}