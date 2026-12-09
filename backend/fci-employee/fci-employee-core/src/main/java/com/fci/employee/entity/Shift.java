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
import java.time.LocalTime;

/**
 * 班次定义（t_shift）。
 *
 * <p>
 * crossDay=1 表示结束时间落在次日（如 16:00-00:00）；同门店内 shiftCode 唯一。
 * </p>
 */
@Data
@Entity
@Table(name = "t_shift")
@SQLRestriction("is_deleted = 0")
public class Shift extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long storeId;

	private String shiftCode;

	private String shiftName;

	private LocalTime startTime;

	private LocalTime endTime;

	private Integer breakMinutes;

	private Integer crossDay;

	private Integer status;

	private String remark;

}