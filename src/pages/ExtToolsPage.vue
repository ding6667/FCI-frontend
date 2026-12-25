<script setup lang="ts">
import { reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { useAppStore } from '@/store/useAppStore'
import { createPayroll, payPayroll } from '@/api/hr'
import {
  listGradeStandardAdmin, saveGradeStandard, listProductImages, saveProductImage, calcMemberPrice,
} from '@/api/biz/art'
import {
  listSupplierScores, refreshSupplierScores, replenishSuggestionsExt, deliveryWindowCheck,
} from '@/api/biz/pur'
import { confirmStocktake, adjustStocktake, reprocessWaste } from '@/api/biz/stk'
import {
  createOfflineTrade, syncOfflineTrades, listOfflineTrades, proxyAfterSale, checkScheduleConflict, printReceipt,
} from '@/api/biz/store'
import {
  getCart, addCartItem, updateCartItem, deleteCartItem, listCampaignSlots, saveCampaignSlot, mockPlatformPull,
} from '@/api/biz/omp'
import {
  listReturnReceipts, createReturnReceipt, inspectReturnReceipt, decideLiability,
  listFulfillmentPolicies, saveFulfillmentPolicy, routeOrder, orderReviewStats,
} from '@/api/biz/oms'
import {
  listGroupBuys, createGroupBuy, joinGroupBuy, completeGroupBuy, listGroupCommissions,
  listGrowthRecords, addGrowthRecord, relevelMember, requestBudgetApproval,
} from '@/api/biz/crm'
import { exportReportCsv, mockIssueInvoice, mockPrepay, costApprovalCheck } from '@/api/biz/fin'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  return []
}
const str = (v: unknown, d = '') => (v === null || v === undefined || v === '' ? d : String(v))

const store = useAppStore()
const tab = ref('sys')
const loading = ref(false)
const result = ref('')
const TABS = [
  { id: 'sys', label: 'SYS 员工' }, { id: 'art', label: 'ART 商品' }, { id: 'pur', label: 'PUR 采购' },
  { id: 'stk', label: 'STK 库存' }, { id: 'store', label: 'STORE 门店' }, { id: 'omp', label: 'OMP 商城' },
  { id: 'oms', label: 'OMS 订单' }, { id: 'crm', label: 'CRM 会员' }, { id: 'fin', label: 'FIN 财务' },
] as const

const exec = async (fn: () => Promise<unknown>, okText = '操作成功') => {
  loading.value = true
  try {
    result.value = JSON.stringify(await fn(), null, 2)
    store.showToast(okText)
  } catch (e) {
    store.showToast((e as Error)?.message || '操作失败', true)
  } finally { loading.value = false }
}

/* ---------- SYS ---------- */
const payroll = reactive({ employeeId: 1, period: '2026-12', baseSalary: 8000, attendanceDays: 22, overtimeMinutes: 60, commissionAmount: 300, deductionAmount: 0 })
const payrollId = ref('1')
const scheduleCheckForm = reactive({ employeeId: 1, workDate: '2026-12-26' })

/* ---------- ART ---------- */
const grade = reactive({ categoryId: 1, gradeCode: 'A', gradeName: '特级果', minWeight: 200, maxWeight: 350, minSugar: 13, maxSugar: 20, appearancePassRate: 0.98, priceFactor: 1.3 })
const imageForm = reactive({ productId: 1, imageUrl: 'https://mock.fci.local/art/product1-gallery.jpg', imageType: 3, sortOrder: 1 })
const memberCalcForm = reactive({ skuId: 1, memberId: 1, qty: 1 })
const imageList = ref<Rec[]>([])

/* ---------- PUR ---------- */
const scoreQuery = reactive({ supplierId: '', period: '2026-12' })
const replenishForm = reactive({ storeId: 1 })
const windowForm = reactive({ storeId: 1, arriveDate: '2026-12-26', timeWindow: '09:00-11:00' })

/* ---------- STK ---------- */
const stocktakeId = ref('1')
const reprocessForm = reactive({ recipeId: 1, batchId: 1, portions: 1 })

/* ---------- STORE ---------- */
const offlineForm = reactive({ tradeNo: `OFF${Date.now()}`, storeId: 1, employeeId: 2, amount: 39.9, paymentMethod: 'CASH', payloadJson: '{"offline":true}', idempotencyKey: `off-${Date.now()}` })
const storeIdQuery = reactive({ storeId: 1 })
const shiftCheckForm = reactive({ employeeId: 1, workDate: '2026-12-26' })
const printForm = reactive({ tradeNo: 'OFF20261225001', amount: 38.6, cashier: '收银员' })
const afterSaleForm = reactive({ orderId: 1, memberId: 1, storeId: 1, type: 1, reason: '口感不符', amount: 19.9 })

/* ---------- OMP ---------- */
const cartQuery = reactive({ memberId: 1, storeId: 1 })
const cartForm = reactive({ memberId: 1, storeId: 1, skuId: 1, qty: 1, unitPrice: 19.9 })
const cartItemId = ref('1')
const slotForm = reactive({ slotCode: `SLOT${Date.now()}`, slotName: '首页新位', slotType: 1, storeId: 0, skuId: 1, sortOrder: 9 })
const platformId = ref('1')

/* ---------- OMS ---------- */
const returnForm = reactive({ ticketNo: 'AS20261225001', orderId: 1, storeId: 1, skuId: 1, batchId: 1, returnQty: 1 })
const inspectForm = reactive({ receiptId: '1', inspectResult: 1, remark: '外观完好，可回库' })
const liabilityForm = reactive({ ticketNo: 'AS20261225001', responsibility: 'SUPPLIER', handlerEmpId: 1 })
const policyForm = reactive({ policyCode: `FP${Date.now()}`, storeId: 1, warehouseId: 2, priority: 3, minStockRate: 0.2, radiusKm: 15 })
const routeOrderNo = ref('ORD-20261121-118')

/* ---------- CRM ---------- */
const groupForm = reactive({ skuId: 1, storeId: 1, leaderMemberId: 1, targetQty: 10, groupPrice: 15.9, expireTime: '2026-12-31 23:59:59' })
const joinForm = reactive({ groupId: '1', memberId: 2, qty: 2, payAmount: 31.8 })
const commissionGroupId = ref('1')
const growthForm = reactive({ memberId: 1, changeValue: 20, reason: '手工调整' })
const growthMemberId = ref('1')
const relevelMemberId = ref('1')
const budgetForm = reactive({ taskId: '1', amount: 500, applyEmpId: 1 })

/* ---------- FIN ---------- */
const exportForm = reactive({ from: '2026-11-01', to: '2026-12-25', storeId: 1 })
const invoiceId = ref('1')
const prepayForm = reactive({ channel: 'WECHAT', amount: 19.9 })
const costForm = reactive({ skuId: 1, newCost: 30, storeId: 1 })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">EXTENSION CONSOLE · 2026-12-25</p>
        <h1 class="page-title">扩展能力中心</h1>
        <p class="page-desc">本轮补齐的全部扩展接口集中入口：薪酬、分级/图册、供应商评分、盘点调账、离线收银、购物车、售后回收、团购分佣、报表导出等。外部依赖均返回 mock。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="result = ''"><Icon name="i-refresh" />清空结果</button>
      </div>
    </div>

    <div class="filter-row"><div class="filter-chips">
      <button v-for="t in TABS" :key="t.id" :class="['filter-chip', tab === t.id ? 'active' : '']" @click="tab = t.id">{{ t.label }}</button>
    </div></div>

    <!-- SYS -->
    <section v-if="tab === 'sys'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">员工薪酬与排班</div></div>
      <div class="panel-body">
        <h4>生成工资单（简化算薪）</h4>
        <div class="form-grid">
          <label><span class="field-label">员工ID</span><input class="field" v-model.number="payroll.employeeId" /></label>
          <label><span class="field-label">期间</span><input class="field" v-model="payroll.period" /></label>
          <label><span class="field-label">基本工资</span><input class="field" v-model.number="payroll.baseSalary" /></label>
          <label><span class="field-label">出勤天数</span><input class="field" v-model.number="payroll.attendanceDays" /></label>
          <label><span class="field-label">加班分钟</span><input class="field" v-model.number="payroll.overtimeMinutes" /></label>
          <label><span class="field-label">提成</span><input class="field" v-model.number="payroll.commissionAmount" /></label>
          <label><span class="field-label">扣款</span><input class="field" v-model.number="payroll.deductionAmount" /></label>
        </div>
        <div class="filter-row">
          <button class="btn btn-primary" :disabled="loading" @click="exec(() => createPayroll(payroll), '工资单已生成')">生成工资单</button>
          <input class="field" style="width:120px" v-model="payrollId" placeholder="工资单ID" />
          <button class="btn btn-ghost" @click="exec(() => payPayroll(payrollId), '已发放')">发放工资</button>
        </div>
        <h4>排班冲突校验（人事排班）</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model.number="scheduleCheckForm.employeeId" placeholder="员工ID" />
          <input class="field" style="width:160px" v-model="scheduleCheckForm.workDate" />
          <button class="btn btn-ghost" @click="exec(() => checkScheduleConflict(scheduleCheckForm.employeeId, scheduleCheckForm.workDate), '校验完成')">校验冲突</button>
        </div>
        <p class="muted">提示：员工薪酬与排班校验均已接后端真实接口。</p>
      </div>
    </section>

    <!-- ART -->
    <section v-if="tab === 'art'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">商品分级、图册与会员价</div></div>
      <div class="panel-body">
        <h4>分级标准</h4>
        <div class="form-grid">
          <label><span class="field-label">分类ID</span><input class="field" v-model.number="grade.categoryId" /></label>
          <label><span class="field-label">等级编码</span><input class="field" v-model="grade.gradeCode" /></label>
          <label><span class="field-label">等级名称</span><input class="field" v-model="grade.gradeName" /></label>
          <label><span class="field-label">单果重下限</span><input class="field" v-model.number="grade.minWeight" /></label>
          <label><span class="field-label">单果重上限</span><input class="field" v-model.number="grade.maxWeight" /></label>
          <label><span class="field-label">糖度下限</span><input class="field" v-model.number="grade.minSugar" /></label>
          <label><span class="field-label">糖度上限</span><input class="field" v-model.number="grade.maxSugar" /></label>
          <label><span class="field-label">外观合格率</span><input class="field" v-model.number="grade.appearancePassRate" /></label>
          <label><span class="field-label">等级价系数</span><input class="field" v-model.number="grade.priceFactor" /></label>
        </div>
        <div class="filter-row">
          <button class="btn btn-primary" @click="exec(() => saveGradeStandard(grade), '分级标准已保存')">保存分级标准</button>
          <button class="btn btn-ghost" @click="exec(() => listGradeStandardAdmin(grade.categoryId), '查询完成')">查询分级标准</button>
        </div>
        <h4>商品图册</h4>
        <div class="form-grid">
          <label><span class="field-label">商品ID</span><input class="field" v-model.number="imageForm.productId" /></label>
          <label><span class="field-label">图片地址</span><input class="field" v-model="imageForm.imageUrl" /></label>
          <label><span class="field-label">类型(1主图/2详情/3图册)</span><input class="field" v-model.number="imageForm.imageType" /></label>
        </div>
        <div class="filter-row">
          <button class="btn btn-primary" @click="exec(() => saveProductImage(imageForm), '图片已保存')">新增图片</button>
          <button class="btn btn-ghost" @click="exec(async () => { imageList = listOf(await listProductImages(imageForm.productId)); return imageList }, '查询完成')">查询图片</button>
        </div>
        <h4>会员价计算</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model.number="memberCalcForm.skuId" placeholder="SKU ID" />
          <input class="field" style="width:120px" v-model.number="memberCalcForm.memberId" placeholder="会员ID" />
          <input class="field" style="width:100px" v-model.number="memberCalcForm.qty" placeholder="数量" />
          <button class="btn btn-ghost" @click="exec(() => calcMemberPrice(memberCalcForm), '计算完成')">计算会员价</button>
        </div>
      </div>
    </section>

    <!-- PUR -->
    <section v-if="tab === 'pur'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">供应商评分、补货因子与预约窗口</div></div>
      <div class="panel-body">
        <h4>供应商周期评分</h4>
        <div class="filter-row">
          <input class="field" style="width:140px" v-model="scoreQuery.supplierId" placeholder="供应商ID（可空）" />
          <input class="field" style="width:120px" v-model="scoreQuery.period" />
          <button class="btn btn-ghost" @click="exec(() => listSupplierScores(scoreQuery), '查询完成')">查询评分</button>
          <button class="btn btn-primary" @click="exec(() => refreshSupplierScores(scoreQuery.period), '评分已重算')">重算评分</button>
        </div>
        <h4>补货建议（含天气/活动 mock 因子）</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model.number="replenishForm.storeId" placeholder="门店ID" />
          <button class="btn btn-ghost" @click="exec(() => replenishSuggestionsExt(replenishForm.storeId), '查询完成')">查询补货建议</button>
        </div>
        <h4>到货预约窗口</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model.number="windowForm.storeId" placeholder="门店ID" />
          <input class="field" style="width:150px" v-model="windowForm.arriveDate" />
          <input class="field" style="width:150px" v-model="windowForm.timeWindow" />
          <button class="btn btn-ghost" @click="exec(() => deliveryWindowCheck(windowForm), '校验完成')">校验窗口容量</button>
        </div>
      </div>
    </section>

    <!-- STK -->
    <section v-if="tab === 'stk'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">盘点调账与转制果切</div></div>
      <div class="panel-body">
        <h4>盘点单确认与差异调账</h4>
        <div class="filter-row">
          <input class="field" style="width:140px" v-model="stocktakeId" placeholder="盘点单ID" />
          <button class="btn btn-ghost" @click="exec(() => confirmStocktake(stocktakeId), '盘点已确认')">确认盘点</button>
          <button class="btn btn-primary" @click="exec(() => adjustStocktake(stocktakeId), '调账完成')">差异调账</button>
        </div>
        <h4>转制果切</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model.number="reprocessForm.recipeId" placeholder="配方ID" />
          <input class="field" style="width:120px" v-model.number="reprocessForm.batchId" placeholder="批次ID" />
          <input class="field" style="width:100px" v-model.number="reprocessForm.portions" placeholder="份数" />
          <button class="btn btn-primary" @click="exec(() => reprocessWaste(reprocessForm), '转制扣料完成')">转制扣料</button>
        </div>
      </div>
    </section>

    <!-- STORE -->
    <section v-if="tab === 'store'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">离线收银、售后代理、排班校验与小票</div></div>
      <div class="panel-body">
        <h4>离线交易登记</h4>
        <div class="form-grid">
          <label><span class="field-label">交易号</span><input class="field" v-model="offlineForm.tradeNo" /></label>
          <label><span class="field-label">门店ID</span><input class="field" v-model.number="offlineForm.storeId" /></label>
          <label><span class="field-label">金额</span><input class="field" v-model.number="offlineForm.amount" /></label>
          <label><span class="field-label">支付方式</span><input class="field" v-model="offlineForm.paymentMethod" /></label>
        </div>
        <div class="filter-row">
          <button class="btn btn-primary" @click="exec(() => createOfflineTrade(offlineForm), '离线交易已登记')">登记</button>
          <button class="btn btn-ghost" @click="exec(() => syncOfflineTrades(), '补传完成')">批量补传</button>
          <button class="btn btn-ghost" @click="exec(() => listOfflineTrades(storeIdQuery.storeId), '查询完成')">查询离线交易</button>
        </div>
        <h4>店内退换货代理</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model.number="afterSaleForm.orderId" placeholder="订单ID" />
          <input class="field" style="width:110px" v-model.number="afterSaleForm.memberId" placeholder="会员ID" />
          <input class="field" style="width:110px" v-model.number="afterSaleForm.storeId" placeholder="门店ID" />
          <input class="field" style="width:160px" v-model="afterSaleForm.reason" placeholder="原因" />
          <button class="btn btn-primary" @click="exec(() => proxyAfterSale(afterSaleForm), '售后工单已创建')">受理退换货</button>
        </div>
        <h4>排班校验与小票</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model.number="shiftCheckForm.employeeId" placeholder="员工ID" />
          <input class="field" style="width:150px" v-model="shiftCheckForm.workDate" />
          <button class="btn btn-ghost" @click="exec(() => checkScheduleConflict(shiftCheckForm.employeeId, shiftCheckForm.workDate), '校验完成')">校验排班</button>
          <input class="field" style="width:160px" v-model="printForm.tradeNo" placeholder="交易号" />
          <input class="field" style="width:100px" v-model.number="printForm.amount" />
          <button class="btn btn-ghost" @click="exec(() => printReceipt(printForm), '小票已生成')">打印小票(mock)</button>
        </div>
      </div>
    </section>

    <!-- OMP -->
    <section v-if="tab === 'omp'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">购物车、投放位与平台拉单</div></div>
      <div class="panel-body">
        <h4>购物车</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model.number="cartQuery.memberId" placeholder="会员ID" />
          <input class="field" style="width:110px" v-model.number="cartQuery.storeId" placeholder="门店ID" />
          <button class="btn btn-ghost" @click="exec(() => getCart(cartQuery.memberId, cartQuery.storeId), '查询完成')">查询购物车</button>
          <input class="field" style="width:100px" v-model.number="cartForm.skuId" placeholder="SKU" />
          <input class="field" style="width:90px" v-model.number="cartForm.qty" placeholder="数量" />
          <button class="btn btn-primary" @click="exec(() => addCartItem(cartForm), '已加入购物车')">加入购物车</button>
          <input class="field" style="width:110px" v-model="cartItemId" placeholder="条目ID" />
          <button class="btn btn-ghost" @click="exec(() => updateCartItem(cartItemId, 2), '已修改')">改数量</button>
          <button class="btn btn-ghost" @click="exec(() => deleteCartItem(cartItemId), '已删除')">删除条目</button>
        </div>
        <h4>渠道投放位</h4>
        <div class="form-grid">
          <label><span class="field-label">编码</span><input class="field" v-model="slotForm.slotCode" /></label>
          <label><span class="field-label">名称</span><input class="field" v-model="slotForm.slotName" /></label>
          <label><span class="field-label">类型</span><input class="field" v-model.number="slotForm.slotType" /></label>
          <label><span class="field-label">门店(0全部)</span><input class="field" v-model.number="slotForm.storeId" /></label>
          <label><span class="field-label">SKU</span><input class="field" v-model.number="slotForm.skuId" /></label>
        </div>
        <div class="filter-row">
          <button class="btn btn-primary" @click="exec(() => saveCampaignSlot(slotForm), '投放位已保存')">保存投放位</button>
          <button class="btn btn-ghost" @click="exec(() => listCampaignSlots(), '查询完成')">查询投放位</button>
        </div>
        <h4>平台拉单（mock）</h4>
        <div class="filter-row">
          <input class="field" style="width:120px" v-model="platformId" placeholder="平台ID" />
          <button class="btn btn-ghost" @click="exec(() => mockPlatformPull(platformId), 'Mock 拉单成功')">Mock 拉单</button>
        </div>
      </div>
    </section>

    <!-- OMS -->
    <section v-if="tab === 'oms'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">退货回收、责任判定、履约路由与评价聚合</div></div>
      <div class="panel-body">
        <h4>退货收货与复检</h4>
        <div class="filter-row">
          <input class="field" style="width:160px" v-model="returnForm.ticketNo" placeholder="售后工单号" />
          <input class="field" style="width:100px" v-model.number="returnForm.orderId" placeholder="订单ID" />
          <input class="field" style="width:100px" v-model.number="returnForm.skuId" placeholder="SKU" />
          <input class="field" style="width:100px" v-model.number="returnForm.returnQty" placeholder="数量" />
          <button class="btn btn-primary" @click="exec(() => createReturnReceipt(returnForm), '退货收货单已创建')">创建退货单</button>
          <button class="btn btn-ghost" @click="exec(() => listReturnReceipts(returnForm.ticketNo), '查询完成')">查询退货单</button>
        </div>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model="inspectForm.receiptId" placeholder="收货单ID" />
          <input class="field" style="width:100px" v-model.number="inspectForm.inspectResult" placeholder="1合格/2不合格" />
          <button class="btn btn-ghost" @click="exec(() => inspectReturnReceipt(inspectForm.receiptId, inspectForm), '复检完成')">复检</button>
        </div>
        <h4>客诉责任判定</h4>
        <div class="filter-row">
          <input class="field" style="width:170px" v-model="liabilityForm.ticketNo" placeholder="工单号" />
          <select class="field" style="width:150px" v-model="liabilityForm.responsibility">
            <option value="SUPPLIER">供应商</option><option value="WAREHOUSE">仓库</option><option value="DELIVERY">配送</option><option value="MEMBER">顾客</option>
          </select>
          <button class="btn btn-primary" @click="exec(() => decideLiability(liabilityForm.ticketNo, liabilityForm), '责任判定完成')">判定责任</button>
        </div>
        <h4>履约路由与评价</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model.number="policyForm.storeId" placeholder="门店ID" />
          <input class="field" style="width:110px" v-model.number="policyForm.warehouseId" placeholder="仓ID" />
          <button class="btn btn-primary" @click="exec(() => saveFulfillmentPolicy(policyForm), '策略已保存')">保存路由策略</button>
          <button class="btn btn-ghost" @click="exec(() => listFulfillmentPolicies(), '查询完成')">查询策略</button>
          <input class="field" style="width:180px" v-model="routeOrderNo" placeholder="订单号" />
          <button class="btn btn-ghost" @click="exec(() => routeOrder(routeOrderNo), '路由计算完成')">订单路由</button>
          <button class="btn btn-ghost" @click="exec(() => orderReviewStats(1), '查询完成')">评价统计</button>
        </div>
      </div>
    </section>

    <!-- CRM -->
    <section v-if="tab === 'crm'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">团购分佣与成长值</div></div>
      <div class="panel-body">
        <h4>社群团购</h4>
        <div class="filter-row">
          <input class="field" style="width:100px" v-model.number="groupForm.skuId" placeholder="SKU" />
          <input class="field" style="width:100px" v-model.number="groupForm.leaderMemberId" placeholder="团长ID" />
          <input class="field" style="width:100px" v-model.number="groupForm.targetQty" placeholder="目标件数" />
          <input class="field" style="width:110px" v-model.number="groupForm.groupPrice" placeholder="团购价" />
          <button class="btn btn-primary" @click="exec(() => createGroupBuy(groupForm), '开团成功')">开团</button>
          <button class="btn btn-ghost" @click="exec(() => listGroupBuys({ storeId: 1 }), '查询完成')">查询团购</button>
        </div>
        <div class="filter-row">
          <input class="field" style="width:100px" v-model="joinForm.groupId" placeholder="团购ID" />
          <input class="field" style="width:100px" v-model.number="joinForm.memberId" placeholder="会员ID" />
          <input class="field" style="width:90px" v-model.number="joinForm.qty" placeholder="件数" />
          <button class="btn btn-ghost" @click="exec(() => joinGroupBuy(joinForm.groupId, joinForm), '参团成功')">参团</button>
          <button class="btn btn-ghost" @click="exec(() => completeGroupBuy(joinForm.groupId), '成团完成')">强制成团</button>
          <input class="field" style="width:100px" v-model="commissionGroupId" placeholder="团购ID" />
          <button class="btn btn-ghost" @click="exec(() => listGroupCommissions(commissionGroupId), '查询完成')">佣金明细</button>
        </div>
        <h4>成长值与评级</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model="growthMemberId" placeholder="会员ID" />
          <button class="btn btn-ghost" @click="exec(() => listGrowthRecords(growthMemberId), '查询完成')">成长值流水</button>
          <input class="field" style="width:100px" v-model.number="growthForm.changeValue" placeholder="变动值" />
          <input class="field" style="width:150px" v-model="growthForm.reason" placeholder="原因" />
          <button class="btn btn-primary" @click="exec(() => addGrowthRecord(growthForm), '成长值已调整')">调整成长值</button>
          <input class="field" style="width:110px" v-model="relevelMemberId" placeholder="会员ID" />
          <button class="btn btn-ghost" @click="exec(() => relevelMember(relevelMemberId), '评级完成')">周期评级</button>
        </div>
        <h4>触达预算审批</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model="budgetForm.taskId" placeholder="触达任务ID" />
          <input class="field" style="width:110px" v-model.number="budgetForm.amount" placeholder="预算金额" />
          <button class="btn btn-primary" @click="exec(() => requestBudgetApproval(budgetForm.taskId, budgetForm), '审批已提交')">提交预算审批</button>
        </div>
      </div>
    </section>

    <!-- FIN -->
    <section v-if="tab === 'fin'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">报表导出、发票/支付 mock 与成本审批</div></div>
      <div class="panel-body">
        <h4>经营报表导出</h4>
        <div class="filter-row">
          <input class="field" style="width:140px" v-model="exportForm.from" />
          <input class="field" style="width:140px" v-model="exportForm.to" />
          <input class="field" style="width:100px" v-model.number="exportForm.storeId" placeholder="门店ID" />
          <button class="btn btn-primary" @click="exec(() => exportReportCsv(exportForm), '报表已下载')">导出 CSV</button>
        </div>
        <h4>发票 Mock 开具</h4>
        <div class="filter-row">
          <input class="field" style="width:110px" v-model="invoiceId" placeholder="发票ID" />
          <button class="btn btn-ghost" @click="exec(() => mockIssueInvoice(invoiceId), 'Mock 开票成功')">Mock 开票</button>
        </div>
        <h4>支付 Mock 预下单</h4>
        <div class="filter-row">
          <select class="field" style="width:140px" v-model="prepayForm.channel">
            <option value="WECHAT">微信支付</option><option value="ALIPAY">支付宝</option><option value="UNIONPAY">银联</option>
          </select>
          <input class="field" style="width:100px" v-model.number="prepayForm.amount" />
          <button class="btn btn-ghost" @click="exec(() => mockPrepay(prepayForm), 'Mock 预下单成功')">Mock 预下单</button>
        </div>
        <h4>成本审批校验</h4>
        <div class="filter-row">
          <input class="field" style="width:100px" v-model.number="costForm.skuId" placeholder="SKU" />
          <input class="field" style="width:110px" v-model.number="costForm.newCost" placeholder="新成本" />
          <input class="field" style="width:100px" v-model.number="costForm.storeId" placeholder="门店ID" />
          <button class="btn btn-ghost" @click="exec(() => costApprovalCheck(costForm), '校验完成')">审批校验</button>
        </div>
      </div>
    </section>

    <section class="panel ops-panel" style="margin-top:12px">
      <div class="panel-head"><div class="panel-title">接口返回结果</div></div>
      <div class="panel-body"><pre style="white-space:pre-wrap;max-height:360px;overflow:auto">{{ result || '执行操作后在此展示 JSON 结果' }}</pre></div>
    </section>
  </section>
</template>