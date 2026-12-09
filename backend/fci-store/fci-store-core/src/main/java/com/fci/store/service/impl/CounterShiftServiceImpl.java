package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.CashierShiftSaveCmd;
import com.fci.store.dto.CashierShiftVO;
import com.fci.store.dto.CounterShiftQuery;
import com.fci.store.dto.CounterShiftSaveCmd;
import com.fci.store.dto.CounterShiftVO;
import com.fci.store.entity.CashierShiftDetail;
import com.fci.store.entity.CounterShift;
import com.fci.store.repository.CashierShiftDetailRepository;
import com.fci.store.repository.CounterRepository;
import com.fci.store.repository.CounterShiftRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.CounterShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CounterShiftServiceImpl implements CounterShiftService {

    private final CounterShiftRepository counterShiftRepository;

    private final CashierShiftDetailRepository cashierShiftDetailRepository;

    private final CounterRepository counterRepository;

    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createShift(CounterShiftSaveCmd cmd) {
        if (counterShiftRepository
                .findByCounterIdAndShiftDateAndShiftTime(cmd.getCounterId(), cmd.getShiftDate(), cmd.getShiftTime())
                .isPresent()) {
            throw new BizException("STORE_002", "收银台班次已存在");
        }
        CounterShift shift = new CounterShift();
        shift.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        shift.setCounter(counterRepository.getReferenceById(cmd.getCounterId()));
        shift.setShiftDate(cmd.getShiftDate());
        shift.setShiftTime(cmd.getShiftTime());
        shift.setCashierEmpId(cmd.getCashierEmpId());
        shift.setScheduledBy(cmd.getScheduledBy());
        shift.setStatus(0);
        return counterShiftRepository.save(shift).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeShift(Long id, CounterShiftSaveCmd cmd) {
        CounterShift shift = counterShiftRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
        shift.setCashierEmpId(cmd.getCashierEmpId());
        shift.setStatus(2);
        counterShiftRepository.save(shift);
    }

    @Override
    public PageResult<CounterShiftVO> page(CounterShiftQuery query) {
        Page<CounterShift> page = counterShiftRepository.findAll(query.toPageable());
        return PageResult.of(page.getContent().stream().map(CounterShiftServiceImpl::toVO).toList(),
                page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long openCashierShift(CashierShiftSaveCmd cmd) {
        if (cashierShiftDetailRepository
                .findByCashierEmpIdAndCounterIdAndShiftDateAndShiftTime(
                        cmd.getCashierEmpId(), cmd.getCounterId(), cmd.getShiftDate(), cmd.getShiftTime())
                .isPresent()) {
            throw new BizException("STORE_003", "收银员排班明细已存在");
        }
        CashierShiftDetail detail = new CashierShiftDetail();
        detail.setCashierEmpId(cmd.getCashierEmpId());
        detail.setCounter(counterRepository.getReferenceById(cmd.getCounterId()));
        detail.setShiftDate(cmd.getShiftDate());
        detail.setShiftTime(cmd.getShiftTime());
        detail.setShiftStart(cmd.getShiftStart() == null ? LocalDateTime.now() : cmd.getShiftStart());
        detail.setStartCash(cmd.getStartCash() == null ? BigDecimal.ZERO : cmd.getStartCash());
        detail.setRemark(cmd.getRemark());
        return cashierShiftDetailRepository.save(detail).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeCashierShift(Long id, CashierShiftSaveCmd cmd) {
        CashierShiftDetail detail = cashierShiftDetailRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
        detail.setShiftEnd(cmd != null && cmd.getShiftEnd() != null ? cmd.getShiftEnd() : LocalDateTime.now());
        if (cmd != null && cmd.getRemark() != null) {
            detail.setRemark(cmd.getRemark());
        }
        cashierShiftDetailRepository.save(detail);
    }

    @Override
    public PageResult<CashierShiftVO> cashierPage(CounterShiftQuery query) {
        Page<CashierShiftDetail> page = cashierShiftDetailRepository.findAll(query.toPageable());
        return PageResult.of(page.getContent().stream().map(CounterShiftServiceImpl::toVO).toList(),
                page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    private static CounterShiftVO toVO(CounterShift shift) {
        CounterShiftVO vo = new CounterShiftVO();
        vo.setId(shift.getId());
        vo.setCounterId(shift.getCounter() == null ? null : shift.getCounter().getId());
        vo.setStoreId(shift.getStore() == null ? null : shift.getStore().getId());
        vo.setShiftDate(shift.getShiftDate());
        vo.setShiftTime(shift.getShiftTime());
        vo.setCashierEmpId(shift.getCashierEmpId());
        vo.setScheduledBy(shift.getScheduledBy());
        vo.setStatus(shift.getStatus());
        return vo;
    }

    private static CashierShiftVO toVO(CashierShiftDetail detail) {
        CashierShiftVO vo = new CashierShiftVO();
        vo.setId(detail.getId());
        vo.setCashierEmpId(detail.getCashierEmpId());
        vo.setCounterId(detail.getCounter() == null ? null : detail.getCounter().getId());
        vo.setShiftDate(detail.getShiftDate());
        vo.setShiftTime(detail.getShiftTime());
        vo.setShiftStart(detail.getShiftStart());
        vo.setShiftEnd(detail.getShiftEnd());
        vo.setStartCash(detail.getStartCash());
        vo.setRemark(detail.getRemark());
        return vo;
    }
}