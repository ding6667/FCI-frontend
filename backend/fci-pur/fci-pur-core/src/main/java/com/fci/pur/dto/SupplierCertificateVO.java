package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 供应商证照出参。
 *
 * @author fci
 */
@Data
@Schema(description = "供应商证照出参")
public class SupplierCertificateVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "证照记录ID", example = "1")
	private Long id;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "证照类型", example = "QUARANTINE")
	private String certType;

	@Schema(description = "证照编号", example = "JY-510181-2026-001")
	private String certNo;

	@Schema(description = "签发机构", example = "都江堰市农业农村局")
	private String issueOrg;

	@Schema(description = "生效日 yyyy-MM-dd", example = "2026-01-01")
	private LocalDate validFrom;

	@Schema(description = "到期日 yyyy-MM-dd", example = "2027-12-31")
	private LocalDate validTo;

	@Schema(description = "扫描件地址", example = "oss://cert/quarantine-001.jpg")
	private String fileUrl;

	@Schema(description = "校验状态：0-待验 1-有效 2-过期 3-缺失", example = "1")
	private Byte verifyStatus;

	@Schema(description = "到期前预警天数", example = "30")
	private Integer warnDays;

	@Schema(description = "最近核查日期 yyyy-MM-dd", example = "2026-11-01")
	private LocalDate lastCheckDate;

	@Schema(description = "剩余有效天数", example = "388")
	private Integer remainingDays;

	@Schema(description = "创建时间", example = "2026-12-08T10:00:00Z")
	private Instant createTime;

}