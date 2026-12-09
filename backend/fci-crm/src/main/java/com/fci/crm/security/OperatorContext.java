package com.fci.crm.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * 当前登录人读取入口，只在请求线程内有效。
 *
 * <p>认证对象由 {@link HeaderAuthenticationFilter} 依据网关头写入；直连模块时为空。</p>
 *
 * @author fci-crm
 */
public final class OperatorContext {

	private OperatorContext() {
	}

	/**
	 * 网关透传的操作员身份。
	 *
	 * @param empId 员工 ID
	 * @param empName 姓名
	 * @param storeId 门店 ID
	 * @param permissions 权限码
	 */
	public record OperatorUser(Long empId, String empName, Long storeId, List<String> permissions) {
	}

	public static OperatorUser currentUser() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof OperatorUser user)) {
			return null;
		}
		return user;
	}

	public static Long currentEmpId() {
		OperatorUser user = currentUser();
		return user == null ? null : user.empId();
	}

	public static Long currentStoreId() {
		OperatorUser user = currentUser();
		return user == null ? null : user.storeId();
	}

	public static List<String> permissions() {
		OperatorUser user = currentUser();
		if (user != null) {
			return user.permissions();
		}
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null) {
			return List.of();
		}
		return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
	}

}
