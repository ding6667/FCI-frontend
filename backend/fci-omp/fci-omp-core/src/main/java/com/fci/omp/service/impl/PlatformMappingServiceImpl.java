package com.fci.omp.service.impl;

import com.fci.common.exception.BizException;
import com.fci.omp.dto.MappingResult;
import com.fci.omp.dto.PriceDiffVO;
import com.fci.omp.entity.PlatformSkuMapping;
import com.fci.omp.repository.PlatformSkuMappingRepository;
import com.fci.omp.security.OperatorContext;
import com.fci.omp.security.OperatorUser;
import com.fci.omp.service.PlatformMappingService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 平台商品映射权威实现：mapSku / resolve / patrolPriceDiff。
 *
 * <p>
 * 错误码：OMP_003 本地 SKU 不存在、OMP_004 平台商品映射缺失、OMP_005 平台价差超限；
 * 唯一键冲突用 COMMON_409、参数缺失用 COMMON_400。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class PlatformMappingServiceImpl implements PlatformMappingService {

	private static final String HANG_REASON_PRICE_DIFF = "价差超限";

	private static final BigDecimal DEFAULT_PRICE_DIFF_LIMIT = new BigDecimal("2.00");

	private static final int MAPPING_STATUS_MAPPED = 1;

	private static final int MAPPING_STATUS_HANG = 2;

	private final PlatformSkuMappingRepository mappingRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long mapSku(Long platformId, String platformSkuId, Long skuId) {
		if (platformId == null || !StringUtils.hasText(platformSkuId) || skuId == null) {
			throw new BizException("COMMON_400", "平台ID、平台商品标识与本地SKU不能为空");
		}
		// TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)
		if (skuId <= 0) {
			throw new BizException("OMP_003", "本地 SKU 不存在");
		}
		OperatorUser user = OperatorContext.currentUser();
		Long storeId = user == null ? null : user.storeId();
		if (storeId == null) {
			throw new BizException("COMMON_400", "缺少门店上下文（X-Store-Id）");
		}
		PlatformSkuMapping mapping = new PlatformSkuMapping();
		mapping.setPlatformId(platformId);
		mapping.setPlatformSkuId(platformSkuId);
		mapping.setSkuId(skuId);
		mapping.setStoreId(storeId);
		mapping.setPriceDiffLimit(DEFAULT_PRICE_DIFF_LIMIT);
		mapping.setMappingStatus(MAPPING_STATUS_MAPPED);
		mapping.setLastSyncTime(LocalDateTime.now());
		try {
			return mappingRepository.save(mapping).getId();
		}
		catch (DataIntegrityViolationException ex) {
			throw new BizException("COMMON_409", "平台商品映射已存在");
		}
	}

	@Override
	public MappingResult resolve(Long platformId, String platformSkuId, Long storeId, BigDecimal platformPrice) {
		if (platformId == null || !StringUtils.hasText(platformSkuId) || storeId == null) {
			throw new BizException("COMMON_400", "平台ID、平台商品标识与门店不能为空");
		}
		// 禁止模糊匹配：严格按 平台 + 平台商品标识 + 门店 精确命中
		PlatformSkuMapping mapping = findMapping(platformId, platformSkuId.trim(), storeId)
			.orElseThrow(() -> new BizException("OMP_004", "平台商品映射缺失"));
		BigDecimal diffAmount = null;
		if (platformPrice != null && mapping.getPlatformPrice() != null && mapping.getPriceDiffLimit() != null) {
			diffAmount = platformPrice.subtract(mapping.getPlatformPrice()).abs();
			if (diffAmount.compareTo(mapping.getPriceDiffLimit()) > 0) {
				mapping.setMappingStatus(MAPPING_STATUS_HANG);
				mapping.setHangReason(HANG_REASON_PRICE_DIFF);
				mapping.setLastSyncTime(LocalDateTime.now());
				mappingRepository.save(mapping);
				throw new BizException("OMP_005", "平台价差超限");
			}
		}
		return toMappingResult(mapping, platformPrice, diffAmount);
	}

	@Override
	public List<PriceDiffVO> patrolPriceDiff(Long platformId, Long storeId) {
		Specification<PlatformSkuMapping> spec = (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (platformId != null) {
				predicates.add(cb.equal(root.get("platformId"), platformId));
			}
			if (storeId != null) {
				predicates.add(cb.equal(root.get("storeId"), storeId));
			}
			predicates.add(cb.equal(root.get("mappingStatus"), MAPPING_STATUS_HANG));
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		return mappingRepository.findAll(spec).stream().map(this::toPriceDiffVO).toList();
	}

	private Optional<PlatformSkuMapping> findMapping(Long platformId, String platformSkuId, Long storeId) {
		Specification<PlatformSkuMapping> spec = (root, query, cb) -> cb.and(
				cb.equal(root.get("platformId"), platformId),
				cb.equal(root.get("platformSkuId"), platformSkuId),
				cb.equal(root.get("storeId"), storeId));
		return mappingRepository.findAll(spec).stream().findFirst();
	}

	private MappingResult toMappingResult(PlatformSkuMapping mapping, BigDecimal platformPrice, BigDecimal diffAmount) {
		MappingResult result = new MappingResult();
		result.setMappingId(mapping.getId());
		result.setPlatformId(mapping.getPlatformId());
		result.setPlatformSkuId(mapping.getPlatformSkuId());
		result.setSkuId(mapping.getSkuId());
		result.setStoreId(mapping.getStoreId());
		result.setPlatformPrice(platformPrice != null ? platformPrice : mapping.getPlatformPrice());
		// TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)
		result.setLocalPrice(null);
		result.setDiffAmount(diffAmount);
		result.setMappingStatus(mapping.getMappingStatus());
		return result;
	}

	private PriceDiffVO toPriceDiffVO(PlatformSkuMapping mapping) {
		PriceDiffVO vo = new PriceDiffVO();
		vo.setMappingId(mapping.getId());
		vo.setPlatformId(mapping.getPlatformId());
		vo.setPlatformSkuId(mapping.getPlatformSkuId());
		vo.setSkuId(mapping.getSkuId());
		vo.setStoreId(mapping.getStoreId());
		vo.setPlatformPrice(mapping.getPlatformPrice());
		// TODO 跨模块 ART：GET /inner/art/sku/{skuId} → SkuInfo(skuId, skuName, unitPrice, spec)
		vo.setLocalPrice(null);
		vo.setDiffAmount(null);
		vo.setPriceDiffLimit(mapping.getPriceDiffLimit());
		vo.setMappingStatus(mapping.getMappingStatus());
		vo.setHangReason(mapping.getHangReason());
		return vo;
	}

}