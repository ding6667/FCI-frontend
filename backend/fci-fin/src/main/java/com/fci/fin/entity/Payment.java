package com.fci.fin.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付流水（t_payment）。支付事实只增不改，状态迁移走条件更新；无 update_time / is_deleted。
 */
@Data
@TableName("t_payment")
public class Payment implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String payNo;

	private Long orderId;

	private Long storeId;

	private Long counterId;

	private Long memberId;

	private String platformTradeNo;

	private Integer payChannel;

	private BigDecimal payAmount;

	private BigDecimal feeAmount;

	private BigDecimal netAmount;

	private BigDecimal refundAmount;

	private Integer payStatus;

	private String idempotentKey;

	private LocalDateTime requestTime;

	private LocalDateTime callbackTime;

	private String callbackJson;

	private Integer reconStatus;

	private Long operatorEmpId;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

}
