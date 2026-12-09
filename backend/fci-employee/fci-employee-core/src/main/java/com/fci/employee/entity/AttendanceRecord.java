package com.fci.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fci.common.entity.CreateOnlyEntity;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 打卡明细（t_attendance_record）。
 *
 * <p>
 * 流水表：只有 create_time，没有 update_time / is_deleted，实体不得补这两个字段。
 * 没有门店列，门店归属由打卡员工推导。
 * </p>
 */
@Data
@Entity
@Table(name = "t_attendance_record")
public class AttendanceRecord extends CreateOnlyEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private LocalDateTime punchTime;

	private String deviceId;

	private Integer source;

}