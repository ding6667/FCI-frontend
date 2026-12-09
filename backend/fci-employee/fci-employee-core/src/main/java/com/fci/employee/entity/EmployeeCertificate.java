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
 * 员工证照台账（t_employee_certificate）。
 *
 * <p>
 * certType：HEALTH/ONBOARD/TRAINING/OTHER；有效健康证判定为 certType=HEALTH 且 validTo>=workDate。
 * </p>
 */
@Data
@Entity
@Table(name = "t_employee_certificate")
@SQLRestriction("is_deleted = 0")
public class EmployeeCertificate extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long employeeId;

	private String certType;

	private String certNo;

	private String issuer;

	private LocalDate validFrom;

	private LocalDate validTo;

	private String attachment;

}