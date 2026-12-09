package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.ReservationQuery;
import com.fci.store.dto.ReservationSaveCmd;
import com.fci.store.dto.ReservationVO;
import com.fci.store.dto.ReservationVerifyCmd;

public interface ReservationService {

    Long create(ReservationSaveCmd cmd);

    void verify(Long id, ReservationVerifyCmd cmd);

    void cancel(Long id);

    PageResult<ReservationVO> page(ReservationQuery query);
}