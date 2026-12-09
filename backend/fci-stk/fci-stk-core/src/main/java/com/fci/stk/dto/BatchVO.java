package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 库存批次视图。
 *
 * @author fci
 */
@Data
@Schema(description = "库存批次视图")
public class BatchVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "批次ID")
	private Long id;

	@Schema(description = "批次号")
	private String batchNo;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "所在门店/仓")
	private Long storeId;

	@Schema(description = "当前陈列位")
	private Long shelfPositionId;

	@Schema(description = "来源验收单ID")
	private Long receiptId;

	@Schema(description = "来源采购单ID")
	private Long poId;

	@Schema(description = "供应商ID")
	private Long supplierId;

	@Schema(description = "等级快照")
	private String grade;

	@Schema(description = "入库量")
	private BigDecimal inQty;

	@Schema(description = "可售量")
	private BigDecimal availableQty;

	@Schema(description = "锁定量")
	private BigDecimal lockedQty;

	@Schema(description = "已售量（累计）")
	private BigDecimal soldQty;

	@Schema(description = "损耗量")
	private BigDecimal wasteQty;

	@Schema(description = "生产日期/采摘日期")
	private LocalDate productionDate;

	@Schema(description = "到期日")
	private LocalDate expireDate;

	@Schema(description = "剩余效期天数（DI-04）")
	private Integer remainingDays;

	@Schema(description = "是否已触发临期（BR-13）：0-否 1-是")
	private Byte nearExpiryFlag;

	@Schema(description = "当前折价率（BR-05 阶梯档）")
	private BigDecimal discountRate;

	@Schema(description = "批次成本")
	private BigDecimal costPrice;

	@Schema(description = "状态：0-在库 1-临期 2-折价中 3-停售 4-已清 5-已报损")
	private Byte status;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}