package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.HandoverConfirmCmd;
import com.fci.store.dto.ShiftHandoverQuery;
import com.fci.store.dto.ShiftHandoverSaveCmd;
import com.fci.store.dto.ShiftHandoverVO;
import com.fci.store.entity.ShiftHandover;
import com.fci.store.repository.CounterRepository;
import com.fci.store.repository.ShiftHandoverRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.ShiftHandoverService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ShiftHandoverServiceImpl implements ShiftHandoverService {

    private final ShiftHandoverRepository shiftHandoverRepository;

    private final CounterRepository counterRepository;

    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ShiftHandoverSaveCmd cmd) {
        ShiftHandover handover = new ShiftHandover();
        handover.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        handover.setCounter(counterRepository.getReferenceById(cmd.getCounterId()));
        handover.setShiftDate(cmd.getShiftDate());
        handover.setShiftTime(cmd.getShiftTime());
        handover.setFromEmpId(cmd.getFromEmpId());
        handover.setToEmpId(cmd.getToEmpId());
        handover.setHandoverCash(cmd.getHandoverCash() == null ? BigDecimal.ZERO : cmd.getHandoverCash());
        handover.setSaleAmount(cmd.getSaleAmount() == null ? BigDecimal.ZERO : cmd.getSaleAmount());
        handover.setCashAmount(cmd.getCashAmount() == null ? BigDecimal.ZERO : cmd.getCashAmount());
        handover.setDiffAmount(cmd.getDiffAmount() == null ? BigDecimal.ZERO : cmd.getDiffAmount());
        handover.setTicketNoList(cmd.getTicketNoList());
        handover.setStatus(0);
        return shiftHandoverRepository.save(handover).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(HandoverConfirmCmd cmd) {
        ShiftHandover handover = shiftHandoverRepository.findById(cmd.getId())
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
        if (handover.getStatus() != null && handover.getStatus() != 0) {
            throw new BizException("STORE_009", "交接班状态不允许");
        }
        BigDecimal diff = cmd.getDiffAmount() == null ? BigDecimal.ZERO : cmd.getDiffAmount();
        handover.setToEmpId(cmd.getToEmpId());
        handover.setHandoverCash(cmd.getHandoverCash());
        handover.setSaleAmount(cmd.getSaleAmount());
        handover.setCashAmount(cmd.getCashAmount());
        handover.setDiffAmount(diff);
        handover.setTicketNoList(cmd.getTicketNoList());
        handover.setCheckerEmpId(cmd.getCheckerEmpId());
        handover.setSignTime(LocalDateTime.now());
        handover.setStatus(diff.compareTo(BigDecimal.ZERO) == 0 ? 1 : 2);
        shiftHandoverRepository.save(handover);
    }

    @Override
    public ShiftHandoverVO findById(Long id) {
        return shiftHandoverRepository.findById(id).map(ShiftHandoverServiceImpl::toVO).orElse(null);
    }

    @Override
    public PageResult<ShiftHandoverVO> page(ShiftHandoverQuery query) {
        Page<ShiftHandover> page = shiftHandoverRepository.findAll(query.toPageable());
        return PageResult.of(page.getContent().stream().map(ShiftHandoverServiceImpl::toVO).toList(),
                page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    private static ShiftHandoverVO toVO(ShiftHandover handover) {
        ShiftHandoverVO vo = new ShiftHandoverVO();
        vo.setId(handover.getId());
        vo.setStoreId(handover.getStore() == null ? null : handover.getStore().getId());
        vo.setCounterId(handover.getCounter() == null ? null : handover.getCounter().getId());
        vo.setShiftDate(handover.getShiftDate());
        vo.setShiftTime(handover.getShiftTime());
        vo.setFromEmpId(handover.getFromEmpId());
        vo.setToEmpId(handover.getToEmpId());
        vo.setHandoverCash(handover.getHandoverCash());
        vo.setSaleAmount(handover.getSaleAmount());
        vo.setCashAmount(handover.getCashAmount());
        vo.setDiffAmount(handover.getDiffAmount());
        vo.setTicketNoList(handover.getTicketNoList());
        vo.setCheckerEmpId(handover.getCheckerEmpId());
        vo.setSignTime(handover.getSignTime());
        vo.setStatus(handover.getStatus());
        return vo;
    }
}