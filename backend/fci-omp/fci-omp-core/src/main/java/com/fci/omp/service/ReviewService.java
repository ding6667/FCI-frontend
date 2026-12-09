package com.fci.omp.service;

import com.fci.common.api.PageResult;
import com.fci.omp.dto.ReviewQuery;
import com.fci.omp.dto.ReviewReplyCmd;
import com.fci.omp.dto.ReviewSaveCmd;
import com.fci.omp.dto.ReviewVO;

public interface ReviewService {

    PageResult<ReviewVO> page(ReviewQuery query);

    ReviewVO get(Long id);

    Long create(ReviewSaveCmd cmd);

    void reply(Long id, ReviewReplyCmd cmd);

    void delete(Long id);
}