package com.fci.omp.service;

import com.fci.omp.dto.MappingResult;
import com.fci.omp.dto.PriceDiffVO;

import java.math.BigDecimal;
import java.util.List;

public interface PlatformMappingService {

	Long mapSku(Long platformId, String platformSkuId, Long skuId);

	MappingResult resolve(Long platformId, String platformSkuId, Long storeId, BigDecimal platformPrice);

	List<PriceDiffVO> patrolPriceDiff(Long platformId, Long storeId);

}