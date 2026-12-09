package com.fci.employee.service;

import java.util.Collection;
import java.util.Set;

/**
 * 员工权限码缓存，语义见 C-PERM@1：`fci:emp:perms:{empId}`，TTL 300s，未命中回源。
 *
 * @author employee-system
 */
public interface PermissionCacheService {

	/**
	 * 读取权限码集合，缓存未命中时查库并回填
	 * @param empId 员工ID
	 * @return 权限码集合，永不为 null
	 */
	Set<String> getPermissions(Long empId);

	/**
	 * 失效单个员工缓存
	 * @param empId 员工ID
	 */
	void evict(Long empId);

	/**
	 * 批量失效员工缓存
	 * @param empIds 员工ID集合
	 */
	void evictByEmpIds(Collection<Long> empIds);

	/**
	 * 失效某角色关联的全部员工缓存
	 * @param roleId 角色ID
	 */
	void evictByRoleId(Long roleId);

	/**
	 * 失效多个角色关联的全部员工缓存
	 * @param roleIds 角色ID集合
	 */
	void evictByRoleIds(Collection<Long> roleIds);

	/**
	 * 清空本域全部权限缓存
	 */
	void evictAll();

}