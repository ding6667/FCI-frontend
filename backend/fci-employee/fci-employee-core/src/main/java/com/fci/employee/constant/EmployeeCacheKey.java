package com.fci.employee.constant;

/**
 * 员工域 Redis 键，键名模板集中在此，禁止在业务代码中拼接字符串。
 *
 * @author employee-system
 */
public final class EmployeeCacheKey {

	private static final String LOGIN_FAIL_PREFIX = "fci:emp:login:fail:";

	private static final String LOGIN_LOCK_PREFIX = "fci:emp:login:lock:";

	private static final String PERMS_PREFIX = "fci:emp:perms:";

	private EmployeeCacheKey() {
	}

	/**
	 * 登录失败计数键
	 * @param loginName 登录名
	 * @return Redis 键
	 */
	public static String loginFail(String loginName) {
		return LOGIN_FAIL_PREFIX + loginName;
	}

	/**
	 * 登录锁定标记键
	 * @param loginName 登录名
	 * @return Redis 键
	 */
	public static String loginLock(String loginName) {
		return LOGIN_LOCK_PREFIX + loginName;
	}

	/**
	 * 员工权限码集合缓存键
	 * @param empId 员工ID
	 * @return Redis 键
	 */
	public static String perms(Long empId) {
		return PERMS_PREFIX + empId;
	}

	/**
	 * 员工权限码缓存键通配模式，仅用于整体失效
	 * @return Redis 键模式
	 */
	public static String permsPattern() {
		return PERMS_PREFIX + "*";
	}

}