package com.fci.fin.constant;

/**
 * FIN 域错误码，沿用《错误码字典》PAY_/REC_ 口径。
 *
 * <p>fci-common 的 ErrorCode 不改动，这里以字符串码抛 BizException。</p>
 *
 * @author 韩德沛 2400580417
 */
public final class FinErrors {

	private FinErrors() {
	}

	public static final String PAY_001 = "PAY_001";

	public static final String PAY_002 = "PAY_002";

	public static final String PAY_003 = "PAY_003";

	public static final String PAY_004 = "PAY_004";

	public static final String PAY_005 = "PAY_005";

	public static final String PAY_006 = "PAY_006";

	public static final String PAY_007 = "PAY_007";

	public static final String REC_001 = "REC_001";

	public static final String REC_002 = "REC_002";

	public static final String REC_003 = "REC_003";

	public static final String REC_004 = "REC_004";

	/** 发票域沿用指导书既有 INV_ 码：001-参数不合法 002-状态不允许 */
	public static final String INV_001 = "INV_001";

	public static final String INV_002 = "INV_002";

	public static final String PAY_AMOUNT_MISMATCH = "支付金额不符";

	public static final String PAY_DUPLICATE_CALLBACK = "重复回调";

	public static final String PAY_SIGN_INVALID = "签名校验失败";

	public static final String PAY_REFUND_EXCEEDED = "可退余额不足";

	public static final String PAY_NOT_SUCCESS = "原支付流水未成功";

	public static final String PAY_NOT_FOUND = "无支付记录";

	public static final String PAY_CHANNEL_UNAVAILABLE = "支付渠道不可用";

	public static final String REC_DUPLICATE_IMPORT = "账单重复导入";

	public static final String REC_UNMATCHED = "无法匹配转人工";

	public static final String REC_REASON_REQUIRED = "差异原因必填";

	public static final String REC_CREDIT_LIMIT = "挂账超上限";

	public static final String INVOICE_PARAM_INVALID = "开票参数不合法";

	public static final String INVOICE_STATE_ERROR = "开票状态不允许该操作";

}
