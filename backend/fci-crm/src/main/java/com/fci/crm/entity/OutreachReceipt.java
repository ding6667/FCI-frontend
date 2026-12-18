package com.fci.crm.entity;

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
import java.time.LocalDateTime;

/**
 * 触达回执（t_outreach_receipt），每任务×会员一行，记录送达与转化。
 */
@Data
@TableName("t_outreach_receipt")
public class OutreachReceipt implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long taskId;

	private Long memberId;

	private LocalDateTime sendTime;

	private Integer sendStatus;

	private String failReason;

	private LocalDateTime arriveTime;

	private LocalDateTime clickTime;

	private Integer couponReceivedFlag;

	private String convertOrderNo;

	private BigDecimal convertAmount;

	private BigDecimal cost;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
