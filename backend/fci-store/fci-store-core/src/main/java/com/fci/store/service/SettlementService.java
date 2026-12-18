package com.fci.store.service;

import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.WeighCmd;
import com.fci.store.dto.WeighingVO;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * STORE 称重计价、手工改重、日结核对与离线收银准入（C-AUTH-DESIGN@1 权威契约）。
 */
public interface SettlementService {

    WeighingVO recordWeighing(WeighCmd cmd);

    BigDecimal manualReweigh(Long weighId, BigDecimal netWeight, Long approvalId);

    DailySettlementVO dailySettle(Long storeId, LocalDate bizDate);

    void handleDiff(Long settlementId, String reason, Long approverEmpId);

    boolean offlineSettleAllowed(Long storeId);
}