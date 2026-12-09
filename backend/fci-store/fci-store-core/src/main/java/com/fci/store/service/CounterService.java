package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.CounterQuery;
import com.fci.store.dto.CounterSaveCmd;
import com.fci.store.dto.CounterVO;

/**
 * 收银台与设备管理。
 */
public interface CounterService {

    Long create(CounterSaveCmd cmd);

    void update(Long id, CounterSaveCmd cmd);

    void delete(Long id);

    void changeStatus(Long id, Integer status);

    CounterVO findById(Long id);

    PageResult<CounterVO> page(CounterQuery query);
}