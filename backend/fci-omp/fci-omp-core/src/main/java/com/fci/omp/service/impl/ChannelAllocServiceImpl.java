package com.fci.omp.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.omp.api.dto.ChannelSellable;
import com.fci.omp.dto.ChannelAllocQuery;
import com.fci.omp.dto.ChannelAllocSaveCmd;
import com.fci.omp.dto.ChannelAllocVO;
import com.fci.omp.entity.ChannelAlloc;
import com.fci.omp.repository.ChannelAllocRepository;
import com.fci.omp.service.ChannelAllocService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChannelAllocServiceImpl implements ChannelAllocService {

    private static final BigDecimal ZERO = new BigDecimal("0.000");

    private final ChannelAllocRepository channelAllocRepository;

    @Override
    public PageResult<ChannelAllocVO> page(ChannelAllocQuery query) {
        List<Specification<ChannelAlloc>> specs = new ArrayList<>();
        if (query.getSkuId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("skuId"), query.getSkuId()));
        }
        if (query.getStoreId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("storeId"), query.getStoreId()));
        }
        if (query.getChannel() != null && !query.getChannel().isBlank()) {
            specs.add((root, q, cb) -> cb.equal(root.get("channel"), query.getChannel()));
        }
        if (query.getSyncStatus() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("syncStatus"), query.getSyncStatus()));
        }
        Specification<ChannelAlloc> spec = specs.stream()
                .reduce(Specification::and)
                .orElse((root, q, cb) -> cb.conjunction());
        Page<ChannelAlloc> page = channelAllocRepository.findAll(spec, query.toPageable());
        List<ChannelAllocVO> records = page.getContent().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
    }

    @Override
    public ChannelAllocVO get(Long id) {
        return toVO(load(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ChannelAllocSaveCmd cmd) {
        validateRatio(cmd.getAllocRatio());
        if (channelAllocRepository.findBySkuIdAndStoreIdAndChannel(
                cmd.getSkuId(), cmd.getStoreId(), cmd.getChannel()).isPresent()) {
            throw new BizException("COMMON_409", "该 SKU+门店+渠道 的分配已存在");
        }
        ChannelAlloc entity = new ChannelAlloc();
        apply(entity, cmd);
        try {
            return channelAllocRepository.save(entity).getId();
        } catch (DataIntegrityViolationException e) {
            throw new BizException("COMMON_409", "该 SKU+门店+渠道 的分配已存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ChannelAllocSaveCmd cmd) {
        ChannelAlloc entity = load(id);
        if (cmd.getAllocRatio() != null) {
            validateRatio(cmd.getAllocRatio());
        }
        apply(entity, cmd);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (channelAllocRepository.softDelete(id) == 0) {
            throw new BizException("COMMON_400", "渠道分配记录不存在");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sync(Long id, Integer syncStatus, String failReason) {
        ChannelAlloc entity = load(id);
        entity.setSyncStatus(syncStatus);
        entity.setSyncTime(LocalDateTime.now());
        if (Integer.valueOf(2).equals(syncStatus)) {
            entity.setConservativeFlag(1);
            entity.setFailReason(failReason);
        } else if (Integer.valueOf(1).equals(syncStatus)) {
            entity.setConservativeFlag(0);
            entity.setFailReason(null);
        }
        entity.setSellableQty(recomputeSellable(entity.getAllocQty(), entity.getLockedQty()));
    }

    @Override
    public ChannelSellable findSellable(Long skuId, Long storeId, String channel) {
        return channelAllocRepository.findBySkuIdAndStoreIdAndChannel(skuId, storeId, channel)
                .map(a -> new ChannelSellable(a.getSkuId(), a.getStoreId(), a.getChannel(),
                        a.getSellableQty(), a.getConservativeFlag()))
                .orElse(null);
    }

    private ChannelAlloc load(Long id) {
        return channelAllocRepository.findById(id)
                .orElseThrow(() -> new BizException("OMP_008", "渠道分配记录不存在"));
    }

    private void apply(ChannelAlloc entity, ChannelAllocSaveCmd cmd) {
        entity.setSkuId(cmd.getSkuId());
        entity.setStoreId(cmd.getStoreId());
        entity.setChannel(cmd.getChannel());
        entity.setAllocRatio(cmd.getAllocRatio());
        entity.setTotalAvailable(defaultZero(cmd.getTotalAvailable()));
        entity.setAllocQty(defaultZero(cmd.getAllocQty()));
        entity.setLockedQty(defaultZero(cmd.getLockedQty()));
        entity.setConservativeFlag(cmd.getConservativeFlag() == null ? 0 : cmd.getConservativeFlag());
        entity.setSyncStatus(cmd.getSyncStatus() == null ? 0 : cmd.getSyncStatus());
        if (cmd.getFailReason() != null) {
            entity.setFailReason(cmd.getFailReason());
        }
        // sellable_qty 每次写前重算，不信任入参
        entity.setSellableQty(recomputeSellable(entity.getAllocQty(), entity.getLockedQty()));
    }

    private BigDecimal recomputeSellable(BigDecimal allocQty, BigDecimal lockedQty) {
        BigDecimal sellable = defaultZero(allocQty).subtract(defaultZero(lockedQty));
        if (sellable.compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("OMP_002", "渠道锁定超量");
        }
        return sellable;
    }

    private void validateRatio(BigDecimal ratio) {
        if (ratio == null || ratio.compareTo(BigDecimal.ZERO) < 0 || ratio.compareTo(BigDecimal.ONE) > 0) {
            throw new BizException("COMMON_400", "分配比例非法，取值须在 0~1 之间");
        }
    }

    private BigDecimal defaultZero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private ChannelAllocVO toVO(ChannelAlloc entity) {
        ChannelAllocVO vo = new ChannelAllocVO();
        vo.setId(entity.getId());
        vo.setSkuId(entity.getSkuId());
        vo.setStoreId(entity.getStoreId());
        vo.setChannel(entity.getChannel());
        vo.setAllocRatio(entity.getAllocRatio());
        vo.setTotalAvailable(entity.getTotalAvailable());
        vo.setAllocQty(entity.getAllocQty());
        vo.setLockedQty(entity.getLockedQty());
        vo.setSellableQty(entity.getSellableQty());
        vo.setConservativeFlag(entity.getConservativeFlag());
        vo.setSyncStatus(entity.getSyncStatus());
        vo.setSyncTime(entity.getSyncTime());
        vo.setFailReason(entity.getFailReason());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}