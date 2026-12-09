package com.fci.employee.dto;

import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * 通用分页查询基类，与 pig 的 current/size 分页口径保持一致。
 *
 * @author employee-system
 */
@Data
public class PageQuery {

	private long current = 1;

	private long size = 10;

	/**
	 * 转换为 Spring Data 分页参数。
	 * @return 分页参数
	 */
	public Pageable toPageable() {
		return PageRequest.of((int) Math.max(current - 1, 0), (int) (size <= 0 ? 10 : size));
	}

}