package com.fci.pur.api;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 供应商资质校验结果（BR-09 索证完整性，供验收入库前阻断）。
 *
 * @author fci
 */
@Data
@Schema(description = "供应商资质校验结果")
public class SupplierQualificationVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "供应商ID", example = "1")
	private Long supplierId;

	@Schema(description = "资质是否齐全（缺失即不得入库 PUR_003）", example = "false")
	private boolean qualified;

	@Schema(description = "缺失的证照类型清单", example = "[\"QUARANTINE\"]")
	private List<String> missingCertTypes;

	@Schema(description = "已过期证照类型清单", example = "[\"BUSINESS_LICENSE\"]")
	private List<String> expiredCertTypes;

}