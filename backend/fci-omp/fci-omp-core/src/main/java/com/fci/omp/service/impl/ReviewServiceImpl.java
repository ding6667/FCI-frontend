package com.fci.omp.service.impl;

import com.fci.common.api.PageResult;
import com.fci.common.exception.BizException;
import com.fci.omp.dto.ReviewQuery;
import com.fci.omp.dto.ReviewReplyCmd;
import com.fci.omp.dto.ReviewSaveCmd;
import com.fci.omp.dto.ReviewVO;
import com.fci.omp.entity.Review;
import com.fci.omp.repository.ReviewRepository;
import com.fci.omp.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;

    @Override
    public PageResult<ReviewVO> page(ReviewQuery query) {
        List<Specification<Review>> specs = new ArrayList<>();
        if (query.getSkuId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("skuId"), query.getSkuId()));
        }
        if (query.getStoreId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("storeId"), query.getStoreId()));
        }
        if (query.getMemberId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("memberId"), query.getMemberId()));
        }
        if (query.getOrderId() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("orderId"), query.getOrderId()));
        }
        if (query.getVisibleFlag() != null) {
            specs.add((root, q, cb) -> cb.equal(root.get("visibleFlag"), query.getVisibleFlag()));
        }
        Specification<Review> spec = specs.stream()
                .reduce(Specification::and)
                .orElse((root, q, cb) -> cb.conjunction());
        Page<Review> page = reviewRepository.findAll(spec, query.toPageable());
        List<ReviewVO> records = page.getContent().stream().map(this::toVO).toList();
        return PageResult.of(records, page.getTotalElements(), query.getCurrent(), query.getSize());
    }

    @Override
    public ReviewVO get(Long id) {
        return toVO(load(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReviewSaveCmd cmd) {
        validateScore(cmd.getScoreQuality());
        validateScore(cmd.getScoreDelivery());
        validateScore(cmd.getScoreService());

        Review entity = new Review();
        entity.setOrderId(cmd.getOrderId());
        entity.setOrderItemId(cmd.getOrderItemId());
        entity.setMemberId(cmd.getMemberId());
        entity.setSkuId(cmd.getSkuId());
        entity.setStoreId(cmd.getStoreId());
        entity.setScoreQuality(cmd.getScoreQuality() == null ? 5 : cmd.getScoreQuality());
        entity.setScoreDelivery(cmd.getScoreDelivery());
        entity.setScoreService(cmd.getScoreService());
        entity.setContent(cmd.getContent());
        entity.setImageJson(cmd.getImageJson());
        String issueType = cmd.getIssueType() == null ? "NONE" : cmd.getIssueType();
        entity.setIssueType(issueType);
        entity.setVisibleFlag(1);
        if (!"NONE".equals(issueType)) {
            // TODO 跨模块 OMS：POST /inner/oms/ticket 由评价自动转售后工单；工单接口未接入，ticket_id 保持空
            entity.setTicketId(null);
        }
        return reviewRepository.save(entity).getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(Long id, ReviewReplyCmd cmd) {
        Review entity = load(id);
        entity.setReplyContent(cmd.getReplyContent());
        entity.setReplyTime(LocalDateTime.now());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (reviewRepository.softDelete(id) == 0) {
            throw new BizException("OMP_006", "评价不存在");
        }
    }

    private Review load(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new BizException("OMP_006", "评价不存在"));
    }

    private void validateScore(Integer score) {
        if (score != null && (score < 1 || score > 5)) {
            throw new BizException("OMP_005", "评分超出 1~5 范围");
        }
    }

    private ReviewVO toVO(Review entity) {
        ReviewVO vo = new ReviewVO();
        vo.setId(entity.getId());
        vo.setOrderId(entity.getOrderId());
        vo.setOrderItemId(entity.getOrderItemId());
        vo.setMemberId(entity.getMemberId());
        vo.setSkuId(entity.getSkuId());
        vo.setStoreId(entity.getStoreId());
        vo.setScoreQuality(entity.getScoreQuality());
        vo.setScoreDelivery(entity.getScoreDelivery());
        vo.setScoreService(entity.getScoreService());
        vo.setContent(entity.getContent());
        vo.setImageJson(entity.getImageJson());
        vo.setIssueType(entity.getIssueType());
        vo.setTicketId(entity.getTicketId());
        vo.setReplyContent(entity.getReplyContent());
        vo.setReplyTime(entity.getReplyTime());
        vo.setVisibleFlag(entity.getVisibleFlag());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}