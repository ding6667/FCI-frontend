package com.fci.employee.service;

import com.fci.employee.dto.PageData;
import com.fci.employee.dto.RoleSaveCmd;
import com.fci.employee.dto.RoleVO;

import java.util.List;

/**
 * 角色维护服务（design.md §2.2 C-SVC-EMP@1 角色/权限配套服务）
 *
 * @author fci
 */
public interface RoleService {

	/**
	 * 角色分页查询
	 * @param current 当前页码
	 * @param size 每页条数
	 * @param roleName 角色名称（模糊）
	 * @param roleCode 角色编码（模糊）
	 * @return 角色分页
	 */
	PageData<RoleVO> pageRoles(long current, long size, String roleName, String roleCode);

	/**
	 * 新增角色
	 * @param cmd 角色信息
	 * @param operatorEmpId 操作人员工ID
	 * @return 角色ID
	 */
	Long saveRole(RoleSaveCmd cmd, Long operatorEmpId);

	/**
	 * 变更角色
	 * @param roleId 角色ID
	 * @param cmd 角色信息
	 * @param operatorEmpId 操作人员工ID
	 */
	void updateRole(Long roleId, RoleSaveCmd cmd, Long operatorEmpId);

	/**
	 * 删除角色（内置角色禁止删除）
	 * @param roleId 角色ID
	 * @param operatorEmpId 操作人员工ID
	 */
	void deleteRole(Long roleId, Long operatorEmpId);

	/**
	 * 全量替换角色权限绑定
	 * @param roleId 角色ID
	 * @param permIds 权限点ID列表
	 * @param operatorEmpId 操作人员工ID
	 */
	void assignPermissions(Long roleId, List<Long> permIds, Long operatorEmpId);

	/**
	 * 查询角色已授权权限点ID
	 * @param roleId 角色ID
	 * @return 权限点ID列表
	 */
	List<Long> listRolePermIds(Long roleId);

}