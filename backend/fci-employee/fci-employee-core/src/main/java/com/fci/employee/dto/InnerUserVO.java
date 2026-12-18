package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 内部账号装载出参（design.md §5：empId/loginName/empName/storeId/pwdHash/status/roles/permissions）。
 *
 * <p>
 * 供 fci-auth 通过 Feign 装载身份并在 auth 侧完成口令校验，不对外暴露。
 * </p>
 */
@Data
@Schema(description = "内部账号装载出参")
public class InnerUserVO {

	@Schema(description = "员工ID", example = "1")
	private Long empId;

	@Schema(description = "登录名", example = "manager")
	private String loginName;

	@Schema(description = "姓名", example = "陈店长")
	private String empName;

	@Schema(description = "所属门店ID", example = "1")
	private Long storeId;

	@Schema(description = "口令散列（BCrypt）", example = "$2a$10$e0MYzXyjpJS7Pd0RVvHwHe1HlCS4bZJ18JuywdBLRZODJBS5tNUOI")
	private String pwdHash;

	@Schema(description = "状态：0-离职 1-在职 2-冻结", example = "1")
	private Integer status;

	@Schema(description = "角色编码列表", example = "[\"STORE_MANAGER\"]")
	private List<String> roles;

	@Schema(description = "权限码列表", example = "[\"employee:list\",\"employee:add\",\"employee:edit\"]")
	private List<String> permissions;

}
