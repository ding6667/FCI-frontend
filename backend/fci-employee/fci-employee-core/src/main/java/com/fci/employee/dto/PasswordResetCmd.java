package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 重置口令入参
 *
 * @author fci
 */
@Data
@Schema(description = "重置口令入参")
public class PasswordResetCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotBlank(message = "新口令不能为空")
	@Schema(description = "新口令（明文，服务端散列后存储）", example = "123456")
	private String newPassword;

}