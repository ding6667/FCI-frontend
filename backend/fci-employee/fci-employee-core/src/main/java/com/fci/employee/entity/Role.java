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
 * 角色（t_role）。
 *
 * <p>
 * dataScope：ALL-总部 REGION-区域 STORE-本店 SELF-本人；isBuiltin=1 的内置角色禁止删除。
 * </p>
 */
@Data
@Entity
@Table(name = "t_role")
@SQLRestriction("is_deleted = 0")
public class Role extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String roleCode;

	private String roleName;

	private String dataScope;

	private Integer isBuiltin;

	private String remark;

	private Integer status;

}