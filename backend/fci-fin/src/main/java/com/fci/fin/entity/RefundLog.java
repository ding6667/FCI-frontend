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
 * FIN 侧退款动作台账（t_refund_log）。
 *
 * <p>设计文档中的 t_refund_record 归订单/售后域所有，分库后 FIN 不可跨库写入；
 * 本表只承担「退款幂等键 + 动作留痕」，售后明细仍以订单域为准。</p>
 */
@Data
@TableName("t_refund_log")
public class RefundLog implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long payId;

	private String payNo;

	private String refundNo;

	private BigDecimal refundAmount;

	private String idempotentKey;

	private String reason;

	private Integer refundStatus;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

}
