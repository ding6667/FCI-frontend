package com.fci.stk.repository;

import com.fci.stk.entity.TWasteRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WasteRecordRepository extends JpaRepository<TWasteRecord, Long> {

    Optional<TWasteRecord> findByWasteNo(String wasteNo);

    List<TWasteRecord> findByStoreIdOrderByOccurTimeDesc(Long storeId);

    List<TWasteRecord> findByBatch_IdOrderByOccurTimeDesc(Long batchId);

    List<TWasteRecord> findByStoreIdAndWasteTypeOrderByOccurTimeDesc(Long storeId, Byte wasteType);
}