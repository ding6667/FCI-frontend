package com.fci.crm.service;

import com.fci.common.api.PageResult;
import com.fci.crm.dto.MemberDtos.MemberLevelVO;
import com.fci.crm.dto.MemberDtos.MemberQuery;
import com.fci.crm.dto.MemberDtos.MemberRegisterCmd;
import com.fci.crm.dto.MemberDtos.MemberSnapshotVO;
import com.fci.crm.dto.MemberDtos.MemberUpdateCmd;
import com.fci.crm.dto.MemberDtos.MemberVO;
import com.fci.crm.dto.MemberDtos.PointsChangeCmd;
import com.fci.crm.dto.MemberDtos.PointsRecordVO;

import java.util.List;

/**
 * 会员档案与积分服务（REQ-MEMBER-001～007）。
 */
public interface MemberService {

	MemberVO register(MemberRegisterCmd cmd);

	MemberVO getMember(Long memberId);

	MemberVO getByPhone(String phone);

	PageResult<MemberVO> pageMembers(MemberQuery query);

	MemberVO updateMember(Long memberId, MemberUpdateCmd cmd);

	void cancelMember(Long memberId);

	PointsRecordVO changePoints(Long memberId, PointsChangeCmd cmd);

	PageResult<PointsRecordVO> pagePoints(Long memberId, long current, long size);

	MemberSnapshotVO snapshot(Long memberId);

	List<MemberLevelVO> listLevels();

}
