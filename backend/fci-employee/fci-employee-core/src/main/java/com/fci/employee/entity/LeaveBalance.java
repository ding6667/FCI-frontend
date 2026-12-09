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

/**
 * 假期余额（t_leave_balance）。
 *
 * <p>
 * (employee_id, leave_type, year) 唯一；可用余额 = totalHours - usedHours。
 * </p>
 */
@Data
@Entity
@Table(name = "t_leave_balance")
@SQLRestriction("is_deleted = 0")
public class LeaveBalance extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private String leaveType;

	private Integer year;

	private BigDecimal totalHours;

	private BigDecimal usedHours;

}