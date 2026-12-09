package com.fci.stk.repository;

import com.fci.stk.entity.TStocktake;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StocktakeRepository extends JpaRepository<TStocktake, Long> {

    Optional<TStocktake> findByStocktakeNo(String stocktakeNo);

    List<TStocktake> findByStoreIdOrderByCreateTimeDesc(Long storeId);

    List<TStocktake> findByStatusOrderByCreateTimeDesc(Byte status);
}