package com.fci.pur.constant;

/**
 * 采购域常量：单据状态机与业务规则编码（SCM 设计文档 §2.2、错误码字典）。
 *
 * @author fci
 */
public final class PurConstants {

	private PurConstants() {
	}

	/** 供应商合作状态：0-暂停 1-合作中 2-黑名单。 */
	public static final byte SUPPLIER_COOP_PAUSED = 0;

	public static final byte SUPPLIER_COOP_ACTIVE = 1;

	public static final byte SUPPLIER_COOP_BLACKLIST = 2;

	/** 供应商审核状态：0-待审 1-通过 2-驳回。 */
	public static final byte SUPPLIER_AUDIT_PENDING = 0;

	public static final byte SUPPLIER_AUDIT_PASS = 1;

	public static final byte SUPPLIER_AUDIT_REJECTED = 2;

	/** 采购单状态：0-草稿 1-待审批 2-已下达 3-部分到货 4-已完成 5-已关闭 6-已作废。 */
	public static final byte PO_DRAFT = 0;

	public static final byte PO_PENDING_APPROVAL = 1;

	public static final byte PO_RELEASED = 2;

	public static final byte PO_PARTIAL_ARRIVED = 3;

	public static final byte PO_COMPLETED = 4;

	public static final byte PO_CLOSED = 5;

	public static final byte PO_VOIDED = 6;

	/** 验收单状态：0-待验收 1-合格入库 2-部分拒收 3-整批拒收。 */
	public static final byte RECEIPT_PENDING = 0;

	public static final byte RECEIPT_PASSED = 1;

	public static final byte RECEIPT_PARTIAL_REJECTED = 2;

	public static final byte RECEIPT_REJECTED = 3;

	/** 索证校验结果：0-未校验 1-齐全 2-缺失（BR-09）。 */
	public static final byte CERT_CHECK_UNCHECKED = 0;

	public static final byte CERT_CHECK_PASSED = 1;

	public static final byte CERT_CHECK_MISSING = 2;

	/** 采购类型：1-中心仓集采 2-门店直采 3-临期补采 4-果切转制领料。 */
	public static final byte PO_TYPE_CENTER = 1;

	public static final byte PO_TYPE_STORE = 2;

	public static final byte PO_TYPE_NEAR_EXPIRY = 3;

	public static final byte PO_TYPE_REPROCESS = 4;

	/** 证照类型（BR-09）。 */
	public static final String CERT_BUSINESS_LICENSE = "BUSINESS_LICENSE";

	public static final String CERT_FOOD_LICENSE = "FOOD_LICENSE";

	public static final String CERT_QUARANTINE = "QUARANTINE";

	public static final String CERT_IMPORT = "IMPORT";

	public static final String CERT_ORIGIN = "ORIGIN";

	/** 实测定级（BR-08）。 */
	public static final String GRADE_OUT = "等外";

	/** 错误码前缀（错误码字典 PUR_001~PUR_006）。 */
	public static final String ERR_SUPPLIER_NOT_ORDERABLE = "PUR_001";

	public static final String ERR_APPROVAL_REQUIRED = "PUR_002";

	public static final String ERR_QUALIFICATION_MISSING = "PUR_003";

	public static final String ERR_CERT_INCOMPLETE = "PUR_004";

	public static final String ERR_WHOLE_REJECT = "PUR_005";

	public static final String ERR_UNFINISHED_RECEIPT = "PUR_006";

}