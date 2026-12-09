package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 员工证照视图（hr-phase2-design.md §4.5）。
 *
 * @author fci
 */
@Data
@Schema(description = "员工证照视图")
public class CertificateVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "证照ID")
	private Long id;

	@Schema(description = "员工ID")
	private Long employeeId;

	@Schema(description = "证照类型：HEALTH/ONBOARD/TRAINING/OTHER")
	private String certType;

	@Schema(description = "证照编号")
	private String certNo;

	@Schema(description = "签发机构")
	private String issuer;

	@Schema(description = "生效日期")
	private LocalDate validFrom;

	@Schema(description = "到期日期")
	private LocalDate validTo;

	@Schema(description = "附件地址")
	private String attachment;

	@Schema(description = "距到期剩余天数，已过期为负数")
	private Long remainingDays;

	@Schema(description = "创建时间")
	private LocalDateTime createTime;

	@Schema(description = "更新时间")
	private LocalDateTime updateTime;

}