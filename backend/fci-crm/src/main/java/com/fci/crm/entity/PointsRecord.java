package com.fci.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 积分流水（t_points_record）。流水是事实，t_member.points_balance 只是缓存。
 *
 * <p>该表无 update_time / is_deleted，审计填充按字段存在性跳过。</p>
 */
@Data
@TableName("t_points_record")
public class PointsRecord implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private Long memberId;

	private Integer changeType;

	private Integer pointsChange;

	private Integer beforeBalance;

	private Integer afterBalance;

	private String source;

	private String refNo;

	private BigDecimal amountBase;

	private LocalDate expireDate;

	private Long operatorEmpId;

	private Long approvalId;

	private String remark;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

}
