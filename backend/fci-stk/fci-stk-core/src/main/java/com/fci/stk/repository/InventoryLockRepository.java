package com.fci.stk.repository;

import com.fci.stk.entity.TInventoryLock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryLockRepository extends JpaRepository<TInventoryLock, Long> {

    Optional<TInventoryLock> findByLockNo(String lockNo);

    List<TInventoryLock> findByBatchId(Long batchId);

    List<TInventoryLock> findByStoreIdAndStatus(Long storeId, Byte status);

    List<TInventoryLock> findByOrderId(Long orderId);

    List<TInventoryLock> findByOrderIdAndStatus(Long orderId, Byte status);

    List<TInventoryLock> findByStatusAndReleaseTimeBefore(Byte status, java.time.Instant releaseTime);
}