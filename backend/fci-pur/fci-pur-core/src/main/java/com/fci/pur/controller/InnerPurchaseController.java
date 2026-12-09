package com.fci.pur.controller;

import com.fci.common.api.ApiResult;
import com.fci.pur.api.PurchaseOrderSummaryVO;
import com.fci.pur.api.ReceiptItemSummaryVO;
import com.fci.pur.api.ReceiptSummaryVO;
import com.fci.pur.api.SupplierQualificationVO;
import com.fci.pur.api.SupplierSummaryVO;
import com.fci.pur.entity.TGoodsReceipt;
import com.fci.pur.entity.TPurchaseOrder;
import com.fci.pur.entity.TReceiptItem;
import com.fci.pur.entity.TSupplier;
import com.fci.pur.repository.GoodsReceiptRepository;
import com.fci.pur.repository.PurchaseOrderRepository;
import com.fci.pur.repository.ReceiptItemRepository;
import com.fci.pur.repository.SupplierRepository;
import com.fci.pur.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 采购域内部接口，仅服务间调用（/inner/purchase/**），供 fci-stk 批次追溯消费。
 *
 * @author fci
 */
@RestController
@RequestMapping("/inner/purchase")
@RequiredArgsConstructor
@Tag(name = "内部接口")
public class InnerPurchaseController {

	private final SupplierRepository supplierRepository;

	private final PurchaseOrderRepository purchaseOrderRepository;

	private final GoodsReceiptRepository goodsReceiptRepository;

	private final ReceiptItemRepository receiptItemRepository;

	private final SupplierService supplierService;

	@GetMapping("/supplier/{supplierId}")
	@Operation(summary = "供应商摘要（BR-12 批次绑定供应商）")
	public SupplierSummaryVO getSupplier(@PathVariable Long supplierId) {
		TSupplier supplier = supplierRepository.findById(supplierId).orElse(null);
		if (supplier == null) {
			return null;
		}
		SupplierSummaryVO vo = new SupplierSummaryVO();
		vo.setId(supplier.getId());
		vo.setSupplierCode(supplier.getSupplierCode());
		vo.setSupplierName(supplier.getSupplierName());
		vo.setCreditDays(supplier.getCreditDays());
		vo.setCoopStatus(supplier.getCoopStatus());
		if (supplier.getQualificationExpireDate() != null) {
			vo.setQualificationExpireDate(supplier.getQualificationExpireDate().toString());
		}
		vo.setCooperationScore(supplier.getCooperationScore());
		return vo;
	}

	@GetMapping("/supplier/{supplierId}/qualification")
	@Operation(summary = "供应商资质校验（BR-09）")
	public SupplierQualificationVO checkSupplierQualification(@PathVariable Long supplierId) {
		return supplierService.checkQualification(supplierId, null);
	}

	@GetMapping("/purchase-order/{poId}")
	@Operation(summary = "采购单摘要（批次追溯 po_id 反查）")
	public PurchaseOrderSummaryVO getPurchaseOrder(@PathVariable Long poId) {
		TPurchaseOrder order = purchaseOrderRepository.findById(poId).orElse(null);
		if (order == null) {
			return null;
		}
		PurchaseOrderSummaryVO vo = new PurchaseOrderSummaryVO();
		vo.setId(order.getId());
		vo.setPoNo(order.getPoNo());
		vo.setSupplierId(order.getSupplierId());
		vo.setStoreId(order.getStoreId());
		if (order.getExpectArriveDate() != null) {
			vo.setExpectArriveDate(order.getExpectArriveDate().toString());
		}
		vo.setStatus(order.getStatus());
		vo.setTotalAmount(order.getTotalAmount());
		return vo;
	}

	@GetMapping("/receipt/{receiptId}")
	@Operation(summary = "验收单摘要（批次追溯 receipt_id 反查，含定级明细）")
	public ReceiptSummaryVO getReceipt(@PathVariable Long receiptId) {
		TGoodsReceipt receipt = goodsReceiptRepository.findById(receiptId).orElse(null);
		if (receipt == null) {
			return null;
		}
		ReceiptSummaryVO vo = new ReceiptSummaryVO();
		vo.setId(receipt.getId());
		vo.setReceiptNo(receipt.getReceiptNo());
		vo.setPoId(receipt.getPoId());
		vo.setSupplierId(receipt.getSupplierId());
		vo.setStoreId(receipt.getStoreId());
		vo.setCertCheckStatus(receipt.getCertCheckStatus());
		vo.setStatus(receipt.getStatus());
		vo.setTotalNetWeight(receipt.getTotalNetWeight());
		List<ReceiptItemSummaryVO> items = receiptItemRepository.findByReceiptId(receiptId)
			.stream()
			.map(this::toItemSummary)
			.toList();
		vo.setItems(items);
		return vo;
	}

	private ReceiptItemSummaryVO toItemSummary(TReceiptItem item) {
		ReceiptItemSummaryVO vo = new ReceiptItemSummaryVO();
		vo.setId(item.getId());
		vo.setSkuId(item.getSkuId());
		vo.setGrade(item.getGrade());
		vo.setNetWeight(item.getNetWeight());
		vo.setRejectWeight(item.getRejectWeight());
		vo.setBatchId(item.getBatchId());
		return vo;
	}

}