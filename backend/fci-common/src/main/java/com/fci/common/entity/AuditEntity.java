package com.fci.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 全项目实体公共审计字段基类：创建时间、更新时间与逻辑删除标记。
 *
 * <p>
 * 各业务模块实体按需继承；无审计字段的表（如 t_weighing_record）不继承。
 * </p>
 */
@MappedSuperclass
@Getter
@Setter
public abstract class AuditEntity implements Serializable {

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createTime;

	@UpdateTimestamp
	@Column(nullable = false)
	private LocalDateTime updateTime;

	@Column(nullable = false)
	private Integer isDeleted = 0;

}