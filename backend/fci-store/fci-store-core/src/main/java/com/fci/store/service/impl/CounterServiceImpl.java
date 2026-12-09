package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.CounterQuery;
import com.fci.store.dto.CounterSaveCmd;
import com.fci.store.dto.CounterVO;
import com.fci.store.entity.Counter;
import com.fci.store.repository.CounterRepository;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.CounterService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CounterServiceImpl implements CounterService {

    private final CounterRepository counterRepository;

    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CounterSaveCmd cmd) {
        Counter counter = new Counter();
        apply(counter, cmd);
        counter.setCounterType(Objects.requireNonNullElse(cmd.getCounterType(), 1));
        counter.setOfflineCapable(Objects.requireNonNullElse(cmd.getOfflineCapable(), 0));
        counter.setStatus(Objects.requireNonNullElse(cmd.getStatus(), 1));
        return counterRepository.save(counter).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CounterSaveCmd cmd) {
        Counter counter = requireCounter(id);
        apply(counter, cmd);
        if (cmd.getCounterType() != null) {
            counter.setCounterType(cmd.getCounterType());
        }
        if (cmd.getOfflineCapable() != null) {
            counter.setOfflineCapable(cmd.getOfflineCapable());
        }
        if (cmd.getStatus() != null) {
            counter.setStatus(cmd.getStatus());
        }
        counterRepository.save(counter);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (counterRepository.softDelete(id) == 0) {
            throw new BizException("STORE_011", "记录不存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long id, Integer status) {
        if (status == null) {
            throw new BizException("STORE_011", "记录不存在");
        }
        Counter counter = requireCounter(id);
        counter.setStatus(status);
        counterRepository.save(counter);
    }

    @Override
    public CounterVO findById(Long id) {
        return counterRepository.findById(id).map(CounterServiceImpl::toVO).orElse(null);
    }

    @Override
    public PageResult<CounterVO> page(CounterQuery query) {
        Page<Counter> page = counterRepository.findAll(query.toPageable());
        return PageResult.of(page.getContent().stream().map(CounterServiceImpl::toVO).toList(),
                page.getTotalElements(), page.getNumber() + 1, page.getSize());
    }

    private Counter requireCounter(Long id) {
        return counterRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
    }

    private void apply(Counter counter, CounterSaveCmd cmd) {
        counter.setStore(storeRepository.getReferenceById(cmd.getStoreId()));
        counter.setCounterCode(cmd.getCounterCode());
        counter.setCounterName(cmd.getCounterName());
        counter.setDeviceNo(cmd.getDeviceNo());
        counter.setScaleNo(cmd.getScaleNo());
        counter.setPrinterNo(cmd.getPrinterNo());
    }

    private static CounterVO toVO(Counter counter) {
        CounterVO vo = new CounterVO();
        vo.setId(counter.getId());
        vo.setStoreId(counter.getStore() == null ? null : counter.getStore().getId());
        vo.setCounterCode(counter.getCounterCode());
        vo.setCounterName(counter.getCounterName());
        vo.setCounterType(counter.getCounterType());
        vo.setDeviceNo(counter.getDeviceNo());
        vo.setScaleNo(counter.getScaleNo());
        vo.setPrinterNo(counter.getPrinterNo());
        vo.setOfflineCapable(counter.getOfflineCapable());
        vo.setStatus(counter.getStatus());
        return vo;
    }
}