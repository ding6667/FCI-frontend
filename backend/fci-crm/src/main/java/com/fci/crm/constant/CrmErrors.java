package com.fci.crm.constant;

/**
 * CRM 域错误码，沿用《接口契约》MBR_/MKT_ 口径。
 *
 * <p>fci-common 的 ErrorCode 不新增枚举，避免改动公共模块；这里以字符串码抛 BizException。</p>
 *
 * @author fci-crm
 */
public final class CrmErrors {

	private CrmErrors() {
	}

	public static final String MBR_001 = "MBR_001";

	public static final String MBR_002 = "MBR_002";

	public static final String MBR_003 = "MBR_003";

	public static final String MBR_004 = "MBR_004";

	public static final String MBR_005 = "MBR_005";

	public static final String MKT_001 = "MKT_001";

	public static final String MKT_002 = "MKT_002";

	public static final String MKT_003 = "MKT_003";

	public static final String MKT_004 = "MKT_004";

	public static final String MKT_005 = "MKT_005";

	public static final String MKT_006 = "MKT_006";

	public static final String MKT_007 = "MKT_007";

	public static final String MKT_008 = "MKT_008";

	public static final String MKT_009 = "MKT_009";

	public static final String MEMBER_NOT_FOUND = "会员不存在";

	public static final String MEMBER_PHONE_EXISTS = "手机号已注册";

	public static final String MEMBER_POINTS_NOT_ENOUGH = "积分余额不足";

	public static final String MEMBER_ASSET_NOT_CLEARED = "账户资产未清退";

	public static final String MEMBER_INVALID = "会员已冻结或注销";

	public static final String COUPON_NOT_FOUND = "优惠券不存在";

	public static final String COUPON_EXPIRED = "优惠券已过期";

	public static final String COUPON_THRESHOLD_NOT_MET = "不满足使用门槛";

	public static final String COUPON_NOT_STACKABLE = "与活动互斥";

	public static final String COUPON_CHANNEL_MISMATCH = "渠道不适用";

	public static final String COUPON_STATE_ERROR = "券状态异常";

	public static final String COUPON_LIMIT_EXCEEDED = "超过限领张数";

	public static final String COUPON_SOLD_OUT = "券已发完";

	public static final String COUPON_PARTIAL_REFUND = "部分退款不退券";

}
