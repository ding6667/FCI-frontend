package com.fci.pur.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import com.fci.pur.api.SupplierQualificationVO;
import com.fci.pur.constant.PurConstants;
import com.fci.pur.dto.CertificateSaveCmd;
import com.fci.pur.dto.SupplierCertificateVO;
import com.fci.pur.dto.SupplierSaveCmd;
import com.fci.pur.dto.SupplierVO;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.entity.TSupplierCertificate;
import com.fci.pur.repository.SupplierCertificateRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 供应商档案与资质实现（REQ-SCM-006、BR-09、UC-PUR-001/UC-PUR-007）。
 *
 * <p>
 * 门店归属与商品域关联不在本域数据内，如需联动见 fci-pur/docs/api-contract.md。
 * </p>
 *
 * @author fci
 */
@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

	private static final int DEFAULT_EXPIRING_DAYS = 30;

	private final SupplierRepository supplierRepository;

	private final SupplierCertificateRepository certificateRepository;

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long save(SupplierSaveCmd cmd) {
		TSupplier supplier;
		if (cmd.getId() == null) {
			supplierRepository.findBySupplierCode(cmd.getSupplierCode()).ifPresent(existing -> {
				throw new BizException(ErrorCode.COMMON_409, "供应商编码已存在：" + cmd.getSupplierCode());
			});
			supplier = new TSupplier();
			Instant now = Instant.now();
			supplier.setCreateTime(now);
			supplier.setUpdateTime(now);
			supplier.setIsDeleted((byte) 0);
		}
		else {
			supplier = supplierRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在"));
		}
		supplier.setSupplierCode(cmd.getSupplierCode());
		supplier.setSupplierName(cmd.getSupplierName());
		supplier.setSupplierType(cmd.getSupplierType());
		supplier.setContactPerson(cmd.getContactPerson());
		supplier.setContactPhone(cmd.getContactPhone());
		supplier.setTaxNo(cmd.getTaxNo());
		supplier.setMainOrigin(cmd.getMainOrigin());
		supplier.setCreditDays(cmd.getCreditDays());
		supplier.setQuoteDiscount(cmd.getQuoteDiscount());
		supplier.setQualificationExpireDate(cmd.getQualificationExpireDate());
		supplier.setCooperationScore(cmd.getCooperationScore());
		supplier.setCoopStatus(cmd.getCoopStatus() == null ? PurConstants.SUPPLIER_COOP_ACTIVE : cmd.getCoopStatus());
		supplier.setAuditStatus(
				cmd.getAuditStatus() == null ? PurConstants.SUPPLIER_AUDIT_PENDING : cmd.getAuditStatus());
		supplier.setRemark(cmd.getRemark());
		supplierRepository.save(supplier);
		return supplier.getId();
	}

	@Override
	public SupplierVO getById(Long id) {
		TSupplier supplier = supplierRepository.findById(id)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在"));
		return toVO(supplier);
	}

	@Override
	public List<SupplierVO> list(String keyword, Byte coopStatus) {
		List<TSupplier> suppliers;
		if (StrUtil.isNotBlank(keyword)) {
			suppliers = supplierRepository.findBySupplierNameContaining(keyword.trim());
			if (coopStatus != null) {
				suppliers = suppliers.stream().filter(s -> coopStatus.equals(s.getCoopStatus())).toList();
			}
		}
		else if (coopStatus != null) {
			suppliers = supplierRepository.findByCoopStatusAndAuditStatus(coopStatus, PurConstants.SUPPLIER_AUDIT_PASS);
		}
		else {
			suppliers = supplierRepository.findAll();
		}
		return suppliers.stream().map(this::toVO).toList();
	}

	@Override
	public SupplierQualificationVO checkQualification(Long supplierId, List<String> certTypes) {
		TSupplier supplier = supplierRepository.findById(supplierId)
			.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "供应商不存在"));
		SupplierQualificationVO result = new SupplierQualificationVO();
		result.setSupplierId(supplierId);
		List<String> missing = new ArrayList<>();
		List<String> expired = new ArrayList<>();

		LocalDate today = LocalDate.now();
		List<TSupplierCertificate> certificates = certificateRepository.findBySupplierId(supplierId);
		List<String> requiredTypes = (certTypes == null || certTypes.isEmpty())
				? List.of(PurConstants.CERT_BUSINESS_LICENSE, PurConstants.CERT_FOOD_LICENSE,
						PurConstants.CERT_QUARANTINE)
				: certTypes;
		for (String type : requiredTypes) {
			List<TSupplierCertificate> typed = certificates.stream()
				.filter(c -> type.equals(c.getCertType()))
				.toList();
			if (typed.isEmpty()) {
				missing.add(type);
			}
			else if (typed.stream().allMatch(c -> c.getValidTo().isBefore(today))) {
				expired.add(type);
			}
		}
		if (supplier.getQualificationExpireDate() != null
				&& supplier.getQualificationExpireDate().isBefore(today)) {
			expired.add("MAIN_QUALIFICATION");
		}
		result.setMissingCertTypes(missing);
		result.setExpiredCertTypes(expired);
		result.setQualified(missing.isEmpty() && expired.isEmpty());
		return result;
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public Long saveCertificate(CertificateSaveCmd cmd) {
		TSupplierCertificate certificate;
		if (cmd.getId() == null) {
			certificate = new TSupplierCertificate();
			Instant now = Instant.now();
			certificate.setCreateTime(now);
			certificate.setUpdateTime(now);
			certificate.setIsDeleted((byte) 0);
		}
		else {
			certificate = certificateRepository.findById(cmd.getId())
				.orElseThrow(() -> new BizException(ErrorCode.COMMON_404, "证照记录不存在"));
		}
		certificate.setSupplierId(cmd.getSupplierId());
		certificate.setCertType(cmd.getCertType());
		certificate.setCertNo(cmd.getCertNo());
		certificate.setIssueOrg(cmd.getIssueOrg());
		certificate.setValidFrom(cmd.getValidFrom());
		certificate.setValidTo(cmd.getValidTo());
		certificate.setFileUrl(cmd.getFileUrl());
		certificate.setVerifyStatus(cmd.getVerifyStatus() == null ? (byte) 0 : cmd.getVerifyStatus());
		certificate.setWarnDays(cmd.getWarnDays() == null ? DEFAULT_EXPIRING_DAYS : cmd.getWarnDays());
		certificate.setLastCheckDate(LocalDate.now());
		certificateRepository.save(certificate);
		return certificate.getId();
	}

	@Override
	public List<SupplierCertificateVO> listCertificates(Long supplierId) {
		return certificateRepository.findBySupplierId(supplierId).stream().map(this::toCertificateVO).toList();
	}

	@Override
	public List<SupplierCertificateVO> listExpiring(Integer days) {
		LocalDate today = LocalDate.now();
		int window = days == null || days < 0 ? DEFAULT_EXPIRING_DAYS : days;
		return certificateRepository.findByValidToBetween(today, today.plusDays(window))
			.stream()
			.map(this::toCertificateVO)
			.toList();
	}

	private SupplierVO toVO(TSupplier supplier) {
		SupplierVO vo = new SupplierVO();
		vo.setId(supplier.getId());
		vo.setSupplierCode(supplier.getSupplierCode());
		vo.setSupplierName(supplier.getSupplierName());
		vo.setSupplierType(supplier.getSupplierType());
		vo.setContactPerson(supplier.getContactPerson());
		vo.setContactPhone(supplier.getContactPhone());
		vo.setTaxNo(supplier.getTaxNo());
		vo.setMainOrigin(supplier.getMainOrigin());
		vo.setCreditDays(supplier.getCreditDays());
		vo.setQuoteDiscount(supplier.getQuoteDiscount());
		vo.setQualificationExpireDate(supplier.getQualificationExpireDate());
		vo.setCooperationScore(supplier.getCooperationScore());
		vo.setCoopStatus(supplier.getCoopStatus());
		vo.setAuditStatus(supplier.getAuditStatus());
		vo.setRemark(supplier.getRemark());
		vo.setCertificates(
				certificateRepository.findBySupplierId(supplier.getId()).stream().map(this::toCertificateVO).toList());
		vo.setCreateTime(supplier.getCreateTime());
		vo.setUpdateTime(supplier.getUpdateTime());
		return vo;
	}

	private SupplierCertificateVO toCertificateVO(TSupplierCertificate certificate) {
		SupplierCertificateVO vo = new SupplierCertificateVO();
		vo.setId(certificate.getId());
		vo.setSupplierId(certificate.getSupplierId());
		vo.setCertType(certificate.getCertType());
		vo.setCertNo(certificate.getCertNo());
		vo.setIssueOrg(certificate.getIssueOrg());
		vo.setValidFrom(certificate.getValidFrom());
		vo.setValidTo(certificate.getValidTo());
		vo.setFileUrl(certificate.getFileUrl());
		vo.setVerifyStatus(certificate.getVerifyStatus());
		vo.setWarnDays(certificate.getWarnDays());
		vo.setLastCheckDate(certificate.getLastCheckDate());
		if (certificate.getValidTo() != null) {
			vo.setRemainingDays((int) ChronoUnit.DAYS.between(LocalDate.now(), certificate.getValidTo()));
		}
		vo.setCreateTime(certificate.getCreateTime());
		return vo;
	}

}