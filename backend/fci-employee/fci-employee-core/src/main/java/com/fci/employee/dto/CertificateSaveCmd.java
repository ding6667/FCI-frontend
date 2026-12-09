package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 员工证照保存入参（hr-phase2-design.md §4.5）。
 *
 * @author fci
 */
@Data
@Schema(description = "员工证照保存入参")
public class CertificateSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@NotNull(message = "员工ID不能为空")
	@Schema(description = "员工ID", example = "1")
	private Long employeeId;

	@NotBlank(message = "证照类型不能为空")
	@Schema(description = "证照类型：HEALTH/ONBOARD/TRAINING/OTHER", example = "HEALTH")
	private String certType;

	@Schema(description = "证照编号", example = "HC-1001")
	private String certNo;

	@Schema(description = "签发机构", example = "成都市市场监督管理局")
	private String issuer;

	@Schema(description = "生效日期 yyyy-MM-dd", example = "2026-01-01")
	private LocalDate validFrom;

	@Schema(description = "到期日期 yyyy-MM-dd", example = "2028-12-31")
	private LocalDate validTo;

	@Schema(description = "附件地址，可空", example = "health-cert-1001.jpg")
	private String attachment;

}