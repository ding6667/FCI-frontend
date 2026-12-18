package com.fci.store.service;

import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.dto.StoreDelivery;
import com.fci.store.dto.LicenseCheckVO;
import com.fci.store.dto.StoreVO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface StoreService {

    StoreBrief findBrief(Long id);

    List<StoreBrief> findBriefs(Collection<Long> ids);

    StoreDelivery findDelivery(Long id);

    StoreVO getStore(Long storeId);

    List<StoreVO> listOpenStores(BigDecimal longitude, BigDecimal latitude, Integer radiusKm);

    void updateBusinessStatus(Long storeId, Integer status, String reason, Long operatorEmpId);

    LicenseCheckVO checkLicenses(Long storeId, LocalDate bizDate);

}