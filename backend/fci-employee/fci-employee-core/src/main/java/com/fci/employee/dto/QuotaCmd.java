package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 授权额度设置入参
 *
 * @author fci
 */
@Data
@Schema(description = "授权额度设置入参")
public class QuotaCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "额度不能为空")
	@Schema(description = "可自批额度", example = "5000")
	private BigDecimal limit;

}