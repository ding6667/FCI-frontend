package com.fci.pur.api;

import java.io.Serial;
import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 供应商摘要（服务间传输对象，不含敏感资质明细）。
 *
 * @author fci
 */
@Data
@Schema(description = "供应商摘要")
public class SupplierSummaryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "供应商ID", example = "1")
	private Long id;

	@Schema(description = "供应商编码", example = "SUP-0001")
	private String supplierCode;

	@Schema(description = "供应商名称", example = "都江堰猕猴桃合作社")
	private String supplierName;

	@Schema(description = "账期天数", example = "15")
	private Integer creditDays;

	@Schema(description = "合作状态：0-暂停 1-合作中 2-黑名单", example = "1")
	private Byte coopStatus;

	@Schema(description = "主体资质到期日 yyyy-MM-dd", example = "2027-06-30")
	private String qualificationExpireDate;

	@Schema(description = "合作评分", example = "92.50")
	private java.math.BigDecimal cooperationScore;

}