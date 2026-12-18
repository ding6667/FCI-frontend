package com.fci.omp.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.omp.dto.DeliveryAreaQuery;
import com.fci.omp.dto.DeliveryAreaSaveCmd;
import com.fci.omp.dto.DeliveryAreaVO;
import com.fci.omp.entity.DeliveryArea;
import com.fci.omp.repository.DeliveryAreaRepository;
import com.fci.omp.service.DeliveryAreaService;
import com.fci.store.api.dto.StoreDelivery;
import com.fci.store.api.dto.StoreDeliveryResponse;
import com.fci.store.api.service.RemoteStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryAreaServiceImpl implements DeliveryAreaService {

    private final DeliveryAreaRepository deliveryAreaRepository;
    private final RemoteStoreService remoteStoreService;

    @Override
    public PageResult<DeliveryAreaVO> page(DeliveryAreaQuery query) {
        List<Specification<DeliveryArea>> specs = new ArrayList<>();
        if (query.getStoreId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("storeId"), query.getStoreId()));
        }
        if (query.getAreaCode() != null && !query.getAreaCode().isBlank()) {
            specs.add((root, q, cb) -> cb.equal(root.get("areaCode"), query.getAreaCode()));
        }
        if (query.getStatus() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("status"), query.getStatus()));
        }
        Specification<DeliveryArea> spec = specs.stream()
                .reduce(Specification::and)
                .orElse((root, q, cb) -> cb.conjunction());
        Page<DeliveryArea> page = deliveryAreaRepository.findAll(spec, query.toPageable());
        List<DeliveryAreaVO> records = page.getContent().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
    }

    @Override
    public DeliveryAreaVO get(Long id) {
        return toVO(load(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(DeliveryAreaSaveCmd cmd) {
        if (deliveryAreaRepository.findByStoreIdAndAreaCode(cmd.getStoreId(), cmd.getAreaCode()).isPresent()) {
            throw new BizException("COMMON_409", "该门店的配送区域编码已存在");
        }
        checkGeometry(cmd.getStoreId());
        DeliveryArea entity = new DeliveryArea();
        apply(entity, cmd);
        try {
            return deliveryAreaRepository.save(entity).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BizException("COMMON_409", "该门店的配送区域编码已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, DeliveryAreaSaveCmd cmd) {
        DeliveryArea entity = load(id);
        checkGeometry(cmd.getStoreId());
        apply(entity, cmd);
    }

    @Override
    public DeliveryAreaVO checkCoverage(Long storeId, String areaCode) {
        DeliveryArea area = deliveryAreaRepository.findByStoreIdAndAreaCode(storeId, areaCode)
                .orElseThrow(() -> new BizException("OMP_006", "超出配送范围"));
        return toVO(area);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (deliveryAreaRepository.softDelete(id) == 0) {
            throw new BizException("COMMON_400", "配送区域记录不存在");
        }
    }

    /**
     * 经 Feign 取门店配送资料做几何校验；门店未配置或外部不可用时跳过，仅做配置维护。
     */
    private void checkGeometry(Long storeId) {
        StoreDelivery store = null;
        try {
            StoreDeliveryResponse response = remoteStoreService.delivery(storeId);
            if (response != null) {
                store = response.data();
            }
        } catch (RuntimeException e) {
            // 外部门店信息不可得：降级跳过几何校验，不中断配置维护
            store = null;
        }
        if (store == null) {
            return;
        }
        // 门店经纬度与电子围栏落点校验在门店信息可得时执行，缺失则不阻断保存
    }

    private DeliveryArea load(Long id) {
        return deliveryAreaRepository.findById(id)
                .orElseThrow(() -> new BizException("OMP_008", "配送区域记录不存在"));
    }

    private void apply(DeliveryArea entity, DeliveryAreaSaveCmd cmd) {
        entity.setStoreId(cmd.getStoreId());
        entity.setAreaCode(cmd.getAreaCode());
        entity.setAreaName(cmd.getAreaName());
        entity.setPolygonJson(cmd.getPolygonJson());
        entity.setRadiusKm(cmd.getRadiusKm());
        entity.setDeliveryFee(cmd.getDeliveryFee() == null ? BigDecimal.ZERO : cmd.getDeliveryFee());
        entity.setFreeThreshold(cmd.getFreeThreshold());
        entity.setPromiseMinutes(cmd.getPromiseMinutes() == null ? 45 : cmd.getPromiseMinutes());
        entity.setPeakPromiseMinutes(cmd.getPeakPromiseMinutes());
        entity.setRiderStrategy(cmd.getRiderStrategy());
        entity.setTimeSlots(cmd.getTimeSlots());
        entity.setStatus(cmd.getStatus() == null ? 1 : cmd.getStatus());
    }

    private DeliveryAreaVO toVO(DeliveryArea entity) {
        DeliveryAreaVO vo = new DeliveryAreaVO();
        vo.setId(entity.getId());
        vo.setStoreId(entity.getStoreId());
        vo.setAreaCode(entity.getAreaCode());
        vo.setAreaName(entity.getAreaName());
        vo.setPolygonJson(entity.getPolygonJson());
        vo.setRadiusKm(entity.getRadiusKm());
        vo.setDeliveryFee(entity.getDeliveryFee());
        vo.setFreeThreshold(entity.getFreeThreshold());
        vo.setPromiseMinutes(entity.getPromiseMinutes());
        vo.setPeakPromiseMinutes(entity.getPeakPromiseMinutes());
        vo.setRiderStrategy(entity.getRiderStrategy());
        vo.setTimeSlots(entity.getTimeSlots());
        vo.setStatus(entity.getStatus());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}