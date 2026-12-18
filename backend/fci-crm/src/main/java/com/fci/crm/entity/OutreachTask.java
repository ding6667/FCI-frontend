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
 * 触达任务（t_outreach_task），营销活动的执行单元。
 */
@Data
@TableName("t_outreach_task")
public class OutreachTask implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String taskNo;

	private String taskName;

	private String crowdType;

	private Long tagId;

	private String crowdJson;

	private Integer memberCount;

	private String channel;

	private Long couponId;

	private String templateContent;

	private LocalDateTime planTime;

	private BigDecimal budgetAmount;

	private Long approvalId;

	private Long operatorEmpId;

	private Integer status;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
