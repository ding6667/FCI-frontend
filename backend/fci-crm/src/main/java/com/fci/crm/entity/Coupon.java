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
 * 优惠券模板（t_coupon）：一个券种一行，规则只存一份。
 */
@Data
@TableName("t_coupon")
public class Coupon implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String couponNo;

	private String couponName;

	private Integer couponType;

	private BigDecimal discountAmount;

	private BigDecimal discountRate;

	private BigDecimal thresholdAmount;

	private Integer scopeType;

	private String scopeJson;

	private Integer validType;

	private LocalDateTime validFrom;

	private LocalDateTime validTo;

	private Integer validDays;

	private Integer totalNum;

	private Integer issuedNum;

	private Integer usedNum;

	private Integer perMemberLimit;

	private Integer stackable;

	private String channelLimit;

	private Long promoId;

	private String costBearer;

	private Long approvalId;

	private Integer status;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
