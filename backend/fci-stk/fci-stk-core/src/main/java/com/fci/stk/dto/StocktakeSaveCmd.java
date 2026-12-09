package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 盘点单保存入参（单头+明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "盘点单保存入参")
public class StocktakeSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "盘点单号不能为空")
	@Schema(description = "盘点单号", example = "ST2026120700001")
	private String stocktakeNo;

	@NotNull(message = "门店ID不能为空")
	@Schema(description = "门店ID", example = "1")
	private Long storeId;

	@Schema(description = "类型：1-全盘 2-循环盘 3-临期抽盘 4-交接班盘", example = "1")
	private Byte stocktakeType;

	@Schema(description = "盘点范围：分类/SKU/库区清单（JSON）", example = "{\"skus\":[1,2]}")
	private String scopeJson;

	@NotNull(message = "计划盘点日期不能为空")
	@Schema(description = "计划盘点日期 yyyy-MM-dd", example = "2026-12-07")
	private LocalDate planDate;

	@NotNull(message = "盘点人不能为空")
	@Schema(description = "盘点人", example = "1")
	private Long operatorEmpId;

	@NotEmpty(message = "盘点明细不能为空")
	@Valid
	@Schema(description = "盘点明细")
	private List<StocktakeItemCmd> items;

}