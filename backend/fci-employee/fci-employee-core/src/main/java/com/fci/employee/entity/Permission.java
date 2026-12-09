package com.fci.employee.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fci.common.entity.AuditEntity;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;

import java.io.Serial;
import java.io.Serializable;

/**
 * 权限点（t_permission）。
 *
 * <p>
 * permType：1-菜单 2-按钮 3-接口；parentId=0 为根权限。
 * </p>
 */
@Data
@Entity
@Table(name = "t_permission")
@SQLRestriction("is_deleted = 0")
public class Permission extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String permCode;

	private String permName;

	private Integer permType;

	private Long parentId;

	private String apiPath;

	private Integer sortOrder;

}