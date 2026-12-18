package com.fci.pur.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * 供应商档案出参（含证照清单）。
 *
 * @author fci
 */
@Data
@Schema(description = "供应商档案出参")
public class SupplierVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "供应商ID", example = "1")
	private Long id;

	@Schema(description = "供应商编码", example = "SUP-0001")
	private String supplierCode;

	@Schema(description = "供应商名称", example = "都江堰猕猴桃合作社")
	private String supplierName;

	@Schema(description = "类型：1-产地合作社 2-一批商 3-二批商 4-品牌直供", example = "1")
	private Byte supplierType;

	@Schema(description = "联系人", example = "王建国")
	private String contactPerson;

	@Schema(description = "联系电话", example = "13800000001")
	private String contactPhone;

	@Schema(description = "纳税人识别号", example = "91510181MA6C1234X5")
	private String taxNo;

	@Schema(description = "主营产地", example = "四川都江堰")
	private String mainOrigin;

	@Schema(description = "账期天数", example = "15")
	private Integer creditDays;

	@Schema(description = "报价折扣率", example = "0.9500")
	private BigDecimal quoteDiscount;

	@Schema(description = "主体资质到期日 yyyy-MM-dd", example = "2027-06-30")
	private LocalDate qualificationExpireDate;

	@Schema(description = "合作评分", example = "92.50")
	private BigDecimal cooperationScore;

	@Schema(description = "合作状态：0-暂停 1-合作中 2-黑名单", example = "1")
	private Byte coopStatus;

	@Schema(description = "审核状态：0-待审 1-通过 2-驳回", example = "1")
	private Byte auditStatus;

	@Schema(description = "备注", example = "夏季供货为主")
	private String remark;

	@Schema(description = "证照清单", example = "[]")
	private List<SupplierCertificateVO> certificates;

	@Schema(description = "创建时间", example = "2026-12-08T10:00:00Z")
	private Instant createTime;

	@Schema(description = "更新时间", example = "2026-12-08T10:00:00Z")
	private Instant updateTime;

}