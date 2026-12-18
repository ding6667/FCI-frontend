package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.WeighingQuery;
import com.fci.store.dto.WeighingSaveCmd;
import com.fci.store.dto.WeighingVO;

public interface WeighingRecordService {

    Long save(WeighingSaveCmd cmd);

    PageResult<WeighingVO> page(WeighingQuery query);
}