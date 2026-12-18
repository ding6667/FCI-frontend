package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.FoodSafetyLedgerQuery;
import com.fci.store.dto.FoodSafetyLedgerSaveCmd;
import com.fci.store.dto.FoodSafetyLedgerVO;

/**
 * 食安台账录入与查询服务。
 */
public interface FoodSafetyLedgerService {

    Long create(FoodSafetyLedgerSaveCmd cmd);

    PageResult<FoodSafetyLedgerVO> page(FoodSafetyLedgerQuery query);
}