package com.fci.fin.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 日销售宽表（t_rpt_daily_sales），ETL 产出，唯一键 stat_date+store_id+sku_id+channel。
 */
@Data
@TableName("t_rpt_daily_sales")
public class RptDailySales implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private LocalDate statDate;

	private Long storeId;

	private String region;

	private Integer channel;

	private Long skuId;

	private Long categoryId;

	private Long brandId;

	private BigDecimal saleQty;

	private BigDecimal netWeight;

	private BigDecimal saleAmount;

	private BigDecimal discountAmount;

	private BigDecimal costAmount;

	private BigDecimal grossProfit;

	private Integer orderCount;

	private Integer memberCount;

	private Integer newMemberCount;

	private BigDecimal wasteAmount;

	private LocalDateTime etlTime;

	private Integer metricVersion;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
