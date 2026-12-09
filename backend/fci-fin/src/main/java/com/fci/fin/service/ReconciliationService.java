package com.fci.fin.service;

import com.fci.common.api.PageResult;
import com.fci.fin.dto.ReconDtos.CreditUsedVO;
import com.fci.fin.dto.ReconDtos.MarkDiffCmd;
import com.fci.fin.dto.ReconDtos.MatchResultVO;
import com.fci.fin.dto.ReconDtos.MatchSummaryVO;
import com.fci.fin.dto.ReconDtos.ReconImportCmd;
import com.fci.fin.dto.ReconDtos.ReconQuery;
import com.fci.fin.dto.ReconDtos.ReconVO;

import java.time.LocalDate;

/**
 * 对账服务（契约 ReconciliationService，BR-26/27，REC_001～004）。
 */
public interface ReconciliationService {

	int importPlatformBill(ReconImportCmd cmd);

	MatchResultVO matchOne(Long reconId);

	MatchSummaryVO autoMatch(LocalDate reconDate, String channel);

	ReconVO markDiff(Long reconId, MarkDiffCmd cmd, Long handlerEmpId);

	CreditUsedVO creditLimitUsed(String channel);

	PageResult<ReconVO> page(ReconQuery query);

}
