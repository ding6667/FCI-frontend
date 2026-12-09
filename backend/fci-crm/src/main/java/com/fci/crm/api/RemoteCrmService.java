package com.fci.crm.api;

import com.fci.common.api.ApiResult;
import com.fci.crm.dto.CouponDtos.CouponRollbackCmd;
import com.fci.crm.dto.CouponDtos.CouponUseCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyCmd;
import com.fci.crm.dto.CouponDtos.CouponVerifyVO;
import com.fci.crm.dto.CouponDtos.MemberCouponVO;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * CRM 对外预留契约（cloud 形态），订单/收银/营销等域按此声明客户端即可调用。
 *
 * <p>本服务不启用 {@code @EnableFeignClients}，该接口仅作为契约声明；服务端实现在
 * {@code InnerCrmController}，路径与下述方法一一对应。</p>
 *
 * @author 韩德沛 2400580417
 */
@FeignClient(contextId = "remoteCrmService", name = "fci-crm", path = "/inner/crm")
public interface RemoteCrmService {

	/**
	 * 会员资产快照：等级折扣率、积分倍率、积分余额、信用分。
	 * @param memberId 会员ID，0 表示散客
	 */
	@GetMapping("/members/{id}/snapshot")
	ApiResult<MemberSnapshotVO> snapshot(@PathVariable("id") Long memberId);

	/**
	 * 按手机号取会员快照（收银台扫码识别会员）。
	 */
	@GetMapping("/members/by-phone/snapshot")
	ApiResult<MemberSnapshotVO> snapshotByPhone(@RequestParam("phone") String phone);

	/**
	 * 订单生效 / 退款时记账；幂等键为 source + changeType + refNo。
	 */
	@PostMapping("/members/{id}/points")
	ApiResult<PointsRecordVO> addPoints(@PathVariable("id") Long memberId, @RequestBody PointsChangeCmd cmd);

	/**
	 * 券核销校验：0→1 锁定并返回抵扣额与应付金额。
	 */
	@PostMapping("/coupons/verify")
	ApiResult<CouponVerifyVO> verifyCoupon(@RequestBody CouponVerifyCmd cmd);

	/**
	 * 券核销确认：1→2 已使用，重复调用幂等。
	 */
	@PostMapping("/coupons/confirm")
	ApiResult<MemberCouponVO> confirmCoupon(@RequestBody CouponUseCmd cmd);

	/**
	 * 整单退款退券；部分退款返回 MKT_009。
	 */
	@PostMapping("/coupons/rollback")
	ApiResult<MemberCouponVO> rollbackCoupon(@RequestBody CouponRollbackCmd cmd);

}
