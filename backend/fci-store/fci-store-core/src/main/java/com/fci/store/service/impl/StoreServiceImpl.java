package com.fci.store.service.impl;

import com.fci.common.exception.BizException;
import com.fci.store.api.dto.StoreBrief;
import com.fci.store.api.dto.StoreDelivery;
import com.fci.store.dto.LicenseCheckVO;
import com.fci.store.dto.LicenseExpiryVO;
import com.fci.store.dto.StoreVO;
import com.fci.store.entity.Store;
import com.fci.store.entity.StoreLicense;
import com.fci.store.repository.StoreLicenseRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.StoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StoreServiceImpl implements StoreService {

    private static final int DEFAULT_WARN_DAYS = 60;

    private final StoreRepository storeRepository;
    private final StoreLicenseRepository storeLicenseRepository;

    @Override
    public StoreBrief findBrief(Long id) {
        if (id == null) {
            return null;
        }
        return storeRepository.findById(id).map(StoreServiceImpl::toBrief).orElse(null);
    }

    @Override
    public List<StoreBrief> findBriefs(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Long> idList = ids.stream().filter(Objects::nonNull).toList();
        if (idList.isEmpty()) {
            return List.of();
        }
        return storeRepository.findAllById(idList).stream().map(StoreServiceImpl::toBrief).toList();
    }

    @Override
    public StoreDelivery findDelivery(Long id) {
        if (id == null) {
            return null;
        }
        return storeRepository.findById(id).map(StoreServiceImpl::toDelivery).orElse(null);
    }

    @Override
    public StoreVO getStore(Long storeId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new BizException("STR_001", "门店不存在或已停业"));
        if (!Integer.valueOf(1).equals(store.getStatus())) {
            throw new BizException("STR_001", "门店不存在或已停业");
        }
        return toStoreVO(store);
    }

    @Override
    public List<StoreVO> listOpenStores(BigDecimal longitude, BigDecimal latitude, Integer radiusKm) {
        return storeRepository.findAll().stream()
                .filter(store -> Integer.valueOf(1).equals(store.getStatus()))
                .filter(store -> withinRadius(store, longitude, latitude, radiusKm))
                .map(StoreServiceImpl::toStoreVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBusinessStatus(Long storeId, Integer status, String reason, Long operatorEmpId) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new BizException("STR_001", "门店不存在或已停业"));
        store.setStatus(status);
        storeRepository.save(store);
    }

    @Override
    public LicenseCheckVO checkLicenses(Long storeId, LocalDate bizDate) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new BizException("STR_001", "门店不存在或已停业"));
        if (!Integer.valueOf(1).equals(store.getStatus())) {
            throw new BizException("STR_001", "门店不存在或已停业");
        }

        LocalDate today = bizDate != null ? bizDate : LocalDate.now();
        List<LicenseExpiryVO> items = storeLicenseRepository.findByStoreIdOrderByValidToAsc(storeId).stream()
                .map(license -> toExpiry(license, today))
                .toList();

        LicenseCheckVO result = new LicenseCheckVO();
        result.setStoreId(storeId);
        result.setBizDate(today);
        result.setTotalCount((long) items.size());
        result.setExpiredCount(items.stream().filter(item -> Boolean.TRUE.equals(item.getExpired())).count());
        result.setWarningCount(items.stream().filter(item -> Boolean.TRUE.equals(item.getWarning())).count());
        result.setLicenses(items);
        return result;
    }

    private static StoreBrief toBrief(Store store) {
        return new StoreBrief(store.getId(), store.getStoreCode(), store.getStoreName());
    }

    private static StoreDelivery toDelivery(Store store) {
        return new StoreDelivery(store.getId(), store.getStoreCode(), store.getStoreName(),
                store.getLongitude(), store.getLatitude(), store.getSupportsDelivery(), store.getBusinessHours());
    }

    private static StoreVO toStoreVO(Store store) {
        StoreVO vo = new StoreVO();
        vo.setId(store.getId());
        vo.setStoreCode(store.getStoreCode());
        vo.setStoreName(store.getStoreName());
        vo.setRegion(store.getRegion());
        vo.setAddress(store.getAddress());
        vo.setLongitude(store.getLongitude());
        vo.setLatitude(store.getLatitude());
        vo.setContactPhone(store.getContactPhone());
        vo.setStoreType(store.getStoreType());
        vo.setAreaM2(store.getAreaM2());
        vo.setBusinessHours(store.getBusinessHours());
        vo.setOpenDate(store.getOpenDate());
        vo.setManagerEmpId(store.getManagerEmpId());
        vo.setSupportsDelivery(store.getSupportsDelivery());
        vo.setSupportsPickup(store.getSupportsPickup());
        vo.setStatus(store.getStatus());
        return vo;
    }

    private static LicenseExpiryVO toExpiry(StoreLicense license, LocalDate today) {
        int days = license.getWarnDays() != null ? license.getWarnDays() : DEFAULT_WARN_DAYS;
        long daysToExpire = license.getValidTo() == null ? 0
                : ChronoUnit.DAYS.between(today, license.getValidTo());
        boolean expired = license.getValidTo() != null && license.getValidTo().isBefore(today);
        boolean warning = !expired
                && license.getValidTo() != null
                && !license.getValidTo().isAfter(today.plusDays(days));

        LicenseExpiryVO vo = new LicenseExpiryVO();
        vo.setId(license.getId());
        vo.setStoreId(license.getStore() == null ? null : license.getStore().getId());
        vo.setLicenseType(license.getLicenseType());
        vo.setLicenseNo(license.getLicenseNo());
        vo.setValidTo(license.getValidTo());
        vo.setDaysToExpire(daysToExpire);
        vo.setWarnDays(days);
        vo.setExpired(expired);
        vo.setWarning(warning);
        return vo;
    }

    private static boolean withinRadius(Store store, BigDecimal longitude, BigDecimal latitude, Integer radiusKm) {
        if (longitude == null || latitude == null || radiusKm == null) {
            return true;
        }
        if (store.getLongitude() == null || store.getLatitude() == null) {
            return false;
        }
        double distanceKm = haversine(
                longitude.doubleValue(), latitude.doubleValue(),
                store.getLongitude().doubleValue(), store.getLatitude().doubleValue());
        return distanceKm <= radiusKm;
    }

    private static double haversine(double lon1, double lat1, double lon2, double lat2) {
        double earthRadiusKm = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earthRadiusKm * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}