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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排班（t_work_schedule）。
 *
 * <p>
 * status：0-草稿 1-发布 2-锁定；(employee_id, work_date) 唯一，一人一天最多一班。
 * </p>
 */
@Data
@Entity
@Table(name = "t_work_schedule")
@SQLRestriction("is_deleted = 0")
public class WorkSchedule extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long storeId;

	private Long employeeId;

	private LocalDate workDate;

	private Long shiftId;

	private Integer status;

	private Long publishedBy;

	private LocalDateTime publishedTime;

	private String remark;

}