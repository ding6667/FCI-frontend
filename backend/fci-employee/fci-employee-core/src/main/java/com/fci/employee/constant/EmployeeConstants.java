package com.fci.employee.constant;

/**
 * 员工域常量。
 *
 * @author employee-system
 */
public final class EmployeeConstants {

	private EmployeeConstants() {
	}

	/**
	 * 员工状态：离职
	 */
	public static final int STATUS_LEFT = 0;

	/**
	 * 员工状态：在职
	 */
	public static final int STATUS_ACTIVE = 1;

	/**
	 * 员工状态：冻结
	 */
	public static final int STATUS_FROZEN = 2;

	/**
	 * 角色状态：启用
	 */
	public static final int ROLE_ENABLED = 1;

	/**
	 * 未软删除标记
	 */
	public static final int NOT_DELETED = 0;

	/**
	 * 系统管理员角色编码
	 */
	public static final String ROLE_CODE_ADMIN = "ADMIN";

	/**
	 * 数据范围：全部
	 */
	public static final String SCOPE_ALL = "ALL";

	/**
	 * 数据范围：区域
	 */
	public static final String SCOPE_REGION = "REGION";

	/**
	 * 数据范围：本店
	 */
	public static final String SCOPE_STORE = "STORE";

	/**
	 * 数据范围：本人
	 */
	public static final String SCOPE_SELF = "SELF";

	/**
	 * 连续登录失败达到该次数即锁定
	 */
	public static final int MAX_LOGIN_FAIL_TIMES = 5;

	/**
	 * 登录失败计数 TTL（秒）
	 */
	public static final long LOGIN_FAIL_TTL_SECONDS = 1800L;

	/**
	 * 登录锁定 TTL（秒）
	 */
	public static final long LOGIN_LOCK_TTL_SECONDS = 1800L;

	/**
	 * 权限缓存 TTL（秒）
	 */
	public static final long PERM_CACHE_TTL_SECONDS = 300L;

	/**
	 * 登录锁定提示文案
	 */
	public static final String LOGIN_LOCKED_MESSAGE = "账号已锁定，请30分钟后重试";

	/**
	 * 密码授权类型
	 */
	public static final String GRANT_TYPE_PASSWORD = "password";

	/**
	 * 权限缓存中标记「已缓存但集合为空」的占位值，避免空集合反复回源
	 */
	public static final String EMPTY_PERM_MARKER = "-";

}