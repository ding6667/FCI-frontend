package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 库存汇总视图。
 *
 * @author fci
 */
@Data
@Schema(description = "库存汇总视图")
public class InventoryVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "库存汇总ID")
	private Long id;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "门店ID")
	private Long storeId;

	@Schema(description = "后仓库存（未上架）")
	private BigDecimal warehouseQty;

	@Schema(description = "在架库存（可销售）")
	private BigDecimal shelfQty;

	@Schema(description = "冻结库存（已锁定待发货）")
	private BigDecimal frozenQty;

	@Schema(description = "可用库存（shelf_qty - frozen_qty）")
	private BigDecimal availableQty;

	@Schema(description = "在途量（调拨未入库）")
	private BigDecimal inTransitQty;

	@Schema(description = "安全余量快照（BR-03）")
	private BigDecimal safetyQty;

	@Schema(description = "是否低于补货阈值：0-否 1-是")
	private Byte warnFlag;

	@Schema(description = "最近盘点时间")
	private Instant lastCheckTime;

	@Schema(description = "乐观锁版本号，防超卖")
	private Integer version;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}