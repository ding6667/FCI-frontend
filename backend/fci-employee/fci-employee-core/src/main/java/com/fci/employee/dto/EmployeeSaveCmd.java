package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 员工入职 / 资料变更入参
 *
 * @author fci
 */
@Data
@Schema(description = "员工入职与资料变更入参")
public class EmployeeSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "员工编号不能为空")
	@Schema(description = "员工编号", example = "1001")
	private String empNo;

	@NotBlank(message = "姓名不能为空")
	@Schema(description = "姓名", example = "陈店长")
	private String empName;

	@NotBlank(message = "手机号不能为空")
	@Schema(description = "手机号", example = "13800000001")
	private String phone;

	@Schema(description = "所属门店ID", example = "1")
	private Long storeId;

	@NotBlank(message = "登录名不能为空")
	@Schema(description = "登录名", example = "manager")
	private String loginName;

	@Schema(description = "初始口令，仅创建必填", example = "123456")
	private String password;

	@Schema(description = "岗位", example = "店长")
	private String jobTitle;

	@Schema(description = "健康证编号", example = "HC-1001")
	private String healthCertNo;

	@Schema(description = "健康证到期日", example = "2028-12-31")
	private LocalDate healthCertExpire;

	@Schema(description = "入职日期", example = "2026-01-01")
	private LocalDate entryDate;

	@Schema(description = "初始角色ID列表", example = "[2]")
	private List<Long> roleIds;

}