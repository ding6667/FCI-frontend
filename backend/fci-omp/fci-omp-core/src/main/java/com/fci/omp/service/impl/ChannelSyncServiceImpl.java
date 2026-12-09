package com.fci.omp.service.impl;

import com.fci.common.exception.BizException;
import com.fci.omp.entity.ChannelAlloc;
import com.fci.omp.repository.ChannelAllocRepository;
import com.fci.omp.security.OperatorContext;
import com.fci.omp.security.OperatorUser;
import com.fci.omp.service.ChannelSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChannelSyncServiceImpl implements ChannelSyncService {

    private static final BigDecimal ZERO = new BigDecimal("0.000");

    private final ChannelAllocRepository channelAllocRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishSellable(Long skuId, Long storeId) {
        List<ChannelAlloc> allocations = channelAllocRepository.findAll(specSkuStore(skuId, storeId));
        for (ChannelAlloc alloc : allocations) {
            BigDecimal computed = recompute(alloc);
            // 下发到第三方平台：无外部接口，按成功处理
            alloc.setSellableQty(computed);
            alloc.setSyncStatus(1);
            alloc.setConservativeFlag(0);
            alloc.setSyncTime(LocalDateTime.now());
            alloc.setFailReason(null);
        }
        try {
            channelAllocRepository.saveAll(allocations);
        } catch (RuntimeException e) {
            throw new BizException("OMP_001", "渠道同步失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onChannelLock(String channel, Long skuId, BigDecimal qty) {
        OperatorUser user = OperatorContext.currentUser();
        Long storeId = user == null ? null : user.storeId();
        if (storeId == null) {
            throw new BizException("COMMON_400", "门店标识缺失");
        }
        ChannelAlloc alloc = channelAllocRepository
                .findBySkuIdAndStoreIdAndChannel(skuId, storeId, channel)
                .orElseThrow(() -> new BizException("COMMON_400", "渠道分配记录不存在"));
        BigDecimal newLocked = zero(alloc.getLockedQty()).add(zero(qty));
        BigDecimal computed = zero(alloc.getAllocQty()).subtract(newLocked);
        if (computed.compareTo(ZERO) < 0) {
            throw new BizException("OMP_002", "渠道锁定超量");
        }
        alloc.setLockedQty(newLocked);
        alloc.setSellableQty(computed);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int retryFailedSync() {
        List<ChannelAlloc> failed = channelAllocRepository.findAll(specSyncStatus(2));
        int success = 0;
        for (ChannelAlloc alloc : failed) {
            if (recompute(alloc).compareTo(ZERO) < 0) {
                continue;
            }
            alloc.setSellableQty(recompute(alloc));
            alloc.setSyncStatus(1);
            alloc.setConservativeFlag(0);
            alloc.setFailReason(null);
            alloc.setSyncTime(LocalDateTime.now());
            success++;
        }
        channelAllocRepository.saveAll(failed);
        return success;
    }

    private BigDecimal recompute(ChannelAlloc alloc) {
        return zero(alloc.getAllocQty()).subtract(zero(alloc.getLockedQty()));
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private Specification<ChannelAlloc> specSkuStore(Long skuId, Long storeId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("skuId"), skuId),
                cb.equal(root.get("storeId"), storeId));
    }

    private Specification<ChannelAlloc> specSyncStatus(Integer syncStatus) {
        return (root, query, cb) -> cb.equal(root.get("syncStatus"), syncStatus);
    }
}