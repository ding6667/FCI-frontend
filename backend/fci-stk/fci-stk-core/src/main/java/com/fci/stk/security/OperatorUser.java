package com.fci.stk.security;

/**
 * 当前登录人载体，由网关注入的 X-User-* 头解析而来。
 *
 * @param empId 员工ID
 * @param empName 员工姓名
 * @param storeId 归属门店ID
 * @param permissions 权限码清单
 * @author fci
 */
public record OperatorUser(Long empId, String empName, Long storeId, java.util.List<String> permissions) {
}