package com.fci.employee.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 当前登录员工信息，服务层与 /auth/me 出参共用。
 *
 * @author employee-system
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResult {

	private Long empId;

	private String empNo;

	private String empName;

	private String loginName;

	private Long storeId;

	private String storeName;

	private String jobTitle;

	private BigDecimal approvalLimit;

	private List<String> roles;

	private List<String> permissions;

}