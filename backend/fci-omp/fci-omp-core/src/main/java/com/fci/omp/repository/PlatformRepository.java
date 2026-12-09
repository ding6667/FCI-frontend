package com.fci.omp.repository;

import com.fci.omp.entity.Platform;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlatformRepository extends JpaRepository<Platform, Long>, JpaSpecificationExecutor<Platform> {

	@Modifying
	@Query("update Platform p set p.isDeleted = 1 where p.id = :id")
	int softDelete(@Param("id") Long id);

}