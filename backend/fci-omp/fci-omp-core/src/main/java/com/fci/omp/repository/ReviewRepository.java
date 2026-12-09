package com.fci.omp.repository;

import com.fci.omp.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long>,
        JpaSpecificationExecutor<Review> {

    @Modifying
    @Query("update Review x set x.isDeleted = 1 where x.id = :id")
    int softDelete(@Param("id") Long id);
}