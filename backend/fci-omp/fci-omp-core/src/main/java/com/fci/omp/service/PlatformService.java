package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.dto.PlatformQuery;
import com.fci.omp.dto.PlatformSaveCmd;
import com.fci.omp.dto.PlatformVO;

import java.time.LocalDateTime;

public interface PlatformService {

	PageResult<PlatformVO> page(PlatformQuery query);

	PlatformVO detail(Long id);

	Long create(PlatformSaveCmd cmd);

	void update(Long id, PlatformSaveCmd cmd);

	void delete(Long id);

	void updateSyncStatus(Long id, Integer syncStatus, LocalDateTime lastSyncTime);

}