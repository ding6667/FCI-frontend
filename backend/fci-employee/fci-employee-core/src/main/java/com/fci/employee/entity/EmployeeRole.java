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
import java.time.LocalDateTime;

/**
 * 员工-角色关联（t_employee_role）。
 *
 * <p>
 * UK(employee_id, role_id) 保证重复授权幂等。
 * </p>
 */
@Data
@Entity
@Table(name = "t_employee_role")
@SQLRestriction("is_deleted = 0")
public class EmployeeRole extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private Long roleId;

	private Long grantBy;

	private LocalDateTime grantTime;

}