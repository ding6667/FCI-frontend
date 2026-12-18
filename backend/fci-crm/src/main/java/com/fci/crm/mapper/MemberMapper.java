package com.fci.crm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fci.crm.entity.Member;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberMapper extends BaseMapper<Member> {
}
