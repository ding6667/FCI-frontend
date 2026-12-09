package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.WeighingQuery;
import com.fci.store.dto.WeighingSaveCmd;
import com.fci.store.dto.WeighingVO;
import com.fci.store.entity.Counter;
import com.fci.store.entity.Store;
import com.fci.store.entity.WeighingRecord;
import com.fci.store.repository.WeighingRecordRepository;
import com.fci.store.service.WeighingRecordService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class WeighingRecordServiceImpl implements WeighingRecordService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final WeighingRecordRepository weighingRecordRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${fci.store.weigh-diff-threshold:5.00}")
    private BigDecimal diffThreshold;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(WeighingSaveCmd cmd) {
        BigDecimal gross = nz(cmd.getGrossWeight());
        BigDecimal tare = nz(cmd.getTareWeight());
        if (tare.compareTo(gross) > 0) {
            throw new BizException("STR_002", "皮重大于毛重");
        }
        BigDecimal net = gross.subtract(tare);
        BigDecimal calcAmount = net.multiply(BigDecimal.valueOf(2))
                .multiply(nz(cmd.getUnitPrice()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal diff = nz(cmd.getDiffAmount());
        int diffFlag = diff.abs().compareTo(nz(diffThreshold)) > 0 ? 1 : 0;

        WeighingRecord record = new WeighingRecord();
        String weighNo = generateWeighNo();
        if (weighingRecordRepository.existsByWeighNo(weighNo)) {
            weighNo = generateWeighNo();
        }
        record.setWeighNo(weighNo);
        record.setStore(entityManager.getReference(Store.class, cmd.getStoreId()));
        if (cmd.getCounterId() != null) {
            record.setCounter(entityManager.getReference(Counter.class, cmd.getCounterId()));
        }
        record.setOrderId(cmd.getOrderId());
        record.setOrderItemId(cmd.getOrderItemId());
        record.setSkuId(cmd.getSkuId());
        record.setBatchId(cmd.getBatchId());
        record.setWeighSource(cmd.getWeighSource() == null ? 1 : cmd.getWeighSource());
        record.setGrossWeight(gross);
        record.setTareWeight(tare);
        record.setNetWeight(net);
        record.setUnitPrice(nz(cmd.getUnitPrice()));
        record.setCalcAmount(calcAmount);
        record.setDiffAmount(diff);
        record.setDiffFlag(diffFlag);
        record.setScaleNo(cmd.getScaleNo());
        record.setOperatorEmpId(cmd.getOperatorEmpId());
        record.setApprovalId(cmd.getApprovalId());

        try {
            return weighingRecordRepository.saveAndFlush(record).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BizException("COMMON_409", "称重流水号冲突");
        }
    }

    @Override
    public PageResult<WeighingVO> page(WeighingQuery query) {
        Page<WeighingRecord> page = weighingRecordRepository.search(
                query.getStoreId(), query.getSkuId(), query.getOrderId(), query.getWeighSource(),
                query.toPageable());
        List<WeighingVO> records = page.getContent().stream().map(WeighingRecordServiceImpl::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
    }

    private static String generateWeighNo() {
        return "W" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static WeighingVO toVO(WeighingRecord record) {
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
}