package com.fci.employee.service.impl;

import com.fci.employee.dto.PermissionVO;
import com.fci.employee.entity.Permission;
import com.fci.employee.repository.PermissionRepository;
import com.fci.employee.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限点树查询实现
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

	private final PermissionRepository permissionRepository;

	@Override
	public List<PermissionVO> treePermissions() {
		List<Permission> permissions = permissionRepository.findAllByOrderBySortOrderAscIdAsc();

		Map<Long, PermissionVO> nodes = new LinkedHashMap<>();
		for (Permission permission : permissions) {
			nodes.put(permission.getId(), toVO(permission));
		}

		List<PermissionVO> roots = new ArrayList<>();
		for (PermissionVO node : nodes.values()) {
			PermissionVO parent = node.getParentId() == null ? null : nodes.get(node.getParentId());
			if (parent == null) {
				roots.add(node);
				continue;
			}
			if (parent.getChildren() == null) {
				parent.setChildren(new ArrayList<>());
			}
			parent.getChildren().add(node);
		}
		return roots;
	}

	private PermissionVO toVO(Permission permission) {
		PermissionVO vo = new PermissionVO();
		vo.setId(permission.getId());
		vo.setPermCode(permission.getPermCode());
		vo.setPermName(permission.getPermName());
		vo.setPermType(permission.getPermType());
		vo.setParentId(permission.getParentId());
		vo.setApiPath(permission.getApiPath());
		vo.setSortOrder(permission.getSortOrder());
		return vo;
	}

}