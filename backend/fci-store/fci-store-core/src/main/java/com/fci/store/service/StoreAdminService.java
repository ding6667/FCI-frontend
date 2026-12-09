package com.fci.store.service;

import com.fci.common.api.PageResult;
import com.fci.store.dto.StoreQuery;
import com.fci.store.dto.StoreSaveCmd;
import com.fci.store.dto.StoreVO;

/**
 * 门店档案维护服务。
 */
public interface StoreAdminService {

    Long create(StoreSaveCmd cmd);

    void update(Long id, StoreSaveCmd cmd);

    void delete(Long id);

    StoreVO detail(Long id);

    PageResult<StoreVO> page(StoreQuery query);
}