package com.fci.pur.service;

import com.fci.pur.dto.GoodsReceiptVO;
import com.fci.pur.dto.ReceiptCmd;
import org.springframework.data.domain.Page;

/**
 * 到货验收服务（REQ-SCM-005、BR-02 皮重、BR-08 定级扣重、BR-09 索证、BR-12 批次追溯）。
 *
 * <p>
 * 验收合格行生成 STK 批次（t_batch）并写库存流水（type=1），经 fci-stk-api
 * {@code RemoteStkBatchService} 完成；批次号由库存域生成。
 * </p>
 *
 * @author fci
 */
public interface GoodsReceiptService {

	/**
	 * 提交验收：索证校验（BR-09，PUR_004）→ 过磅定级（BR-08）→ 生成验收单与明细 →
	 * 合格行生成批次入库（跨域调用）→ 回写采购单到货量 → 整批拒收置 PUR_005。
	 * @return 验收单出参（含批次回执）
	 */
	GoodsReceiptVO receiveGoods(ReceiptCmd cmd);

	/**
	 * 按单号查询（含明细）。
	 */
	GoodsReceiptVO getByReceiptNo(String receiptNo);

	/**
	 * 分页查询验收单。
	 */
	Page<GoodsReceiptVO> list(Byte status, Long storeId, Long poId, int page, int size);

}