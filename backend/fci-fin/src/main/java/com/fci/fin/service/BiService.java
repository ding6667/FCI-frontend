package com.fci.fin.service;

import com.fci.common.api.PageResult;
import com.fci.fin.dto.BiDtos.BatchWasteUpsertCmd;
import com.fci.fin.dto.BiDtos.DailySalesRow;
import com.fci.fin.dto.BiDtos.DailySalesUpsertCmd;
import com.fci.fin.dto.BiDtos.DashboardVO;
import com.fci.fin.dto.BiDtos.MetricQuery;
import com.fci.fin.dto.BiDtos.MetricVO;
import com.fci.fin.dto.BiDtos.SalesQuery;
import com.fci.fin.dto.BiDtos.WastageQuery;
import com.fci.fin.dto.BiDtos.WastageRow;

import java.time.LocalDate;
import java.util.List;

/**
 * BI 与报表服务（REQ-BI-001～007；宽表由 ETL 推送，本服务负责口径查询与看板聚合）。
 */
public interface BiService {

	PageResult<MetricVO> pageMetrics(MetricQuery query);

	List<MetricVO> listMetrics(String metricType);

	List<DailySalesRow> salesSummary(SalesQuery query);

	List<WastageRow> wastage(WastageQuery query);

	DashboardVO dashboard(LocalDate statDate, Long storeId);

	void upsertDailySales(DailySalesUpsertCmd cmd);

	void upsertBatchWaste(BatchWasteUpsertCmd cmd);

}
