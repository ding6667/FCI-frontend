package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 员工分页查询条件
 *
 * @author fci
 */
@Data
@Schema(description = "员工分页查询条件")
public class EmployeeQuery implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "当前页码", example = "1")
	private long current = 1;

	@Schema(description = "每页条数", example = "10")
	private long size = 10;

	@Schema(description = "员工编号（模糊）", example = "1001")
	private String empNo;

	@Schema(description = "姓名（模糊）", example = "陈店长")
	private String empName;

	@Schema(description = "手机号（模糊）", example = "13800000001")
	private String phone;

	@Schema(description = "所属门店ID", example = "1")
	private Long storeId;

	@Schema(description = "状态：0-离职 1-在职 2-冻结", example = "1")
	private Integer status;

	@Schema(description = "岗位（模糊）", example = "店长")
	private String jobTitle;

}