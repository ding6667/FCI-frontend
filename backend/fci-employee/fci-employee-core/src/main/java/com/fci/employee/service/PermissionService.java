package com.fci.employee.service;

import com.fci.employee.dto.PermissionVO;

import java.util.List;

/**
 * 权限点服务
 *
 * @author fci
 */
public interface PermissionService {

	/**
	 * 权限点树（按 sort_order、id 排序）
	 * @return 根权限列表，children 为子权限
	 */
	List<PermissionVO> treePermissions();

}