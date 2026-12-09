package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.store.dto.FoodSafetyLedgerQuery;
import com.fci.store.dto.FoodSafetyLedgerSaveCmd;
import com.fci.store.dto.FoodSafetyLedgerVO;
import com.fci.store.entity.FoodSafetyLedger;
import com.fci.store.repository.FoodSafetyLedgerRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.FoodSafetyLedgerService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FoodSafetyLedgerServiceImpl implements FoodSafetyLedgerService {

    private final FoodSafetyLedgerRepository foodSafetyLedgerRepository;
    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FoodSafetyLedgerSaveCmd cmd) {
        FoodSafetyLedger ledger = new FoodSafetyLedger();
        ledger.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        ledger.setLedgerType(cmd.getLedgerType());
        ledger.setBizDate(cmd.getBizDate());
        ledger.setSkuId(cmd.getSkuId());
        ledger.setBatchId(cmd.getBatchId());
        ledger.setRecordJson(cmd.getRecordJson());
        ledger.setOperatorEmpId(cmd.getOperatorEmpId());
        ledger.setCheckerEmpId(cmd.getCheckerEmpId());
        ledger.setCheckResult(cmd.getCheckResult());
        ledger.setAttachmentUrl(cmd.getAttachmentUrl());
        return foodSafetyLedgerRepository.save(ledger).getId();
    }

    @Override
    public PageResult<FoodSafetyLedgerVO> page(FoodSafetyLedgerQuery query) {
        Specification<FoodSafetyLedger> spec = (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (query.getStoreId() != null) {
                ps.add(cb.equal(root.get("store").get("id"), query.getStoreId()));
            }
            if (StringUtils.hasText(query.getLedgerType())) {
                ps.add(cb.equal(root.get("ledgerType"), query.getLedgerType()));
            }
            if (query.getBizDateFrom() != null) {
                ps.add(cb.greaterThanOrEqualTo(root.get("bizDate"), query.getBizDateFrom()));
            }
            if (query.getBizDateTo() != null) {
                ps.add(cb.lessThanOrEqualTo(root.get("bizDate"), query.getBizDateTo()));
            }
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        Page<FoodSafetyLedger> page = foodSafetyLedgerRepository.findAll(spec, query.toPageable());
        List<FoodSafetyLedgerVO> records = page.getContent().stream()
                .map(FoodSafetyLedgerServiceImpl::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), page.getNumber() + 1L, page.getSize());
    }

    private static FoodSafetyLedgerVO toVO(FoodSafetyLedger ledger) {
        FoodSafetyLedgerVO vo = new FoodSafetyLedgerVO();
        vo.setId(ledger.getId());
        vo.setStoreId(ledger.getStore() == null ? null : ledger.getStore().getId());
        vo.setLedgerType(ledger.getLedgerType());
        vo.setBizDate(ledger.getBizDate());
        vo.setSkuId(ledger.getSkuId());
        vo.setBatchId(ledger.getBatchId());
        vo.setRecordJson(ledger.getRecordJson());
        vo.setOperatorEmpId(ledger.getOperatorEmpId());
        vo.setCheckerEmpId(ledger.getCheckerEmpId());
        vo.setCheckResult(ledger.getCheckResult());
        vo.setAttachmentUrl(ledger.getAttachmentUrl());
        vo.setCreateTime(ledger.getCreateTime());
        return vo;
    }
}