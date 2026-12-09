package com.fci.crm.constant;

/**
 * CRM 域枚举口径，与 docs/ddl/fci_crm.sql 注释逐项对齐。
 *
 * @author fci-crm
 */
public final class CrmConstants {

	private CrmConstants() {
	}

	/** 会员状态：0-冻结 1-正常 2-已注销 */
	public static final int MEMBER_FROZEN = 0;

	public static final int MEMBER_ACTIVE = 1;

	public static final int MEMBER_CANCELLED = 2;

	/** 积分变动类型：1-消费获积 2-退款扣回 3-积分兑换 4-过期清零 5-人工调整 6-赔付赠送 */
	public static final int POINTS_EARN = 1;

	public static final int POINTS_REFUND = 2;

	public static final int POINTS_EXCHANGE = 3;

	public static final int POINTS_EXPIRE = 4;

	public static final int POINTS_MANUAL = 5;

	public static final int POINTS_COMPENSATION = 6;

	/** 券模板状态：0-草稿 1-发放中 2-已停发 3-已结束 */
	public static final int COUPON_DRAFT = 0;

	public static final int COUPON_ISSUING = 1;

	public static final int COUPON_STOPPED = 2;

	public static final int COUPON_FINISHED = 3;

	/** 会员持券状态：0-未使用 1-使用中 2-已使用 3-已过期 4-已退回 */
	public static final int COUPON_UNUSED = 0;

	public static final int COUPON_IN_USE = 1;

	public static final int COUPON_USED = 2;

	public static final int COUPON_EXPIRED = 3;

	public static final int COUPON_ROLLED_BACK = 4;

	/** 触达任务状态：0-待执行 1-执行中 2-已完成 3-已终止 */
	public static final int TASK_PENDING = 0;

	public static final int TASK_RUNNING = 1;

	public static final int TASK_DONE = 2;

	public static final int TASK_ABORTED = 3;

	/** 触达回执发送状态：0-待发送 1-成功 2-失败 3-退订 */
	public static final int RECEIPT_PENDING = 0;

	public static final int RECEIPT_SENT = 1;

	public static final int RECEIPT_FAILED = 2;

	public static final int RECEIPT_UNSUBSCRIBED = 3;

	/** 积分自然过期周期（天），BR-31 */
	public static final int POINTS_VALID_DAYS = 365;

	/** 信用分默认值，BR-25 */
	public static final int DEFAULT_CREDIT_SCORE = 60;

	/** 普通会员等级编码 */
	public static final String LEVEL_NORMAL = "NORMAL";

	/** 散客会员 ID 占位 */
	public static final long GUEST_MEMBER_ID = 0L;

}
