package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 供应商证照保存入参（BR-09 索证完整性，UC-PUR-007）。
 *
 * @author fci
 */
@Data
@Schema(description = "供应商证照保存入参")
public class CertificateSaveCmd implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "证照记录ID，空为新建", example = "1")
	private Long id;

	@NotNull(message = "供应商ID不能为空")
	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@NotBlank(message = "证照类型不能为空")
	@Schema(description = "证照类型：BUSINESS_LICENSE/FOOD_LICENSE/QUARANTINE/NUCLEAR/IMPORT/ORIGIN", example = "QUARANTINE")
	private String certType;

	@NotBlank(message = "证照编号不能为空")
	@Schema(description = "证照编号", example = "JY-510181-2026-001")
	private String certNo;

	@Schema(description = "签发机构", example = "都江堰市农业农村局")
	private String issueOrg;

	@Schema(description = "生效日 yyyy-MM-dd", example = "2026-01-01")
	private LocalDate validFrom;

	@NotNull(message = "到期日不能为空")
	@Schema(description = "到期日 yyyy-MM-dd", example = "2027-12-31")
	private LocalDate validTo;

	@NotBlank(message = "扫描件地址不能为空")
	@Schema(description = "扫描件地址", example = "oss://cert/quarantine-001.jpg")
	private String fileUrl;

	@Schema(description = "校验状态：0-待验 1-有效 2-过期 3-缺失", example = "1")
	private Byte verifyStatus;

	@Schema(description = "到期前预警天数", example = "30")
	private Integer warnDays;

}