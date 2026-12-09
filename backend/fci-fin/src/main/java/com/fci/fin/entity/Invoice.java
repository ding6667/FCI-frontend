package com.fci.fin.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 电子发票（t_invoice）。
 */
@Data
@TableName("t_invoice")
public class Invoice implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@TableId(value = "id", type = IdType.AUTO)
	private Long id;

	private String invoiceNo;

	private String taxInvoiceNo;

	private Long orderId;

	private Long memberId;

	private Integer titleType;

	private String buyerName;

	private String buyerTaxNo;

	private String buyerPhone;

	private String buyerEmail;

	private Integer invoiceType;

	private BigDecimal amountWithTax;

	private BigDecimal taxRate;

	private BigDecimal taxAmount;

	private String itemJson;

	private LocalDateTime applyTime;

	private LocalDateTime issueTime;

	private Integer issueStatus;

	private String redInvoiceNo;

	private String pdfUrl;

	private Long operatorEmpId;

	private String remark;

	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;

	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;

	@TableLogic
	@TableField(fill = FieldFill.INSERT)
	private Integer isDeleted;

}
