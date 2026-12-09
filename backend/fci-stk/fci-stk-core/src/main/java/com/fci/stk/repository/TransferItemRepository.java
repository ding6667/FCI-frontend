package com.fci.stk.repository;

import com.fci.stk.entity.TTransferItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransferItemRepository extends JpaRepository<TTransferItem, Long> {

    List<TTransferItem> findByTransferOrder_Id(Long transferId);
}