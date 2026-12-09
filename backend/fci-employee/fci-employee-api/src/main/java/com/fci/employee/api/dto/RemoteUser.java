package com.fci.employee.api.dto;

import java.util.List;

public record RemoteUser(Long empId, String loginName, String empName, Long storeId,
                         String pwdHash, Integer status, List<String> roles, List<String> permissions) {
}