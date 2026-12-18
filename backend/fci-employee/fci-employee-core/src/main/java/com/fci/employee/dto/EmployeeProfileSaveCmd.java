package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 员工档案扩展字段更新入参（hr-phase2-design.md §2.1、§4.6）。
 *
 * <p>
 * 不包含工号 / 登录名 / 口令，故无法经此接口修改这三项。
 * </p>
 *
 * @author fci
 */
@Data
@Schema(description = "员工档案扩展字段更新入参")
public class EmployeeProfileSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "身份证号", example = "\"510100199001010001\"")
	private String idCard;

	@Schema(description = "性别：1-男 2-女", example = "1")
	private Integer gender;

	@Schema(description = "出生日期 yyyy-MM-dd", example = "1990-01-01")
	private LocalDate birthDate;

	@Schema(description = "紧急联系人", example = "陈家属")
	private String emergencyContact;

	@Schema(description = "紧急联系电话", example = "\"13900000001\"")
	private String emergencyPhone;

	@Schema(description = "住址", example = "成都市武侯区望江路1号")
	private String address;

	@Schema(description = "用工类型：1-全职 2-兼职 3-小时工", example = "1")
	private Integer employmentType;

	@Schema(description = "试用期结束日 yyyy-MM-dd", example = "2026-04-01")
	private LocalDate probationEnd;

	@Schema(description = "合同开始日 yyyy-MM-dd", example = "2026-01-01")
	private LocalDate contractStart;

	@Schema(description = "合同结束日 yyyy-MM-dd", example = "2029-12-31")
	private LocalDate contractEnd;

	@Schema(description = "离职日期 yyyy-MM-dd", example = "2026-10-31")
	private LocalDate leaveDate;

	@Schema(description = "离职原因", example = "个人职业规划")
	private String leaveReason;

	@Schema(description = "直属上级员工ID", example = "1")
	private Long supervisorId;

	@Schema(description = "是否可复职：0-否 1-是", example = "1")
	private Integer rehireFlag;

}