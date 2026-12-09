package com.fci.store.service.impl;

import com.fci.common.exception.BizException;
import com.fci.store.dto.LicenseExpiryVO;
import com.fci.store.dto.StoreLicenseSaveCmd;
import com.fci.store.dto.StoreLicenseVO;
import com.fci.store.entity.StoreLicense;
import com.fci.store.repository.StoreLicenseRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.StoreLicenseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreLicenseServiceImpl implements StoreLicenseService {

    private static final int DEFAULT_WARN_DAYS = 60;

    private final StoreLicenseRepository storeLicenseRepository;
    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(StoreLicenseSaveCmd cmd) {
        StoreLicense license = new StoreLicense();
        license.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        apply(license, cmd);
        return storeLicenseRepository.save(license).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StoreLicenseSaveCmd cmd) {
        StoreLicense license = storeLicenseRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
        license.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        apply(license, cmd);
        storeLicenseRepository.save(license);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (storeLicenseRepository.softDelete(id) == 0) {
            throw new BizException("STORE_011", "记录不存在");
        }
    }

    @Override
    public List<StoreLicenseVO> listByStore(Long storeId) {
        return storeLicenseRepository.findByStoreIdOrderByValidToAsc(storeId).stream()
                .map(StoreLicenseServiceImpl::toVO)
                .toList();
    }

    @Override
    public List<LicenseExpiryVO> expiryWarnings(Integer warnDays) {
        LocalDate today = LocalDate.now();
        return storeLicenseRepository.findAllByOrderByValidToAsc().stream()
                .filter(l -> l.getValidTo() != null)
                .map(l -> toExpiry(l, today, warnDays))
                .filter(e -> Boolean.TRUE.equals(e.getExpired()) || Boolean.TRUE.equals(e.getWarning()))
                .toList();
    }

    private static LicenseExpiryVO toExpiry(StoreLicense license, LocalDate today, Integer warnDays) {
        int days = warnDays != null ? warnDays
                : (license.getWarnDays() != null ? license.getWarnDays() : DEFAULT_WARN_DAYS);
        long daysToExpire = ChronoUnit.DAYS.between(today, license.getValidTo());
        boolean expired = license.getValidTo().isBefore(today);
        boolean warning = !license.getValidTo().isAfter(today.plusDays(days));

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

    private static StoreLicenseVO toVO(StoreLicense license) {
        LocalDate today = LocalDate.now();
        int days = license.getWarnDays() != null ? license.getWarnDays() : DEFAULT_WARN_DAYS;
        long daysToExpire = license.getValidTo() == null ? 0 : ChronoUnit.DAYS.between(today, license.getValidTo());
        boolean expired = license.getValidTo() != null && license.getValidTo().isBefore(today);
        boolean warning = license.getValidTo() != null && !license.getValidTo().isAfter(today.plusDays(days));

        StoreLicenseVO vo = new StoreLicenseVO();
        vo.setId(license.getId());
        vo.setStoreId(license.getStore() == null ? null : license.getStore().getId());
        vo.setLicenseType(license.getLicenseType());
        vo.setLicenseNo(license.getLicenseNo());
        vo.setIssueOrg(license.getIssueOrg());
        vo.setValidFrom(license.getValidFrom());
        vo.setValidTo(license.getValidTo());
        vo.setFileUrl(license.getFileUrl());
        vo.setVerifyStatus(expired ? 2 : license.getVerifyStatus());
        vo.setLastCheckDate(license.getLastCheckDate());
        vo.setRegulatorCheckDate(license.getRegulatorCheckDate());
        vo.setWarnDays(license.getWarnDays());
        vo.setDaysToExpire(daysToExpire);
        vo.setWarning(warning);
        return vo;
    }

    private static void apply(StoreLicense license, StoreLicenseSaveCmd cmd) {
        license.setLicenseType(cmd.getLicenseType());
        license.setLicenseNo(cmd.getLicenseNo());
        license.setIssueOrg(cmd.getIssueOrg());
        license.setValidFrom(cmd.getValidFrom());
        license.setValidTo(cmd.getValidTo());
        license.setFileUrl(cmd.getFileUrl());
        if (cmd.getVerifyStatus() != null) {
            license.setVerifyStatus(cmd.getVerifyStatus());
        }
        if (cmd.getLastCheckDate() != null) {
            license.setLastCheckDate(cmd.getLastCheckDate());
        }
        if (cmd.getRegulatorCheckDate() != null) {
            license.setRegulatorCheckDate(cmd.getRegulatorCheckDate());
        }
        if (cmd.getWarnDays() != null) {
            license.setWarnDays(cmd.getWarnDays());
        }
    }
}