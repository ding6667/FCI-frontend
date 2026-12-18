package com.fci.employee.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.fci.employee.constant.EmployeeConstants;
import com.fci.common.exception.ErrorCode;
import com.fci.employee.dto.OperationLogCmd;
import com.fci.employee.dto.PageData;
import com.fci.employee.dto.RoleSaveCmd;
import com.fci.employee.dto.RoleVO;
import com.fci.employee.entity.Permission;
import com.fci.employee.entity.Role;
import com.fci.employee.entity.RolePermission;
import com.fci.common.exception.BizException;
import com.fci.employee.repository.EmployeeRoleRepository;
import com.fci.employee.repository.PermissionRepository;
import com.fci.employee.repository.RolePermissionRepository;
import com.fci.employee.repository.RoleRepository;
import com.fci.employee.service.OperationLogService;
import com.fci.employee.service.PermissionCacheService;
import com.fci.employee.service.RoleService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 角色维护实现：内置角色禁删、授权全量替换并清理受影响员工权限缓存
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

	private static final int BUILTIN_YES = 1;

	/** t_permission.perm_type=3：接口权限点；perm_type=1 的业务域分组节点不可直接授权 */
	private static final int PERM_TYPE_API = 3;

	private static final String MODULE_SYS = "SYS";

	private static final String TARGET_ROLE = "ROLE";

	private static final Integer OPERATOR_TYPE_EMPLOYEE = 1;

	private final RoleRepository roleRepository;

	private final PermissionRepository permissionRepository;

	private final RolePermissionRepository rolePermissionRepository;

	private final EmployeeRoleRepository employeeRoleRepository;

	private final PermissionCacheService permissionCacheService;

	private final OperationLogService operationLogService;

	@Override
	public PageData<RoleVO> pageRoles(long current, long size, String roleName, String roleCode) {
		Specification<Role> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (StrUtil.isNotBlank(roleName)) {
				predicates.add(cb.like(root.get("roleName"), "%" + roleName + "%"));
			}
			if (StrUtil.isNotBlank(roleCode)) {
				predicates.add(cb.like(root.get("roleCode"), "%" + roleCode + "%"));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		PageRequest pageable = PageRequest.of((int) Math.max(current - 1, 0),
				(int) (size <= 0 ? 10 : size), Sort.by(Sort.Direction.ASC, "id"));
		Page<Role> result = roleRepository.findAll(spec, pageable);
		return PageData.of(result, toRoleVOs(result.getContent()));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long saveRole(RoleSaveCmd cmd, Long operatorEmpId) {
		Role role = new Role();
		role.setRoleCode(cmd.getRoleCode());
		role.setRoleName(cmd.getRoleName());
		role.setDataScope(StrUtil.isBlank(cmd.getDataScope()) ? EmployeeConstants.SCOPE_STORE : cmd.getDataScope());
		role.setRemark(cmd.getRemark());
		role.setStatus(cmd.getStatus() == null ? EmployeeConstants.ROLE_ENABLED : cmd.getStatus());
		try {
			roleRepository.save(role);
		}
		catch (DataIntegrityViolationException e) {
			throw new BizException(ErrorCode.EMP_004, "角色编码已存在");
		}
		recordAudit(operatorEmpId, "ROLE_SAVE", role.getId(), null, JSONUtil.toJsonStr(cmd));
		return role.getId();
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateRole(Long roleId, RoleSaveCmd cmd, Long operatorEmpId) {
		Role existing = requireRole(roleId);
		// 内置角色编码是权限体系与登录侧的稳定锚点，禁止通过接口改写（前端仅做了置灰）
		if (Integer.valueOf(BUILTIN_YES).equals(existing.getIsBuiltin())
				&& !Objects.equals(existing.getRoleCode(), cmd.getRoleCode())) {
			throw new BizException(ErrorCode.EMP_004, "内置角色编码不可修改");
		}
		String beforeJson = JSONUtil.toJsonStr(existing);

		if (cmd.getRoleCode() != null) {
			existing.setRoleCode(cmd.getRoleCode());
		}
		if (cmd.getRoleName() != null) {
			existing.setRoleName(cmd.getRoleName());
		}
		if (cmd.getDataScope() != null) {
			existing.setDataScope(cmd.getDataScope());
		}
		if (cmd.getRemark() != null) {
			existing.setRemark(cmd.getRemark());
		}
		if (cmd.getStatus() != null) {
			existing.setStatus(cmd.getStatus());
		}
		try {
			roleRepository.save(existing);
		}
		catch (DataIntegrityViolationException e) {
			throw new BizException(ErrorCode.EMP_004, "角色编码已存在");
		}

		permissionCacheService.evictByRoleId(roleId);
		Role after = roleRepository.findById(roleId).orElse(existing);
		recordAudit(operatorEmpId, "ROLE_SAVE", roleId, beforeJson, JSONUtil.toJsonStr(after));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteRole(Long roleId, Long operatorEmpId) {
		Role existing = requireRole(roleId);
		if (Integer.valueOf(BUILTIN_YES).equals(existing.getIsBuiltin())) {
			throw new BizException(ErrorCode.EMP_004, "内置角色禁止删除");
		}
		// 角色仍被员工持有时禁止删除：否则员工会残留指向已软删角色的绑定，
		// 权限虽立即失效，但后续换绑与审计都难以追溯（前端同样会置灰删除按钮）。
		long assigned = employeeRoleRepository.countByRoleId(roleId);
		if (assigned > 0) {
			throw new BizException(ErrorCode.EMP_004, "角色已分配给员工，请先换绑后再删除");
		}

		String beforeJson = JSONUtil.toJsonStr(existing);
		// 软删角色本身；权限绑定是纯关联行，物理删除避免孤儿与唯一键占用
		rolePermissionRepository.physicalDeleteByRoleId(roleId);
		roleRepository.softDeleteById(roleId);
		permissionCacheService.evictByRoleId(roleId);
		recordAudit(operatorEmpId, "ROLE_SAVE", roleId, beforeJson, null);
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void assignPermissions(Long roleId, List<Long> permIds, Long operatorEmpId) {
		requireRole(roleId);
		List<Long> targets = distinctIds(permIds);
		if (!targets.isEmpty()) {
			List<Permission> permissions = permissionRepository.findAllByIdIn(targets);
			if (permissions.size() != targets.size()) {
				throw new BizException(ErrorCode.EMP_004, "权限点不存在");
			}
			boolean containsGroup = permissions.stream()
				.anyMatch(p -> !Integer.valueOf(PERM_TYPE_API).equals(p.getPermType()));
			if (containsGroup) {
				throw new BizException(ErrorCode.EMP_004, "业务域分组节点不可直接授权");
			}
		}

		List<Long> before = listRolePermIds(roleId);
		// 物理删除旧绑定：逻辑删除会保留 UK(role_id, perm_id) 占用，导致重复授权被唯一键吞掉
		rolePermissionRepository.physicalDeleteByRoleId(roleId);
		for (Long permId : targets) {
			RolePermission binding = new RolePermission();
			binding.setRoleId(roleId);
			binding.setPermId(permId);
			try {
				rolePermissionRepository.save(binding);
			}
			catch (DataIntegrityViolationException ignored) {
				// UK(role_id, perm_id) 幂等：绑定已存在即视为成功
			}
		}

		permissionCacheService.evictByRoleId(roleId);
		recordAudit(operatorEmpId, "ROLE_PERM_ASSIGN", roleId, JSONUtil.toJsonStr(before),
				JSONUtil.toJsonStr(targets));
	}

	@Override
	public List<Long> listRolePermIds(Long roleId) {
		return rolePermissionRepository.findAllByRoleId(roleId)
			.stream()
			.map(RolePermission::getPermId)
			.filter(Objects::nonNull)
			.toList();
	}

	private Role requireRole(Long roleId) {
		Role role = roleId == null ? null : roleRepository.findById(roleId).orElse(null);
		if (role == null) {
			throw new BizException(ErrorCode.EMP_004, "角色不存在");
		}
		return role;
	}

	private List<Long> distinctIds(List<Long> ids) {
		if (CollUtil.isEmpty(ids)) {
			return List.of();
		}
		return ids.stream().filter(Objects::nonNull).distinct().toList();
	}

	private List<RoleVO> toRoleVOs(List<Role> roles) {
		if (CollUtil.isEmpty(roles)) {
			return List.of();
		}
		List<Long> roleIds = roles.stream().map(Role::getId).toList();
		Map<Long, List<Long>> permIdsByRole = rolePermissionRepository.findAllByRoleIdIn(roleIds)
			.stream()
			.collect(Collectors.groupingBy(RolePermission::getRoleId,
					Collectors.mapping(RolePermission::getPermId, Collectors.toList())));

		List<RoleVO> result = new ArrayList<>(roles.size());
		for (Role role : roles) {
			RoleVO vo = new RoleVO();
			vo.setId(role.getId());
			vo.setRoleCode(role.getRoleCode());
			vo.setRoleName(role.getRoleName());
			vo.setDataScope(role.getDataScope());
			vo.setRemark(role.getRemark());
			vo.setStatus(role.getStatus());
			vo.setIsBuiltin(role.getIsBuiltin());
			vo.setPermIds(permIdsByRole.getOrDefault(role.getId(), List.of()));
			result.add(vo);
		}
		return result;
	}

	private void recordAudit(Long operatorEmpId, String action, Long targetId, String beforeJson, String afterJson) {
		OperationLogCmd cmd = new OperationLogCmd();
		cmd.setOperatorEmpId(operatorEmpId);
		cmd.setOperatorType(OPERATOR_TYPE_EMPLOYEE);
		cmd.setModule(MODULE_SYS);
		cmd.setAction(action);
		cmd.setTargetType(TARGET_ROLE);
		cmd.setTargetId(targetId);
		cmd.setBeforeJson(beforeJson);
		cmd.setAfterJson(afterJson);
		operationLogService.record(cmd);
	}

}