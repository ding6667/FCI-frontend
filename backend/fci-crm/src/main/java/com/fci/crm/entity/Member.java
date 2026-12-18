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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 会员档案（t_member）。
 */
@Data
@TableName("t_member")
public class Member implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String memberNo;

	private String phone;

	private String nickname;

	private String realName;

	private Integer gender;

	private LocalDate birthday;

	private String openId;

	private String unionId;

	private String levelCode;

	private Integer pointsBalance;

	private Integer pointsTotal;

	private Integer growthValue;

	private String registerChannel;

	private Long registerStoreId;

	private LocalDateTime registerTime;

	private LocalDateTime lastOrderTime;

	private Integer orderCount;

	private BigDecimal totalAmount;

	private Integer creditScore;

	private LocalDateTime cancelTime;

	private Integer anonymizedFlag;

	private LocalDate legalRetainUntil;

	private Integer status;

	private String remark;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
