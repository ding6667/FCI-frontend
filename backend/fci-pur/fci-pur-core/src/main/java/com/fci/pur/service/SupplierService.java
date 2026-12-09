package com.fci.pur.service;

import com.fci.pur.api.SupplierQualificationVO;
import com.fci.pur.dto.CertificateSaveCmd;
import com.fci.pur.dto.SupplierCertificateVO;
import com.fci.pur.dto.SupplierSaveCmd;
import com.fci.pur.dto.SupplierVO;

import java.util.List;

/**
 * 供应商档案与资质服务（REQ-SCM-006、BR-09 索证完整性）。
 *
 * @author fci
 */
public interface SupplierService {

	/**
	 * 新建或修改供应商档案（编码唯一，BR-28）。
	 */
	Long save(SupplierSaveCmd cmd);

	/**
	 * 查询供应商详情（含证照清单）。
	 */
	SupplierVO getById(Long id);

	/**
	 * 按名称关键词与合作状态查询。
	 */
	List<SupplierVO> list(String keyword, Byte coopStatus);

	/**
	 * 资质校验：缺证或过期供应商在下单与验收两处硬阻断（BR-09）。
	 */
	SupplierQualificationVO checkQualification(Long supplierId, List<String> certTypes);

	/**
	 * 新建或修改证照记录。
	 */
	Long saveCertificate(CertificateSaveCmd cmd);

	/**
	 * 查询供应商证照清单（含剩余有效天数）。
	 */
	List<SupplierCertificateVO> listCertificates(Long supplierId);

	/**
	 * 证照到期预警（默认 30 天内）。
	 */
	List<SupplierCertificateVO> listExpiring(Integer days);

}