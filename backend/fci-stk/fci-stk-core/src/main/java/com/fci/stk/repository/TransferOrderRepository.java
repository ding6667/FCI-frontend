package com.fci.stk.repository;

import com.fci.stk.entity.TTransferOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransferOrderRepository extends JpaRepository<TTransferOrder, Long> {

    Optional<TTransferOrder> findByTransferNo(String transferNo);

    List<TTransferOrder> findByFromStoreIdOrderByCreateTimeDesc(Long fromStoreId);

    List<TTransferOrder> findByStatusOrderByCreateTimeDesc(Byte status);
}