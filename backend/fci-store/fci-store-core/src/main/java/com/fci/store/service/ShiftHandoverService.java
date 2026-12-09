package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.HandoverConfirmCmd;
import com.fci.store.dto.ShiftHandoverQuery;
import com.fci.store.dto.ShiftHandoverSaveCmd;
import com.fci.store.dto.ShiftHandoverVO;

/**
 * 交接班登记与确认。
 */
public interface ShiftHandoverService {

    Long create(ShiftHandoverSaveCmd cmd);

    void confirm(HandoverConfirmCmd cmd);

    ShiftHandoverVO findById(Long id);

    PageResult<ShiftHandoverVO> page(ShiftHandoverQuery query);
}