package com.fci.pur.repository;

import com.fci.pur.entity.TReceiptItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptItemRepository extends JpaRepository<TReceiptItem, Long> {

	List<TReceiptItem> findByReceiptId(Long receiptId);

	List<TReceiptItem> findBySkuId(Long skuId);

	List<TReceiptItem> findByBatchIdIn(List<Long> batchIds);

}