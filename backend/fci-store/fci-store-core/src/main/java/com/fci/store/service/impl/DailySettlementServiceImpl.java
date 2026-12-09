package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.DailySettlementQuery;
import com.fci.store.dto.DailySettlementSaveCmd;
import com.fci.store.dto.DailySettlementVO;
import com.fci.store.dto.SettlementReviewCmd;
import com.fci.store.entity.DailySettlement;
import com.fci.store.entity.ShiftHandover;
import com.fci.store.entity.Store;
import com.fci.store.repository.DailySettlementRepository;
import com.fci.store.service.DailySettlementService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DailySettlementServiceImpl implements DailySettlementService {

    private static final BigDecimal LEVEL_ONE_LIMIT = new BigDecimal("0.50");
    private static final BigDecimal LEVEL_TWO_LIMIT = new BigDecimal("5.00");

    private final DailySettlementRepository dailySettlementRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submit(DailySettlementSaveCmd cmd) {
        Long counterId = cmd.getCounterId() == null ? 0L : cmd.getCounterId();

        List<ShiftHandover> handovers = entityManager.createQuery(
                        "select h from ShiftHandover h where h.store.id = :storeId and h.shiftDate = :bizDate",
                        ShiftHandover.class)
                .setParameter("storeId", cmd.getStoreId())
                .setParameter("bizDate", cmd.getBizDate())
                .getResultList();
        for (ShiftHandover handover : handovers) {
            if (!Integer.valueOf(1).equals(handover.getStatus())) {
                throw new BizException("STR_004", "存在未日结班次");
            }
        }

        BigDecimal receivable = nz(cmd.getReceivableAmount());
        BigDecimal received = nz(cmd.getReceivedAmount());
        BigDecimal diff = received.subtract(receivable);

        Optional<DailySettlement> existing = dailySettlementRepository
                .findByStore_IdAndCounterIdAndBizDateAndCashierEmpId(
                        cmd.getStoreId(), counterId, cmd.getBizDate(), cmd.getCashierEmpId());

        // 同 (门店, 收银台, 营业日期, 收银员) 幂等覆盖，不产生重复日结单
        DailySettlement settlement = existing.orElseGet(DailySettlement::new);
        settlement.setStore(entityManager.getReference(Store.class, cmd.getStoreId()));
        settlement.setCounterId(counterId);
        settlement.setBizDate(cmd.getBizDate());
        settlement.setOrderCount(cmd.getOrderCount() == null ? 0 : cmd.getOrderCount());
        settlement.setReceivableAmount(receivable);
        settlement.setReceivedAmount(received);
        settlement.setCashAmount(nz(cmd.getCashAmount()));
        settlement.setWechatAmount(nz(cmd.getWechatAmount()));
        settlement.setAlipayAmount(nz(cmd.getAlipayAmount()));
        settlement.setPlatformAmount(nz(cmd.getPlatformAmount()));
        settlement.setRefundAmount(nz(cmd.getRefundAmount()));
        settlement.setDiffAmount(diff);
        settlement.setDiffLevel(classifyDiff(diff));
        settlement.setDiffReason(cmd.getDiffReason());
        settlement.setCashierEmpId(cmd.getCashierEmpId());
        settlement.setSignUrl(cmd.getSignUrl());
        if (settlement.getStatus() == null) {
            settlement.setStatus(0);
        }
        return dailySettlementRepository.saveAndFlush(settlement).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, SettlementReviewCmd cmd) {
        DailySettlement settlement = dailySettlementRepository.findById(id)
                .orElseThrow(() -> new BizException("COMMON_400", "日结单不存在"));
        Integer status = settlement.getStatus();
        if (status == null || (status != 0 && status != 3)) {
            throw new BizException("COMMON_400", "日结状态不允许复核");
        }
        settlement.setStatus(2);
        settlement.setCheckerEmpId(cmd.getCheckerEmpId());
        if (cmd.getDiffReason() != null) {
            settlement.setDiffReason(cmd.getDiffReason());
        }
        if (cmd.getSignUrl() != null) {
            settlement.setSignUrl(cmd.getSignUrl());
        }
        if (cmd.getApprovalId() != null) {
            settlement.setApprovalId(cmd.getApprovalId());
        }
        dailySettlementRepository.save(settlement);
    }

    @Override
    public PageResult<DailySettlementVO> page(DailySettlementQuery query) {
        Page<DailySettlement> page = dailySettlementRepository.search(
                query.getStoreId(), query.getCounterId(), query.getBizDate(),
                query.getStatus(), query.getDiffLevel(), query.toPageable());
        List<DailySettlementVO> records = page.getContent().stream()
                .map(DailySettlementServiceImpl::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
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

    private static DailySettlementVO toVO(DailySettlement settlement) {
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