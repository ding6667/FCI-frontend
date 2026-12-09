package com.fci.employee.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 员工档案扩展视图（hr-phase2-design.md §4.6），含证照列表与直属上级姓名。
 *
 * @author fci
 */
@Data
@Schema(description = "员工档案扩展视图")
public class EmployeeProfileVO implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	@Schema(description = "员工ID")
	private Long id;

	@Schema(description = "员工编号")
	private String empNo;

	@Schema(description = "姓名")
	private String empName;

	@Schema(description = "所属门店ID")
	private Long storeId;

	@Schema(description = "所属门店名称")
	private String storeName;

	@Schema(description = "岗位")
	private String jobTitle;

	@Schema(description = "状态：0-离职 1-在职 2-冻结")
	private Integer status;

	@Schema(description = "入职日期")
	private LocalDate entryDate;

	@Schema(description = "身份证号（脱敏）")
	private String idCard;

	@Schema(description = "性别：1-男 2-女")
	private Integer gender;

	@Schema(description = "出生日期")
	private LocalDate birthDate;

	@Schema(description = "紧急联系人")
	private String emergencyContact;

	@Schema(description = "紧急联系电话")
	private String emergencyPhone;

	@Schema(description = "住址")
	private String address;

	@Schema(description = "用工类型：1-全职 2-兼职 3-小时工")
	private Integer employmentType;

	@Schema(description = "试用期结束日")
	private LocalDate probationEnd;

	@Schema(description = "合同开始日")
	private LocalDate contractStart;

	@Schema(description = "合同结束日")
	private LocalDate contractEnd;

	@Schema(description = "离职日期")
	private LocalDate leaveDate;

	@Schema(description = "离职原因")
	private String leaveReason;

	@Schema(description = "直属上级员工ID")
	private Long supervisorId;

	@Schema(description = "直属上级姓名")
	private String supervisorName;

	@Schema(description = "是否可复职：0-否 1-是")
	private Integer rehireFlag;

	@Schema(description = "证照列表")
	private List<CertificateVO> certificates;

}