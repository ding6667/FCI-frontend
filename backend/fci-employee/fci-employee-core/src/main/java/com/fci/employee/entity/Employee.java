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
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 员工与账号（t_employee）。
 *
 * <p>
 * status：0-离职 1-在职 2-冻结；lastLoginTime 为 DEV-02 增量列，由 V1_1 迁移脚本追加。
 * </p>
 */
@Data
@Entity
@Table(name = "t_employee")
@SQLRestriction("is_deleted = 0")
public class Employee extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String empNo;

	private String empName;

	private String phone;

	private Long storeId;

	private String loginName;

	private String pwdHash;

	private String jobTitle;

	private BigDecimal approvalLimit;

	private String healthCertNo;

	private LocalDate healthCertExpire;

	private LocalDate entryDate;

	private String idCard;

	private Integer gender;

	private LocalDate birthDate;

	private String emergencyContact;

	private String emergencyPhone;

	private String address;

	private Integer employmentType;

	private LocalDate probationEnd;

	private LocalDate contractStart;

	private LocalDate contractEnd;

	private LocalDate leaveDate;

	private String leaveReason;

	private Long supervisorId;

	private Integer rehireFlag;

	private Integer status;

	private LocalDateTime lastLoginTime;

}