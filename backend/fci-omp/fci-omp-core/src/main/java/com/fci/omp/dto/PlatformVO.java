package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台档案视图。
 */
@Data
@Schema(description = "平台档案视图")
public class PlatformVO {

	@Schema(description = "平台ID")
	private Long id;

	@Schema(description = "平台编码")
	private String platformCode;

	@Schema(description = "平台名称")
	private String platformName;

	@Schema(description = "对接方式：OPEN_API/PUSH/PULL")
	private String apiType;

	@Schema(description = "应用ID")
	private String appId;

	@Schema(description = "平台佣金率")
	private BigDecimal commissionRate;

	@Schema(description = "是否自动接单：0-否 1-是")
	private Integer autoAccept;

	@Schema(description = "同步状态：0-中断 1-正常 2-降级")
	private Integer syncStatus;

	@Schema(description = "最近同步时间")
	private LocalDateTime lastSyncTime;

	@Schema(description = "状态：0-停用 1-启用")
	private Integer status;

	@Schema(description = "创建时间")
	private LocalDateTime createTime;

	@Schema(description = "更新时间")
	private LocalDateTime updateTime;

}