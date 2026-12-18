package com.fci.omp.repository;

import com.fci.omp.entity.PlatformSkuMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlatformSkuMappingRepository
		extends JpaRepository<PlatformSkuMapping, Long>, JpaSpecificationExecutor<PlatformSkuMapping> {

	@Modifying
	@Query("update PlatformSkuMapping m set m.isDeleted = 1 where m.id = :id")
	int softDelete(@Param("id") Long id);

}