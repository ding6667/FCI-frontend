package com.fci.employee.service;

import com.fci.employee.constant.EmployeeConstants;
import com.fci.employee.entity.Employee;
import com.fci.employee.entity.EmployeeRole;
import com.fci.employee.entity.Role;
import com.fci.employee.repository.EmployeeRepository;
import com.fci.employee.repository.EmployeeRoleRepository;
import com.fci.employee.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 数据范围计算，语义见 C-PERM@1：ALL 不加条件；STORE（REGION 降级）限定本店；SELF 限定本人。
 *
 * @author employee-system
 */
@Component
@RequiredArgsConstructor
public class DataScopeHelper {

	private final EmployeeRepository employeeRepository;

	private final EmployeeRoleRepository employeeRoleRepository;

	private final RoleRepository roleRepository;

	/**
	 * 解析当前登录员工的数据范围
	 * @param currentEmpId 当前登录员工ID
	 * @return 数据范围
	 */
	public DataScope resolve(Long currentEmpId) {
		if (currentEmpId == null) {
			return new DataScope(EmployeeConstants.SCOPE_SELF, null, null);
		}
		Employee employee = employeeRepository.findById(currentEmpId).orElse(null);
		if (employee == null) {
			return new DataScope(EmployeeConstants.SCOPE_SELF, currentEmpId, null);
		}
		Set<String> scopes = queryScopes(currentEmpId);
		if (scopes.contains(EmployeeConstants.SCOPE_ALL)) {
			return new DataScope(EmployeeConstants.SCOPE_ALL, currentEmpId, employee.getStoreId());
		}
		if (scopes.contains(EmployeeConstants.SCOPE_STORE) || scopes.contains(EmployeeConstants.SCOPE_REGION)) {
			return new DataScope(EmployeeConstants.SCOPE_STORE, currentEmpId, employee.getStoreId());
		}
		return new DataScope(EmployeeConstants.SCOPE_SELF, currentEmpId, employee.getStoreId());
	}

	private Set<String> queryScopes(Long empId) {
		List<Long> roleIds = employeeRoleRepository.findAllByEmployeeId(empId)
			.stream()
			.map(EmployeeRole::getRoleId)
			.filter(java.util.Objects::nonNull)
			.distinct()
			.toList();
		if (roleIds.isEmpty()) {
			return Set.of();
		}
		return roleRepository.findAllByIdInAndStatus(roleIds, EmployeeConstants.ROLE_ENABLED)
			.stream()
			.map(Role::getDataScope)
			.filter(java.util.Objects::nonNull)
			.collect(Collectors.toSet());
	}

	/**
	 * 数据范围计算结果
	 *
	 * @param scope 生效范围：ALL / STORE / SELF
	 * @param empId 当前员工ID
	 * @param storeId 当前员工所属门店，可能为 null（总部员工）
	 */
	public record DataScope(String scope, Long empId, Long storeId) {

		public boolean isAll() {
			return EmployeeConstants.SCOPE_ALL.equals(scope);
		}

		public boolean isStore() {
			return EmployeeConstants.SCOPE_STORE.equals(scope);
		}

		public boolean isSelf() {
			return EmployeeConstants.SCOPE_SELF.equals(scope);
		}

	}

}