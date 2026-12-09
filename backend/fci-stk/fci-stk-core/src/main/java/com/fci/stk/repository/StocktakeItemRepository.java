package com.fci.stk.repository;

import com.fci.stk.entity.TStocktakeItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StocktakeItemRepository extends JpaRepository<TStocktakeItem, Long> {

    List<TStocktakeItem> findByStocktake_Id(Long stocktakeId);
}