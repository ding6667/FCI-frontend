package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量排班结果：成功条数与逐条失败明细，单条失败不阻断整批（hr-phase2-design.md §4.2）
 *
 * @author fci
 */
@Data
@Schema(description = "批量操作结果")
public class BatchResult implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "成功条数")
	private int successCount;

	@Schema(description = "失败明细")
	private List<Failure> failures = new ArrayList<>();

	public void addFailure(Long employeeId, LocalDate workDate, String code, String message) {
		this.failures.add(new Failure(employeeId, workDate, code, message));
	}

	/**
	 * 单条失败明细
	 */
	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	@Schema(description = "单条失败明细")
	public static class Failure implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private Long employeeId;

		private LocalDate workDate;

		private String code;

		private String message;

	}

}