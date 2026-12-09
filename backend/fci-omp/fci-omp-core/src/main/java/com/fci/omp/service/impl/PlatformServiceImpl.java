package com.fci.omp.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.omp.dto.PlatformQuery;
import com.fci.omp.dto.PlatformSaveCmd;
import com.fci.omp.dto.PlatformVO;
import com.fci.omp.entity.Platform;
import com.fci.omp.repository.PlatformRepository;
import com.fci.omp.service.PlatformService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlatformServiceImpl implements PlatformService {

	private final PlatformRepository platformRepository;

	@Override
	public PageResult<PlatformVO> page(PlatformQuery query) {
		Specification<Platform> spec = (root, cq, cb) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (query.getStatus() != null) {
				predicates.add(cb.equal(root.get("status"), query.getStatus()));
			}
			if (StringUtils.hasText(query.getKeyword())) {
				String like = "%" + query.getKeyword().trim() + "%";
				predicates.add(cb.or(cb.like(root.get("platformCode"), like),
						cb.like(root.get("platformName"), like)));
			}
			return cb.and(predicates.toArray(new Predicate[0]));
		};
		Page<Platform> page = platformRepository.findAll(spec, query.toPageable());
		List<PlatformVO> records = page.getContent().stream().map(this::toVO).toList();
		return PageResult.of(records, page.getTotalElements(), page.getNumber() + 1, page.getSize());
	}

	@Override
	public PlatformVO detail(Long id) {
		return require(id).map(this::toVO).orElseThrow(() -> new BizException("COMMON_404", "记录不存在"));
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long create(PlatformSaveCmd cmd) {
		Platform entity = new Platform();
		apply(cmd, entity);
		if (entity.getAutoAccept() == null) {
			entity.setAutoAccept(0);
		}
		if (entity.getSyncStatus() == null) {
			entity.setSyncStatus(1);
		}
		if (entity.getStatus() == null) {
			entity.setStatus(1);
		}
		try {
			return platformRepository.save(entity).getId();
		}
		catch (DataIntegrityViolationException ex) {
			throw new BizException("COMMON_409", "平台编码已存在");
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void update(Long id, PlatformSaveCmd cmd) {
		Platform entity = require(id).orElseThrow(() -> new BizException("COMMON_404", "记录不存在"));
		apply(cmd, entity);
		try {
			platformRepository.save(entity);
		}
		catch (DataIntegrityViolationException ex) {
			throw new BizException("COMMON_409", "平台编码已存在");
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delete(Long id) {
		if (platformRepository.softDelete(id) == 0) {
			throw new BizException("COMMON_404", "记录不存在");
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateSyncStatus(Long id, Integer syncStatus, LocalDateTime lastSyncTime) {
		Platform entity = require(id).orElseThrow(() -> new BizException("COMMON_404", "记录不存在"));
		if (syncStatus != null) {
			entity.setSyncStatus(syncStatus);
		}
		entity.setLastSyncTime(lastSyncTime == null ? LocalDateTime.now() : lastSyncTime);
	}

	private java.util.Optional<Platform> require(Long id) {
		return id == null ? java.util.Optional.empty() : platformRepository.findById(id);
	}

	private void apply(PlatformSaveCmd cmd, Platform entity) {
		if (cmd.getPlatformCode() != null) {
			entity.setPlatformCode(cmd.getPlatformCode());
		}
		if (cmd.getPlatformName() != null) {
			entity.setPlatformName(cmd.getPlatformName());
		}
		if (cmd.getApiType() != null) {
			entity.setApiType(cmd.getApiType());
		}
		if (cmd.getAppId() != null) {
			entity.setAppId(cmd.getAppId());
		}
		if (cmd.getCommissionRate() != null) {
			entity.setCommissionRate(cmd.getCommissionRate());
		}
		if (cmd.getAutoAccept() != null) {
			entity.setAutoAccept(cmd.getAutoAccept());
		}
		if (cmd.getSyncStatus() != null) {
			entity.setSyncStatus(cmd.getSyncStatus());
		}
		if (cmd.getLastSyncTime() != null) {
			entity.setLastSyncTime(cmd.getLastSyncTime());
		}
		if (cmd.getStatus() != null) {
			entity.setStatus(cmd.getStatus());
		}
	}

	private PlatformVO toVO(Platform entity) {
		PlatformVO vo = new PlatformVO();
		vo.setId(entity.getId());
		vo.setPlatformCode(entity.getPlatformCode());
		vo.setPlatformName(entity.getPlatformName());
		vo.setApiType(entity.getApiType());
		vo.setAppId(entity.getAppId());
		vo.setCommissionRate(entity.getCommissionRate());
		vo.setAutoAccept(entity.getAutoAccept());
		vo.setSyncStatus(entity.getSyncStatus());
		vo.setLastSyncTime(entity.getLastSyncTime());
		vo.setStatus(entity.getStatus());
		vo.setCreateTime(entity.getCreateTime());
		vo.setUpdateTime(entity.getUpdateTime());
		return vo;
	}

}