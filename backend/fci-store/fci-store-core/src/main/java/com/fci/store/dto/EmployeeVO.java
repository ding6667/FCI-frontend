package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class EmployeeVO {

    @Schema(description = "员工ID", defaultValue = "0", example = "1")
    private Long empId;

    @Schema(description = "员工姓名", defaultValue = "张三", example = "张三")
    private String empName;

    @Schema(description = "员工工号", defaultValue = "E0001", example = "E0001")
    private String empNo;
}