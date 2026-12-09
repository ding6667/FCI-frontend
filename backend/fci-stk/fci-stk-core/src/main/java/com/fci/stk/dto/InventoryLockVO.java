package com.fci.stk.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 库存锁定视图。
 *
 * @author fci
 */
@Data
@Schema(description = "库存锁定视图")
public class InventoryLockVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "锁定记录ID")
	private Long id;

	@Schema(description = "锁定流水号")
	private String lockNo;

	@Schema(description = "订单ID（逻辑外键）")
	private Long orderId;

	@Schema(description = "订单号冗余")
	private String orderNo;

	@Schema(description = "锁定批次ID")
	private Long batchId;

	@Schema(description = "SKU ID")
	private Long skuId;

	@Schema(description = "门店ID")
	private Long storeId;

	@Schema(description = "锁定量")
	private BigDecimal lockQty;

	@Schema(description = "已释放量")
	private BigDecimal releasedQty;

	@Schema(description = "已扣减量")
	private BigDecimal deductedQty;

	@Schema(description = "锁定时间")
	private Instant lockTime;

	@Schema(description = "计划释放时间（T+10min，BR-16）")
	private Instant releaseTime;

	@Schema(description = "状态：0-锁定中 1-已扣减 2-已释放 3-部分扣减")
	private Byte status;

	@Schema(description = "释放原因：超时未支付/顾客取消/缺货关闭")
	private String releaseReason;

	@Schema(description = "创建时间")
	private Instant createTime;

	@Schema(description = "更新时间")
	private Instant updateTime;

}