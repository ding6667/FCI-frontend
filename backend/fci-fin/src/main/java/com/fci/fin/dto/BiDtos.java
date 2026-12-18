package com.fci.fin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * BI 与报表出入参容器（REQ-BI-001～007）。
 */
public final class BiDtos {

	private BiDtos() {
	}

	@Data
	@Schema(description = "指标查询条件")
	public static class MetricQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "指标编码（BI+3位）", example = "BI001")
		private String metricCode;

		@Schema(description = "指标类别：SALES/STOCK/WASTE/STOCKOUT/MEMBER/PROFIT", example = "SALES")
		private String metricType;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

	}

	@Data
	@Schema(description = "指标定义视图")
	public static class MetricVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "指标ID", example = "1")
		private Long id;

		@Schema(description = "指标编码", example = "BI001")
		private String metricCode;

		@Schema(description = "指标名称", example = "销售额")
		private String metricName;

		@Schema(description = "指标类别", example = "SALES")
		private String metricType;

		@Schema(description = "口径公式", example = "SUM(sale_amount)")
		private String calcFormula;

		@Schema(description = "单位", example = "元")
		private String unit;

		@Schema(description = "下钻维度 JSON", example = "[\"store\",\"category\",\"sku\",\"channel\"]")
		private String dimJson;

		@Schema(description = "来源表", example = "t_rpt_daily_sales")
		private String sourceTables;

		@Schema(description = "刷新频率", example = "DAILY")
		private String refreshFreq;

		@Schema(description = "归口部门", example = "财务部")
		private String ownerDept;

		@Schema(description = "口径版本", example = "1")
		private String version;

		@Schema(description = "状态：0-停用 1-启用", example = "1")
		private Integer status;

		@Schema(description = "创建时间", example = "2026-12-01T09:00:00")
		private LocalDateTime createTime;

	}

	@Data
	@Schema(description = "销售报表查询条件")
	public static class SalesQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "开始日期", example = "2026-12-01", requiredMode = Schema.RequiredMode.REQUIRED)
		private LocalDate dateFrom;

		@Schema(description = "结束日期", example = "2026-12-09", requiredMode = Schema.RequiredMode.REQUIRED)
		private LocalDate dateTo;

		@Schema(description = "门店ID，空表示全部门店", example = "1001")
		private Long storeId;

		@Schema(description = "订单渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
		private Integer channel;

	}

	@Data
	@Schema(description = "按日销售汇总行")
	public static class DailySalesRow implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "销售额", example = "15230.50")
		private BigDecimal saleAmount;

		@Schema(description = "成本额", example = "10210.20")
		private BigDecimal costAmount;

		@Schema(description = "毛利", example = "5020.30")
		private BigDecimal grossProfit;

		@Schema(description = "毛利率(%)", example = "32.96")
		private BigDecimal grossMargin;

		@Schema(description = "订单笔数", example = "322")
		private long orderCount;

		@Schema(description = "会员购买人数", example = "180")
		private long memberCount;

		@Schema(description = "新会员数", example = "12")
		private long newMemberCount;

		@Schema(description = "损耗额", example = "215.40")
		private BigDecimal wasteAmount;

	}

	@Data
	@Schema(description = "损耗报表查询条件")
	public static class WastageQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "开始日期", example = "2026-12-01")
		private LocalDate dateFrom;

		@Schema(description = "结束日期", example = "2026-12-09")
		private LocalDate dateTo;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

	}

	@Data
	@Schema(description = "批次损耗汇总行")
	public static class WastageRow implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "批次ID", example = "30001")
		private Long batchId;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "供应商ID", example = "40001")
		private Long supplierId;

		@Schema(description = "入库量", example = "120.000")
		private BigDecimal inQty;

		@Schema(description = "损耗量", example = "3.500")
		private BigDecimal wasteQty;

		@Schema(description = "损耗金额", example = "23.80")
		private BigDecimal wasteAmount;

		@Schema(description = "损耗率", example = "0.0292")
		private BigDecimal lossRatio;

		@Schema(description = "库龄天数", example = "3")
		private Integer stockAgeDays;

		@Schema(description = "剩余效期（天）", example = "2")
		private Integer remainingDays;

		@Schema(description = "到期未售量", example = "1.200")
		private BigDecimal expireQty;

	}

	@Data
	@Schema(description = "经营看板")
	public static class DashboardVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "统计日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "门店ID，空为全部", example = "1001")
		private Long storeId;

		@Schema(description = "销售额", example = "15230.50")
		private BigDecimal saleAmount;

		@Schema(description = "毛利", example = "5020.30")
		private BigDecimal grossProfit;

		@Schema(description = "毛利率(%)", example = "32.96")
		private BigDecimal grossMargin;

		@Schema(description = "订单笔数", example = "322")
		private long orderCount;

		@Schema(description = "会员占比(%)", example = "55.90")
		private BigDecimal memberOrderRatio;

		@Schema(description = "损耗额", example = "215.40")
		private BigDecimal wasteAmount;

		@Schema(description = "临期批次数量（剩余效期 ≤ 3 天）", example = "8")
		private long nearExpiryBatchCount;

		@Schema(description = "热销 SKU 前五", example = "[]")
		private List<TopSku> topSkus;

	}

	@Data
	@Schema(description = "热销 SKU")
	public static class TopSku implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "销售额", example = "3250.00")
		private BigDecimal saleAmount;

	}

	@Data
	@Schema(description = "日销售宽表上报入参（ETL 推送，幂等 upsert）")
	public static class DailySalesUpsertCmd {

		@Schema(description = "统计日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "区域（冗余）", example = "华东")
		private String region;

		@Schema(description = "渠道：1-门店POS 2-自营小程序 3-美团 4-饿了么 5-抖音", example = "1")
		private Integer channel;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "分类ID", example = "3")
		private Long categoryId;

		@Schema(description = "品牌ID", example = "0")
		private Long brandId = 0L;

		@Schema(description = "销量", example = "10.500")
		private BigDecimal saleQty;

		@Schema(description = "销售净重kg", example = "10.500")
		private BigDecimal netWeight;

		@Schema(description = "销售额", example = "128.00")
		private BigDecimal saleAmount;

		@Schema(description = "优惠额", example = "10.00")
		private BigDecimal discountAmount;

		@Schema(description = "成本额", example = "71.40")
		private BigDecimal costAmount;

		@Schema(description = "毛利", example = "56.60")
		private BigDecimal grossProfit;

		@Schema(description = "订单笔数", example = "9")
		private Integer orderCount;

		@Schema(description = "会员购买人数", example = "6")
		private Integer memberCount;

		@Schema(description = "新会员数", example = "1")
		private Integer newMemberCount;

		@Schema(description = "损耗额", example = "0.00")
		private BigDecimal wasteAmount;

	}

	@Data
	@Schema(description = "批次损耗宽表上报入参（ETL 推送，幂等 upsert）")
	public static class BatchWasteUpsertCmd {

		@Schema(description = "统计日期", example = "2026-12-08")
		private LocalDate statDate;

		@Schema(description = "门店ID", example = "1001")
		private Long storeId;

		@Schema(description = "批次ID", example = "30001")
		private Long batchId;

		@Schema(description = "SKU ID", example = "20001")
		private Long skuId;

		@Schema(description = "供应商ID", example = "40001")
		private Long supplierId;

		@Schema(description = "入库量", example = "120.000")
		private BigDecimal inQty;

		@Schema(description = "已售量", example = "100.000")
		private BigDecimal soldQty;

		@Schema(description = "损耗量", example = "3.500")
		private BigDecimal wasteQty;

		@Schema(description = "在库量", example = "16.500")
		private BigDecimal stockQty;

		@Schema(description = "损耗金额", example = "23.80")
		private BigDecimal wasteAmount;

		@Schema(description = "库龄天数", example = "3")
		private Integer stockAgeDays;

		@Schema(description = "周转天数", example = "1.80")
		private BigDecimal turnoverDays;

		@Schema(description = "剩余效期（天）", example = "2")
		private Integer remainingDays;

		@Schema(description = "到期未售量", example = "1.200")
		private BigDecimal expireQty;

	}

}
