package com.fci.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 全项目"只追加"流水实体公共基类：仅含创建时间，无更新时间与逻辑删除标记。
 *
 * <p>
 * 适用于只插入、不更新的流水表（考勤打卡记录、操作日志、称重记录等）。
 * </p>
 */
@MappedSuperclass
@Getter
@Setter
public abstract class CreateOnlyEntity implements Serializable {

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createTime;

}