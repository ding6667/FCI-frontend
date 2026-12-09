package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台档案分页查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "平台档案分页查询条件")
public class PlatformQuery extends BaseQuery {

	@Schema(description = "平台编码或名称（模糊）", defaultValue = "美团", example = "美团")
	private String keyword;

	@Schema(description = "状态：0-停用 1-启用", defaultValue = "1", example = "1")
	private Integer status;

}