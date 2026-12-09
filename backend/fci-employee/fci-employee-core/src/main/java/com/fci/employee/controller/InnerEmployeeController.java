package com.fci.employee.controller;

import com.fci.common.api.ApiResult;
import com.fci.employee.dto.InnerUserVO;
import com.fci.employee.dto.LoginResult;
import com.fci.employee.entity.Employee;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 员工域内部接口，仅服务间调用（design.md §7 内部签名），供 auth 装载员工身份。
 *
 * <p>
 * 账号判定口径：工号 / 登录名 / 手机号命中 {@code t_employee}；未命中返回 {@code data=null}，
 * 由 auth 统一返回 AUTH_001。口令校验在 auth 侧完成（§5）。
 * </p>
 */
@RestController
@RequestMapping("/inner/employee")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerEmployeeController {

	private final EmployeeRepository employeeRepository;

	private final EmployeeService employeeService;

	/**
	 * 装载员工身份
	 * @param account 工号 / 登录名 / 手机号
	 * @return 员工身份与权限；未命中为 null
	 */
	@GetMapping("/load-user")
	@Operation(summary = "装载员工身份")
	public ApiResult<InnerUserVO> loadUser(
			@Parameter(description = "工号 / 登录名 / 手机号", example = "1001") @RequestParam("account") String account) {
		Employee employee = findEmployee(account);
		if (employee == null) {
			return ApiResult.ok(null);
		}
		LoginResult login = employeeService.getLoginResult(employee.getId());
		InnerUserVO user = new InnerUserVO();
		user.setEmpId(employee.getId());
		user.setLoginName(employee.getLoginName());
		user.setEmpName(employee.getEmpName());
		user.setStoreId(employee.getStoreId());
		user.setPwdHash(employee.getPwdHash());
		user.setStatus(employee.getStatus());
		user.setRoles(login.getRoles());
		user.setPermissions(login.getPermissions());
		return ApiResult.ok(user);
	}

	private Employee findEmployee(String account) {
		if (!StringUtils.hasText(account)) {
			return null;
		}
		return employeeRepository.findFirstByLoginNameOrEmpNoOrPhone(account, account, account).orElse(null);
	}

}