package com.fci.employee.entity;

import jakarta.persistence.Column;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 敏感操作审批留痕（t_approval_record）。
 *
 * <p>
 * approveResult：0-待审 1-通过 2-驳回 3-撤回；needLevel=1 为额度内自动通过，2 为需上级裁决。
 * snapshotJson 落库为 MySQL JSON 列，实体以原文 String 承载。
 * </p>
 */
@Data
@Entity
@Table(name = "t_approval_record")
@SQLRestriction("is_deleted = 0")
public class ApprovalRecord extends com.fci.common.entity.AuditEntity implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String approvalNo;

	private String bizType;

	private Long bizId;

	private String bizNo;

	private Long applyEmpId;

	private BigDecimal applyAmount;

	private Integer needLevel;

	private Long approverEmpId;

	private Integer approveResult;

	private LocalDateTime approveTime;

	private String approveRemark;

	@Column(columnDefinition = "json")
	private String snapshotJson;

}