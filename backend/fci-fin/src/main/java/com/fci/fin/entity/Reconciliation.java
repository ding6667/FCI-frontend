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
 * 渠道对账流水（t_reconciliation），一行对应平台一笔入账。
 */
@Data
@TableName("t_reconciliation")
public class Reconciliation implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String reconNo;

	private LocalDate reconDate;

	private String channel;

	private Long platformId;

	private Long storeId;

	private Long orderId;

	private String orderNo;

	/** 调整：平台流水号，用于与 t_payment.platform_trade_no 精确匹配（见 docs/ddl/fci_fin.sql）。 */
	private String platformTradeNo;

	/** 调整：平台交易时间，用于 BR-27 时间窗校验。 */
	private LocalDateTime tradeTime;

	private BigDecimal platformAmount;

	private BigDecimal systemAmount;

	private BigDecimal platformFee;

	private BigDecimal diffAmount;

	private Integer matchStatus;

	private String matchMethod;

	private Integer timeWindowMinutes;

	private Integer idempotentFlag;

	private LocalDateTime poolEnterTime;

	private LocalDateTime resolveTime;

	private Long handlerEmpId;

	private Integer creditLimitHit;

	private String remark;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
