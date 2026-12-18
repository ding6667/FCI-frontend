package com.fci.store.service.impl;

import com.fci.common.exception.BizException;
import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.WeighCmd;
import com.fci.store.dto.WeighingVO;
import com.fci.store.entity.Counter;
import com.fci.store.entity.DailySettlement;
import com.fci.store.entity.ShiftHandover;
import com.fci.store.entity.Store;
import com.fci.store.entity.WeighingRecord;
import com.fci.store.repository.DailySettlementRepository;
import com.fci.store.repository.WeighingRecordRepository;
import com.fci.store.service.SettlementService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class SettlementServiceImpl implements SettlementService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal LEVEL_ONE_LIMIT = new BigDecimal("0.50");
    private static final BigDecimal LEVEL_TWO_LIMIT = new BigDecimal("5.00");

    private final WeighingRecordRepository weighingRecordRepository;
    private final DailySettlementRepository dailySettlementRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${fci.store.weigh-diff-threshold:5.00}")
    private BigDecimal diffThreshold;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WeighingVO recordWeighing(WeighCmd cmd) {
        BigDecimal gross = nz(cmd.getGrossWeight());
        BigDecimal tare = nz(cmd.getTareWeight());
        if (tare.compareTo(gross) > 0) {
            throw new BizException("STR_002", "皮重大于毛重");
        }
        BigDecimal net = gross.subtract(tare);
        BigDecimal calcAmount = net.multiply(TWO).multiply(nz(cmd.getUnitPrice()))
                .setScale(2, RoundingMode.HALF_UP);

        WeighingRecord record = new WeighingRecord();
        record.setWeighNo(nextWeighNo());
        record.setStore(entityManager.getReference(Store.class, cmd.getStoreId()));
        if (cmd.getCounterId() != null) {
            record.setCounter(entityManager.getReference(Counter.class, cmd.getCounterId()));
        }
        record.setOrderId(cmd.getOrderId());
        record.setSkuId(cmd.getSkuId());
        record.setBatchId(cmd.getBatchId());
        record.setWeighSource(1);
        record.setGrossWeight(gross);
        record.setTareWeight(tare);
        record.setNetWeight(net);
        record.setUnitPrice(nz(cmd.getUnitPrice()));
        record.setCalcAmount(calcAmount);
        record.setDiffAmount(BigDecimal.ZERO);
        record.setDiffFlag(0);
        record.setScaleNo(cmd.getScaleNo());
        record.setOperatorEmpId(cmd.getOperatorEmpId());
        // TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)（单价有效性校验降级跳过）
        saveAppend(record);
        return toWeighingVO(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal manualReweigh(Long weighId, BigDecimal netWeight, Long approvalId) {
        if (approvalId == null) {
            throw new BizException("STR_003", "手工改重未审批");
        }
        WeighingRecord origin = weighingRecordRepository.findById(weighId)
                .orElseThrow(() -> new BizException("COMMON_400", "原称重记录不存在"));
        BigDecimal newNet = nz(netWeight);
        BigDecimal newAmount = newNet.multiply(TWO).multiply(nz(origin.getUnitPrice()))
                .setScale(2, RoundingMode.HALF_UP);

        // 只追加一行 weigh_source=4，原记录永不 UPDATE
        WeighingRecord row = new WeighingRecord();
        row.setWeighNo(nextWeighNo());
        row.setStore(origin.getStore());
        row.setCounter(origin.getCounter());
        row.setOrderId(origin.getOrderId());
        row.setOrderItemId(origin.getOrderItemId());
        row.setSkuId(origin.getSkuId());
        row.setBatchId(origin.getBatchId());
        row.setWeighSource(4);
        row.setGrossWeight(origin.getGrossWeight());
        row.setTareWeight(origin.getTareWeight());
        row.setNetWeight(newNet);
        row.setUnitPrice(origin.getUnitPrice());
        row.setCalcAmount(newAmount);
        BigDecimal diff = nz(origin.getCalcAmount()).subtract(newAmount);
        row.setDiffAmount(diff);
        row.setDiffFlag(diff.abs().compareTo(nz(diffThreshold)) > 0 ? 1 : 0);
        row.setScaleNo(origin.getScaleNo());
        row.setOperatorEmpId(origin.getOperatorEmpId());
        row.setApprovalId(approvalId);
        saveAppend(row);
        return diff;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DailySettlementVO dailySettle(Long storeId, LocalDate bizDate) {
        List<ShiftHandover> handovers = entityManager.createQuery(
                        "select h from ShiftHandover h where h.store.id = :storeId and h.shiftDate = :bizDate",
                        ShiftHandover.class)
                .setParameter("storeId", storeId)
                .setParameter("bizDate", bizDate)
                .getResultList();
        for (ShiftHandover handover : handovers) {
            if (!Integer.valueOf(1).equals(handover.getStatus())) {
                throw new BizException("STR_004", "存在未日结班次");
            }
        }

        // TODO 跨模块 OMS/PAY：订单与支付流水聚合待接入，当前以当日交接班汇总近似
        BigDecimal receivable = BigDecimal.ZERO;
        BigDecimal received = BigDecimal.ZERO;
        for (ShiftHandover handover : handovers) {
            receivable = receivable.add(nz(handover.getSaleAmount()));
            received = received.add(nz(handover.getHandoverCash()));
        }
        BigDecimal diff = received.subtract(receivable);
        int diffLevel = classifyDiff(diff);

        Long counterId = 0L;
        Long cashierEmpId = 0L;
        DailySettlement settlement = dailySettlementRepository
                .findByStore_IdAndCounterIdAndBizDateAndCashierEmpId(storeId, counterId, bizDate, cashierEmpId)
                .orElseGet(DailySettlement::new);
        settlement.setStore(entityManager.getReference(Store.class, storeId));
        settlement.setCounterId(counterId);
        settlement.setBizDate(bizDate);
        settlement.setOrderCount(0);
        settlement.setReceivableAmount(receivable);
        settlement.setReceivedAmount(received);
        settlement.setCashAmount(received);
        settlement.setWechatAmount(BigDecimal.ZERO);
        settlement.setAlipayAmount(BigDecimal.ZERO);
        settlement.setPlatformAmount(BigDecimal.ZERO);
        settlement.setRefundAmount(BigDecimal.ZERO);
        settlement.setDiffAmount(diff);
        settlement.setDiffLevel(diffLevel);
        settlement.setCashierEmpId(cashierEmpId);
        settlement.setStatus(diffLevel == 1 ? 1 : 0);
        DailySettlement saved = dailySettlementRepository.saveAndFlush(settlement);
        return toSettlementVO(saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleDiff(Long settlementId, String reason, Long approverEmpId) {
        if (reason == null || reason.isBlank()) {
            throw new BizException("STR_005", "差异原因必填");
        }
        DailySettlement settlement = dailySettlementRepository.findById(settlementId)
                .orElseThrow(() -> new BizException("COMMON_400", "日结单不存在"));
        settlement.setDiffReason(reason);
        settlement.setCheckerEmpId(approverEmpId);
        Integer diffLevel = settlement.getDiffLevel();
        if (diffLevel != null && diffLevel == 3) {
            settlement.setStatus(3);
        } else {
            settlement.setStatus(2);
        }
        dailySettlementRepository.save(settlement);
    }

    @Override
    public boolean offlineSettleAllowed(Long storeId) {
        // TODO 跨模块 PAY：离线时长≤2h 与本地券/价格有效期校验待接入
        Store store = entityManager.find(Store.class, storeId);
        return store != null && Integer.valueOf(1).equals(store.getStatus());
    }

    private void saveAppend(WeighingRecord record) {
        try {
            weighingRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            record.setWeighNo(nextWeighNo());
            try {
                weighingRecordRepository.saveAndFlush(record);
            } catch (DataIntegrityViolationException ex) {
                throw new BizException("COMMON_409", "称重流水号冲突");
            }
        }
    }

    private String nextWeighNo() {
        return "W" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private static int classifyDiff(BigDecimal diff) {
        BigDecimal abs = diff.abs();
        if (abs.compareTo(LEVEL_ONE_LIMIT) <= 0) {
            return 1;
        }
        if (abs.compareTo(LEVEL_TWO_LIMIT) <= 0) {
            return 2;
        }
        return 3;
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static WeighingVO toWeighingVO(WeighingRecord record) {
        WeighingVO vo = new WeighingVO();
        vo.setId(record.getId());
        vo.setWeighNo(record.getWeighNo());
        vo.setStoreId(record.getStore() == null ? null : record.getStore().getId());
        vo.setCounterId(record.getCounter() == null ? null : record.getCounter().getId());
        vo.setOrderId(record.getOrderId());
        vo.setOrderItemId(record.getOrderItemId());
        vo.setSkuId(record.getSkuId());
        vo.setBatchId(record.getBatchId());
        vo.setWeighSource(record.getWeighSource());
        vo.setGrossWeight(record.getGrossWeight());
        vo.setTareWeight(record.getTareWeight());
        vo.setNetWeight(record.getNetWeight());
        vo.setUnitPrice(record.getUnitPrice());
        vo.setCalcAmount(record.getCalcAmount());
        vo.setDiffAmount(record.getDiffAmount());
        vo.setDiffFlag(record.getDiffFlag());
        vo.setScaleNo(record.getScaleNo());
        vo.setOperatorEmpId(record.getOperatorEmpId());
        vo.setApprovalId(record.getApprovalId());
        vo.setCreateTime(record.getCreateTime());
        return vo;
    }

    private static DailySettlementVO toSettlementVO(DailySettlement settlement) {
        DailySettlementVO vo = new DailySettlementVO();
        vo.setId(settlement.getId());
        vo.setStoreId(settlement.getStore() == null ? null : settlement.getStore().getId());
        vo.setCounterId(settlement.getCounterId());
        vo.setBizDate(settlement.getBizDate());
        vo.setOrderCount(settlement.getOrderCount());
        vo.setReceivableAmount(settlement.getReceivableAmount());
        vo.setReceivedAmount(settlement.getReceivedAmount());
        vo.setCashAmount(settlement.getCashAmount());
        vo.setWechatAmount(settlement.getWechatAmount());
        vo.setAlipayAmount(settlement.getAlipayAmount());
        vo.setPlatformAmount(settlement.getPlatformAmount());
        vo.setRefundAmount(settlement.getRefundAmount());
        vo.setDiffAmount(settlement.getDiffAmount());
        vo.setDiffLevel(settlement.getDiffLevel());
        vo.setDiffReason(settlement.getDiffReason());
        vo.setCashierEmpId(settlement.getCashierEmpId());
        vo.setCheckerEmpId(settlement.getCheckerEmpId());
        vo.setApprovalId(settlement.getApprovalId());
        vo.setSignUrl(settlement.getSignUrl());
        vo.setStatus(settlement.getStatus());
        vo.setCreateTime(settlement.getCreateTime());
        vo.setUpdateTime(settlement.getUpdateTime());
        return vo;
    }
}