package com.fci.fin.constant;

import java.math.BigDecimal;

/**
 * FIN 域枚举口径，与 docs/ddl/fci_fin.sql 注释逐项对齐。
 *
 * @author 韩德沛 2400580417
 */
public final class FinConstants {

	private FinConstants() {
	}

	/** 支付状态：0-待支付 1-支付中 2-支付成功 3-支付失败 4-部分退款 5-全额退款 */
	public static final int PAY_WAIT = 0;

	public static final int PAY_PAYING = 1;

	public static final int PAY_SUCCESS = 2;

	public static final int PAY_FAILED = 3;

	public static final int PAY_PARTIAL_REFUND = 4;

	public static final int PAY_FULL_REFUND = 5;

	/** 支付渠道：1-现金 2-微信 3-支付宝 4-银联 5-平台代收 6-会员余额 7-离线POS挂账 */
	public static final int CHANNEL_CASH = 1;

	public static final int CHANNEL_WECHAT = 2;

	public static final int CHANNEL_ALIPAY = 3;

	public static final int CHANNEL_UNIONPAY = 4;

	public static final int CHANNEL_PLATFORM = 5;

	public static final int CHANNEL_BALANCE = 6;

	public static final int CHANNEL_OFFLINE_POS = 7;

	/** 支付对账状态：0-待对账 1-已平 2-差异 3-挂账 */
	public static final int RECON_STATUS_PENDING = 0;

	public static final int RECON_STATUS_FLAT = 1;

	public static final int RECON_STATUS_DIFF = 2;

	public static final int RECON_STATUS_CREDIT = 3;

	/** 发票状态：0-申请中 1-已开具 2-开具失败 3-已红冲 4-已作废 */
	public static final int INVOICE_APPLYING = 0;

	public static final int INVOICE_ISSUED = 1;

	public static final int INVOICE_FAILED = 2;

	public static final int INVOICE_RED = 3;

	public static final int INVOICE_VOID = 4;

	/** 发票抬头：1-个人 2-企业 */
	public static final int TITLE_PERSONAL = 1;

	public static final int TITLE_COMPANY = 2;

	/** 发票种类：1-电子普票 2-纸质专票 3-电子专票 */
	public static final int INVOICE_TYPE_E_NORMAL = 1;

	/** 对账匹配状态：0-待匹配 1-已匹配 2-平台单边 3-系统单边 4-金额不符 5-挂账 */
	public static final int MATCH_PENDING = 0;

	public static final int MATCH_MATCHED = 1;

	public static final int MATCH_PLATFORM_ONLY = 2;

	public static final int MATCH_SYSTEM_ONLY = 3;

	public static final int MATCH_AMOUNT_DIFF = 4;

	public static final int MATCH_CREDIT = 5;

	/** 匹配方式 */
	public static final String MATCH_METHOD_TRIPLE = "ORDER_NO_AMOUNT_TIME";

	public static final String MATCH_METHOD_MANUAL = "MANUAL";

	/** 成本口径：1-采购到货 2-移动加权 3-转制分摊 4-调拨入账 */
	public static final int COST_PURCHASE = 1;

	public static final int COST_WEIGHTED = 2;

	public static final int COST_PROCESS_SPLIT = 3;

	public static final int COST_TRANSFER = 4;

	/** BR-27 匹配时间窗（分钟） */
	public static final int MATCH_TIME_WINDOW_MINUTES = 30;

	/** BR-01 金额比较容差 */
	public static final BigDecimal AMOUNT_TOLERANCE = new BigDecimal("0.01");

	/** BR-26 挂账风控统计窗口（天） */
	public static final int CREDIT_WINDOW_DAYS = 7;

	/** 成本调整需审批的涨跌幅阈值（BR-14，暂定 20%） */
	public static final BigDecimal COST_APPROVAL_RATIO = new BigDecimal("0.20");

}
