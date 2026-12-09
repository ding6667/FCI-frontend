package com.fci.store.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.store.dto.StoreQuery;
import com.fci.store.dto.StoreSaveCmd;
import com.fci.store.dto.StoreVO;
import com.fci.store.entity.Store;
import com.fci.store.repository.StoreRepository;
import com.fci.store.service.StoreAdminService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreAdminServiceImpl implements StoreAdminService {

    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(StoreSaveCmd cmd) {
        if (storeRepository.existsByStoreCode(cmd.getStoreCode())) {
            throw new BizException("STORE_001", "门店编码已存在");
        }
        Store store = new Store();
        apply(store, cmd);
        try {
            return storeRepository.save(store).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BizException("STORE_001", "门店编码已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, StoreSaveCmd cmd) {
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
        if (cmd.getStoreCode() != null && !cmd.getStoreCode().equals(store.getStoreCode())
                && storeRepository.existsByStoreCodeAndIdNot(cmd.getStoreCode(), id)) {
            throw new BizException("STORE_001", "门店编码已存在");
        }
        apply(store, cmd);
        try {
            storeRepository.save(store);
        } catch (DataIntegrityViolationException e) {
            throw new BizException("STORE_001", "门店编码已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (storeRepository.softDelete(id) == 0) {
            throw new BizException("STORE_011", "记录不存在");
        }
    }

    @Override
    public StoreVO detail(Long id) {
        return storeRepository.findById(id).map(StoreAdminServiceImpl::toVO)
                .orElseThrow(() -> new BizException("STORE_011", "记录不存在"));
    }

    @Override
    public PageResult<StoreVO> page(StoreQuery query) {
        Specification<Store> spec = (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(query.getKeyword())) {
                String like = "%" + query.getKeyword().trim() + "%";
                ps.add(cb.or(cb.like(root.get("storeCode"), like), cb.like(root.get("storeName"), like)));
            }
            if (StringUtils.hasText(query.getRegion())) {
                ps.add(cb.equal(root.get("region"), query.getRegion()));
            }
            if (query.getStatus() != null) {
                ps.add(cb.equal(root.get("status"), query.getStatus()));
            }
            return ps.isEmpty() ? cb.conjunction() : cb.and(ps.toArray(new Predicate[0]));
        };
        Page<Store> page = storeRepository.findAll(spec, query.toPageable());
        List<StoreVO> records = page.getContent().stream().map(StoreAdminServiceImpl::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), page.getNumber() + 1L, page.getSize());
    }

    private static void apply(Store store, StoreSaveCmd cmd) {
        store.setStoreCode(cmd.getStoreCode());
        store.setStoreName(cmd.getStoreName());
        store.setRegion(cmd.getRegion());
        store.setAddress(cmd.getAddress());
        if (cmd.getLongitude() != null) {
            store.setLongitude(cmd.getLongitude());
        }
        if (cmd.getLatitude() != null) {
            store.setLatitude(cmd.getLatitude());
        }
        if (cmd.getContactPhone() != null) {
            store.setContactPhone(cmd.getContactPhone());
        }
        if (cmd.getStoreType() != null) {
            store.setStoreType(cmd.getStoreType());
        }
        if (cmd.getAreaM2() != null) {
            store.setAreaM2(cmd.getAreaM2());
        }
        if (cmd.getBusinessHours() != null) {
            store.setBusinessHours(cmd.getBusinessHours());
        }
        if (cmd.getOpenDate() != null) {
            store.setOpenDate(cmd.getOpenDate());
        }
        if (cmd.getManagerEmpId() != null) {
            store.setManagerEmpId(cmd.getManagerEmpId());
        }
        if (cmd.getSupportsDelivery() != null) {
            store.setSupportsDelivery(cmd.getSupportsDelivery());
        }
        if (cmd.getSupportsPickup() != null) {
            store.setSupportsPickup(cmd.getSupportsPickup());
        }
        if (cmd.getStatus() != null) {
            store.setStatus(cmd.getStatus());
        }
    }

    private static StoreVO toVO(Store store) {
        StoreVO vo = new StoreVO();
        vo.setId(store.getId());
        vo.setStoreCode(store.getStoreCode());
        vo.setStoreName(store.getStoreName());
        vo.setRegion(store.getRegion());
        vo.setAddress(store.getAddress());
        vo.setLongitude(store.getLongitude());
        vo.setLatitude(store.getLatitude());
        vo.setContactPhone(store.getContactPhone());
        vo.setStoreType(store.getStoreType());
        vo.setAreaM2(store.getAreaM2());
        vo.setBusinessHours(store.getBusinessHours());
        vo.setOpenDate(store.getOpenDate());
        vo.setManagerEmpId(store.getManagerEmpId());
        vo.setSupportsDelivery(store.getSupportsDelivery());
        vo.setSupportsPickup(store.getSupportsPickup());
        vo.setStatus(store.getStatus());
        return vo;
    }
}