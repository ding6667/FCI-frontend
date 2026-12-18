package com.fci.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fci.common.entity.CreateOnlyEntity;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 操作审计日志（t_operation_log）。
 *
 * <p>
 * 流水表：只有 create_time，没有 update_time / is_deleted，实体不得补这两个字段。
 * </p>
 */
@Data
@Entity
@Table(name = "t_operation_log")
public class OperationLog extends CreateOnlyEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long operatorEmpId;

	private Integer operatorType;

	private String module;

	private String action;

	private String targetType;

	private Long targetId;

	@Column(columnDefinition = "json")
	private String beforeJson;

	@Column(columnDefinition = "json")
	private String afterJson;

	private String clientIp;

}