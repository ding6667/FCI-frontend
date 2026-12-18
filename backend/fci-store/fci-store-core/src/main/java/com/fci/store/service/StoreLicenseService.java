package com.fci.store.service;

import com.fci.store.dto.LicenseExpiryVO;
import com.fci.store.dto.StoreLicenseSaveCmd;
import com.fci.store.dto.StoreLicenseVO;

import java.util.List;

/**
 * 门店证照维护与到期预警服务。
 */
public interface StoreLicenseService {

    Long create(StoreLicenseSaveCmd cmd);

    void update(Long id, StoreLicenseSaveCmd cmd);

    void delete(Long id);

    List<StoreLicenseVO> listByStore(Long storeId);

    List<LicenseExpiryVO> expiryWarnings(Integer warnDays);
}