package com.fci.omp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * 分页查询基类，{@code current} 从 1 起计数。
 */
@Data
@Schema(description = "分页查询基类")
public class BaseQuery {

	@Schema(description = "当前页码", defaultValue = "1", example = "1")
	private long current = 1;

	@Schema(description = "每页条数", defaultValue = "10", example = "10")
	private long size = 10;

	public Pageable toPageable() {
		return PageRequest.of((int) Math.max(current - 1, 0), (int) (size <= 0 ? 10 : size));
	}

}