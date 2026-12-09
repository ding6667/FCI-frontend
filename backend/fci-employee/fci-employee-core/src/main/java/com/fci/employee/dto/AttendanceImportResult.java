package com.fci.employee.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 打卡导入结果（hr-phase2-design.md §4.3）：accepted 入库条数，skipped 去重/重复条数。
 *
 * @author fci
 */
@Data
public class AttendanceImportResult implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private int accepted;

	private int skipped;

	private List<FailureItem> failures = new ArrayList<>();

	/**
	 * 单条失败明细
	 */
	@Data
	public static class FailureItem implements Serializable {

		@Serial
		private static final long serialVersionUID = 1L;

		private String employeeNo;

		private LocalDateTime punchTime;

		private String code;

		private String message;

	}

}