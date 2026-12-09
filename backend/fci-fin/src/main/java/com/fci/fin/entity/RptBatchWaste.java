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
 * 批次损耗报表（t_rpt_batch_waste），唯一键 stat_date+batch_id。
 */
@Data
@TableName("t_rpt_batch_waste")
public class RptBatchWaste implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private LocalDate statDate;

	private Long storeId;

	private Long batchId;

	private Long skuId;

	private Long supplierId;

	private BigDecimal inQty;

	private BigDecimal soldQty;

	private BigDecimal wasteQty;

	private BigDecimal stockQty;

	private BigDecimal wasteAmount;

	private BigDecimal lossRatio;

	private Integer stockAgeDays;

	private BigDecimal turnoverDays;

	private Integer remainingDays;

	private BigDecimal expireQty;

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
