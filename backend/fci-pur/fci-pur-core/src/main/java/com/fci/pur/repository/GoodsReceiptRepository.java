package com.fci.pur.repository;

import com.fci.pur.entity.TGoodsReceipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GoodsReceiptRepository extends JpaRepository<TGoodsReceipt, Long> {

	Optional<TGoodsReceipt> findByReceiptNo(String receiptNo);

	Page<TGoodsReceipt> findByPoId(Long poId, Pageable pageable);

	Page<TGoodsReceipt> findByStoreId(Long storeId, Pageable pageable);

	Page<TGoodsReceipt> findByStatus(Byte status, Pageable pageable);

}