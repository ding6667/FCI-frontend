package com.fci.employee.api.service;

import com.fci.employee.api.dto.LoadUserResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(contextId = "remoteEmployeeService", name = "fci-employee",
             path = "/inner/employee", url = "${fci.employee.base-url}")
public interface RemoteEmployeeService {

    @GetMapping("/load-user")
    LoadUserResponse loadUser(@RequestParam("account") String account);
}