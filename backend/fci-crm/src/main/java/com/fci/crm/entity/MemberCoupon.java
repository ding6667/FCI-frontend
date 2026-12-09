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
 * 会员持券实例（t_member_coupon），同时充当会员-券 M:N 中间表。
 */
@Data
@TableName("t_member_coupon")
public class MemberCoupon implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long memberId;

	private Long couponId;

	private String couponCode;

	private LocalDateTime receiveTime;

	private String receiveChannel;

	private LocalDateTime validFrom;

	private LocalDateTime validTo;

	private LocalDateTime useTime;

	private Long orderId;

	private Long verifyStoreId;

	private Long verifyEmpId;

	private BigDecimal discountAmount;

	private Integer status;

	private String rollbackReason;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
