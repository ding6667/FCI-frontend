package com.fci.fin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 发票域出入参容器。
 */
public final class InvoiceDtos {

	private InvoiceDtos() {
	}

	@Data
	@Schema(description = "开票申请入参")
	public static class InvoiceApplyCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "订单ID", example = "90001", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "订单ID不能为空")
		private Long orderId;

		@Schema(description = "会员ID，非会员为 0", example = "1", defaultValue = "0")
		private Long memberId = 0L;

		@Schema(description = "抬头类型：1-个人 2-企业", example = "2", defaultValue = "1")
		private Integer titleType = 1;

		@Schema(description = "购方名称", example = "果链智联科技有限公司", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "购方名称不能为空")
		private String buyerName;

		@Schema(description = "购方税号（企业抬头必填）", example = "91310115MA1K3XYZ9Q")
		private String buyerTaxNo;

		@Schema(description = "购方手机", example = "13800138000")
		private String buyerPhone;

		@Schema(description = "接收邮箱", example = "finance@fci.com")
		private String buyerEmail;

		@Schema(description = "发票种类：1-电子普票 2-纸质专票 3-电子专票", example = "3", defaultValue = "1")
		private Integer invoiceType = 1;

		@Schema(description = "价税合计（TODO 调订单域取实付金额校验）", example = "128.00",
				requiredMode = Schema.RequiredMode.REQUIRED)
		@NotNull(message = "价税合计不能为空")
		private BigDecimal amountWithTax;

		@Schema(description = "税率，鲜活农产品多为 0", example = "0.0000", defaultValue = "0.0000")
		private BigDecimal taxRate = BigDecimal.ZERO;

		@Schema(description = "开票行明细 JSON", example = "[{\"name\":\"红富士苹果\",\"qty\":2,\"amount\":128.00}]")
		private String itemJson;

		@Schema(description = "备注", example = "请开具电子专票")
		private String remark;

	}

	@Data
	@Schema(description = "开票结果回填入参（开票平台回调 / 财务操作）")
	public static class InvoiceIssueCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "开票状态：1-已开具 2-开具失败", example = "1", defaultValue = "1")
		@NotNull(message = "开票状态不能为空")
		private Integer issueStatus;

		@Schema(description = "税务发票号码", example = "044031900111")
		private String taxInvoiceNo;

		@Schema(description = "开具时间", example = "2026-12-09T11:00:00")
		private LocalDateTime issueTime;

		@Schema(description = "发票文件地址", example = "https://fci.com/invoice/20261209/xxx.pdf")
		private String pdfUrl;

		@Schema(description = "备注", example = "免税农产品")
		private String remark;

	}

	@Data
	@Schema(description = "红冲入参")
	public static class InvoiceRedCmd implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "红字发票号码", example = "044031900222")
		private String redInvoiceNo;

		@Schema(description = "红冲原因", example = "整单退货", requiredMode = Schema.RequiredMode.REQUIRED)
		@NotBlank(message = "红冲原因不能为空")
		private String reason;

	}

	@Data
	@Schema(description = "发票查询条件")
	public static class InvoiceQuery implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "当前页码", example = "1", defaultValue = "1")
		private long current = 1;

		@Schema(description = "每页条数", example = "10", defaultValue = "10")
		private long size = 10;

		@Schema(description = "订单ID", example = "90001")
		private Long orderId;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "开票状态：0-申请中 1-已开具 2-失败 3-已红冲 4-已作废", example = "1")
		private Integer issueStatus;

	}

	@Data
	@Schema(description = "发票视图")
	public static class InvoiceVO implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		@Schema(description = "发票ID", example = "1")
		private Long id;

		@Schema(description = "申请单号", example = "INV20261209001")
		private String invoiceNo;

		@Schema(description = "税务发票号", example = "044031900111")
		private String taxInvoiceNo;

		@Schema(description = "订单ID", example = "90001")
		private Long orderId;

		@Schema(description = "会员ID", example = "1")
		private Long memberId;

		@Schema(description = "抬头类型：1-个人 2-企业", example = "2")
		private Integer titleType;

		@Schema(description = "购方名称", example = "果链智联科技有限公司")
		private String buyerName;

		@Schema(description = "购方税号", example = "91310115MA1K3XYZ9Q")
		private String buyerTaxNo;

		@Schema(description = "发票种类", example = "3")
		private Integer invoiceType;

		@Schema(description = "价税合计", example = "128.00")
		private BigDecimal amountWithTax;

		@Schema(description = "税率", example = "0.0000")
		private BigDecimal taxRate;

		@Schema(description = "税额", example = "0.00")
		private BigDecimal taxAmount;

		@Schema(description = "申请时间", example = "2026-12-09T10:30:00")
		private LocalDateTime applyTime;

		@Schema(description = "开具时间", example = "2026-12-09T11:00:00")
		private LocalDateTime issueTime;

		@Schema(description = "开票状态：0-申请中 1-已开具 2-失败 3-已红冲 4-已作废", example = "1")
		private Integer issueStatus;

		@Schema(description = "红字发票号", example = "044031900222")
		private String redInvoiceNo;

		@Schema(description = "发票文件地址", example = "https://fci.com/invoice/20261209/xxx.pdf")
		private String pdfUrl;

		@Schema(description = "备注", example = "免税农产品")
		private String remark;

	}

}
