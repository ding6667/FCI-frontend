package com.fci.employee.security;

import java.util.List;

/**
 * 网关透传的下游登录人上下文（design.md §6：X-User-Id / X-User-Name / X-Store-Id / X-Perms）。
 *
 * @param empId 员工ID
 * @param name 姓名
 * @param storeId 门店ID
 * @param permissions 权限码
 */
public record OperatorUser(Long empId, String name, Long storeId, List<String> permissions) {

	public OperatorUser {
		permissions = permissions == null ? List.of() : List.copyOf(permissions);
	}

}