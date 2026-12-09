package com.fci.store.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * STORE 分页查询基类，页码从 1 起。
 */
@Data
public class BaseQuery {

    @Schema(description = "当前页码，从 1 开始", defaultValue = "1", example = "1")
    private long current = 1;

    @Schema(description = "每页条数", defaultValue = "10", example = "10")
    private long size = 10;

    public Pageable toPageable() {
        return PageRequest.of((int) Math.max(current - 1, 0), (int) (size <= 0 ? 10 : size));
    }
}