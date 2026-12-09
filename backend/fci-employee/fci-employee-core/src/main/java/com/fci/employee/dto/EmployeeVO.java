package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 员工视图
 *
 * @author fci
 */
@Data
@Schema(description = "员工视图")
public class EmployeeVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "员工ID")
	private Long id;

	@Schema(description = "员工编号")
	private String empNo;

	@Schema(description = "姓名")
	private String empName;

	@Schema(description = "手机号")
	private String phone;

	@Schema(description = "所属门店ID")
	private Long storeId;

	@Schema(description = "所属门店名称")
	private String storeName;

	@Schema(description = "登录名")
	private String loginName;

	@Schema(description = "岗位")
	private String jobTitle;

	@Schema(description = "可自批额度")
	private BigDecimal approvalLimit;

	@Schema(description = "健康证编号")
	private String healthCertNo;

	@Schema(description = "健康证到期日")
	private LocalDate healthCertExpire;

	@Schema(description = "入职日期")
	private LocalDate entryDate;

	@Schema(description = "状态：0-离职 1-在职 2-冻结")
	private Integer status;

	@Schema(description = "最近登录时间")
	private LocalDateTime lastLoginTime;

	@Schema(description = "角色列表")
	private List<RoleVO> roles;

}