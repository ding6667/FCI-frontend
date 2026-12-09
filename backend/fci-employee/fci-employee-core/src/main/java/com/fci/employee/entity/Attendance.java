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

/**
 * 考勤日汇总（t_attendance）。
 *
 * <p>
 * source：1-导入 2-手工 3-补卡；lockedFlag=1 表示已算薪锁定，不允许修正。
 * (employee_id, work_date) 唯一，导入重算按唯一键覆盖。
 * </p>
 */
@Data
@Entity
@Table(name = "t_attendance")
@SQLRestriction("is_deleted = 0")
public class Attendance extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private Long storeId;

	private LocalDate workDate;

	private Integer shouldMinutes;

	private Integer actualMinutes;

	private Integer lateMinutes;

	private Integer earlyMinutes;

	private Integer absentFlag;

	private Integer overtimeMinutes;

	private Integer lockedFlag;

	private Integer source;

}