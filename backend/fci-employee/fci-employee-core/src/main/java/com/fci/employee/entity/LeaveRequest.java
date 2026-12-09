package com.fci.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fci.common.entity.AuditEntity;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 请假单（t_leave_request）。
 *
 * <p>
 * leaveType：ANNUAL/SICK/PERSONAL/MARRIAGE/FUNERAL/MATERNITY/COMPENSATORY；
 * status：0-待审 1-通过 2-驳回 3-撤销；审批单号经 t_approval_record 关联回写。
 * </p>
 */
@Data
@Entity
@Table(name = "t_leave_request")
@SQLRestriction("is_deleted = 0")
public class LeaveRequest extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private String leaveType;

	private LocalDateTime startTime;

	private LocalDateTime endTime;

	private BigDecimal durationHours;

	private String reason;

	private String attachment;

	private String approvalNo;

	private Integer status;

}