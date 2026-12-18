package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.DailySettlementQuery;
import com.fci.store.dto.DailySettlementSaveCmd;
import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.SettlementReviewCmd;

public interface DailySettlementService {

    Long submit(DailySettlementSaveCmd cmd);

    void review(Long id, SettlementReviewCmd cmd);

    PageResult<DailySettlementVO> page(DailySettlementQuery query);
}