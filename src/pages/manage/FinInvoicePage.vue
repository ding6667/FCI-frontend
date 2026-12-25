<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { invoicePage, applyInvoice, issueInvoice, redFlushInvoice, voidInvoice, mockIssueInvoice } from '@/api/biz/fin'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  return []
}
const num = (v: unknown, d = 0) => { const n = Number(v); return Number.isFinite(n) ? n : d }
const str = (v: unknown, d = '') => (v === null || v === undefined || v === '' ? d : String(v))
const money = (v: unknown) => Number(v || 0).toFixed(2)
const errText = (e: unknown) => (e as Error)?.message || '请求失败'

const store = useAppStore()
const ISSUE_STATUS: Record<number, string> = { 0: '申请中', 1: '已开具', 2: '开具失败', 3: '已红冲', 4: '已作废' }
const TITLE_TYPE: Record<number, string> = { 1: '个人', 2: '企业' }
const INVOICE_TYPE: Record<number, string> = { 1: '电子普票', 2: '纸质专票', 3: '电子专票' }
const statusTag = (s: number) => (s === 1 ? 'tag tag-green' : s === 2 ? 'tag tag-amber' : s === 0 ? 'tag' : 'tag tag-soft')

const loading = ref(false)
const error = ref('')
const rows = ref<Rec[]>([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const pages = ref(1)
const filterStatus = ref('')
const filterOrderId = ref('')

const doMockIssue = async (row: Rec) => {
  try {
    await mockIssueInvoice(str(row.id))
    store.showToast('Mock 电子发票开具成功')
    await load()
  } catch (e) { store.showToast(errText(e), true) }
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const data = await invoicePage({
      current: current.value,
      size: size.value,
      issueStatus: filterStatus.value !== '' ? Number(filterStatus.value) : undefined,
      orderId: filterOrderId.value ? Number(filterOrderId.value) : undefined,
    })
    rows.value = listOf(data, 'records')
    const r = asRecord(data)
    total.value = num(r.total, rows.value.length)
    pages.value = Math.max(1, num(r.pages, Math.ceil(total.value / size.value)))
  } catch (e) {
    rows.value = []
    total.value = 0
    pages.value = 1
    error.value = errText(e)
    store.showToast(`发票列表加载失败：${errText(e)}`, true)
  } finally {
    loading.value = false
  }
}
const search = () => { current.value = 1; void load() }
const go = (p: number) => { if (p < 1 || p > pages.value) return; current.value = p; void load() }

/* 申请开票 */
const applyForm = reactive<Rec>({ orderId: '', memberId: 0, titleType: 1, buyerName: '', buyerTaxNo: '', buyerPhone: '', buyerEmail: '', invoiceType: 1, amountWithTax: '', taxRate: 0, itemJson: '', remark: '' })
const applyOpen = ref(false)
const applying = ref(false)
const openApply = () => {
  Object.assign(applyForm, { orderId: '', memberId: 0, titleType: 1, buyerName: '', buyerTaxNo: '', buyerPhone: '', buyerEmail: '', invoiceType: 1, amountWithTax: '', taxRate: 0, itemJson: '', remark: '' })
  applyOpen.value = true
}
const submitApply = async () => {
  if (!applyForm.orderId) { store.showToast('请填写订单 ID', true); return }
  if (!applyForm.buyerName) { store.showToast('请填写购方名称', true); return }
  if (Number(applyForm.titleType) === 2 && !applyForm.buyerTaxNo) { store.showToast('企业抬头需填写购方税号', true); return }
  if (applyForm.amountWithTax === '' || Number(applyForm.amountWithTax) <= 0) { store.showToast('请填写价税合计', true); return }
  applying.value = true
  try {
    await applyInvoice({
      orderId: Number(applyForm.orderId),
      memberId: Number(applyForm.memberId) || 0,
      titleType: Number(applyForm.titleType) || 1,
      buyerName: applyForm.buyerName,
      buyerTaxNo: str(applyForm.buyerTaxNo) || undefined,
      buyerPhone: str(applyForm.buyerPhone) || undefined,
      buyerEmail: str(applyForm.buyerEmail) || undefined,
      invoiceType: Number(applyForm.invoiceType) || 1,
      amountWithTax: Number(applyForm.amountWithTax),
      taxRate: Number(applyForm.taxRate) || 0,
      itemJson: str(applyForm.itemJson) || undefined,
      remark: str(applyForm.remark) || undefined,
    })
    applyOpen.value = false
    store.showToast('开票申请已提交')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    applying.value = false
  }
}

/* 开具回填 */
const issueTarget = ref<Rec | null>(null)
const issueForm = reactive<Rec>({ issueStatus: 1, taxInvoiceNo: '', pdfUrl: '', remark: '' })
const issuing = ref(false)
const openIssue = (row: Rec) => {
  Object.assign(issueForm, { issueStatus: 1, taxInvoiceNo: '', pdfUrl: '', remark: '' })
  issueTarget.value = row
}
const submitIssue = async () => {
  const id = num(issueTarget.value?.id)
  if (!id) return
  issuing.value = true
  try {
    await issueInvoice(id, {
      issueStatus: Number(issueForm.issueStatus) || 1,
      taxInvoiceNo: str(issueForm.taxInvoiceNo) || undefined,
      pdfUrl: str(issueForm.pdfUrl) || undefined,
      remark: str(issueForm.remark) || undefined,
    })
    issueTarget.value = null
    store.showToast('开票结果已回填')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    issuing.value = false
  }
}

/* 红冲 */
const redTarget = ref<Rec | null>(null)
const redForm = reactive<Rec>({ redInvoiceNo: '', reason: '' })
const redding = ref(false)
const openRed = (row: Rec) => {
  Object.assign(redForm, { redInvoiceNo: '', reason: '' })
  redTarget.value = row
}
const submitRed = async () => {
  const id = num(redTarget.value?.id)
  if (!id) return
  if (!redForm.reason) { store.showToast('请填写红冲原因', true); return }
  redding.value = true
  try {
    await redFlushInvoice(id, { redInvoiceNo: str(redForm.redInvoiceNo) || undefined, reason: redForm.reason })
    redTarget.value = null
    store.showToast('发票已红冲')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    redding.value = false
  }
}

/* 作废 */
const voiding = ref(false)
const doVoid = async (row: Rec) => {
  const id = num(row.id)
  if (!id) return
  voiding.value = true
  try {
    await voidInvoice(id)
    store.showToast('发票已作废')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    voiding.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">FIN · INVOICE</p>
        <h1 class="page-title">发票管理</h1>
        <p class="page-desc">电子发票申请、开具回填、红冲与作废；企业抬头需校验税号，状态以后端为准。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
        <button v-if="store.can('fin:invoice:manage')" class="btn btn-primary" @click="openApply">申请开票</button>
      </div>
    </div>

    <div class="filter-row">
      <select class="field" style="width:150px" v-model="filterStatus" @change="search">
        <option value="">全部状态</option>
        <option v-for="(label, k) in ISSUE_STATUS" :key="k" :value="k">{{ label }}</option>
      </select>
      <input class="field" style="width:150px" v-model="filterOrderId" placeholder="订单 ID" @keyup.enter="search" />
      <button class="btn btn-ghost" @click="search">查询</button>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">发票列表</div></div>
      <div class="panel-body">
        <div class="table-wrap">
          <table class="data-table dense" style="min-width:1080px">
            <thead>
              <tr><th>申请单号</th><th>税务发票号</th><th>订单</th><th>抬头</th><th>购方</th><th>种类</th><th>价税合计</th><th>税额</th><th>状态</th><th style="text-align:right">操作</th></tr>
            </thead>
            <tbody>
              <tr v-if="loading"><td colspan="10"><div class="table-empty">加载中…</div></td></tr>
              <tr v-else-if="error"><td colspan="10"><div class="table-empty">{{ error }}</div></td></tr>
              <template v-else-if="rows.length">
                <tr v-for="row in rows" :key="str(row.id)">
                  <td><b>{{ str(row.invoiceNo) }}</b></td>
                  <td>{{ str(row.taxInvoiceNo, '—') }}</td>
                  <td>{{ str(row.orderId) }}</td>
                  <td>{{ TITLE_TYPE[num(row.titleType)] ?? '—' }}</td>
                  <td>{{ str(row.buyerName, '—') }}<span v-if="row.buyerTaxNo" class="sub">{{ str(row.buyerTaxNo) }}</span></td>
                  <td>{{ INVOICE_TYPE[num(row.invoiceType)] ?? '—' }}</td>
                  <td>¥{{ money(row.amountWithTax) }}</td>
                  <td>¥{{ money(row.taxAmount) }}</td>
                  <td><span :class="statusTag(num(row.issueStatus))">{{ ISSUE_STATUS[num(row.issueStatus)] ?? num(row.issueStatus) }}</span></td>
                  <td>
                    <div class="row-actions">
                      <button v-if="store.can('fin:invoice:manage') && num(row.issueStatus) === 0" class="action-link" @click="openIssue(row)">开具回填</button>
                      <button v-if="store.can('fin:invoice:manage') && num(row.issueStatus) === 0" class="action-link" @click="doMockIssue(row)">Mock开票</button>
                      <button v-if="store.can('fin:invoice:manage') && num(row.issueStatus) === 1" class="action-link" @click="openRed(row)">红冲</button>
                      <button v-if="store.can('fin:invoice:manage') && (num(row.issueStatus) === 0 || num(row.issueStatus) === 2)" class="action-link red" :disabled="voiding" @click="doVoid(row)">作废</button>
                      <span v-if="num(row.issueStatus) === 3 || num(row.issueStatus) === 4" class="sub">—</span>
                    </div>
                  </td>
                </tr>
              </template>
              <tr v-else><td colspan="10"><div class="table-empty">暂无发票</div></td></tr>
            </tbody>
          </table>
        </div>
        <div class="table-foot">
          <span>共 {{ total }} 条 · 第 {{ current }} / {{ pages }} 页</span>
          <span>
            <button class="btn btn-ghost btn-sm" :disabled="current <= 1" @click="go(current - 1)">上一页</button>
            <button class="btn btn-ghost btn-sm" style="margin-left:8px" :disabled="current >= pages" @click="go(current + 1)">下一页</button>
          </span>
        </div>
      </div>
    </section>

    <ModalShell v-if="applyOpen" :on-close="() => (applyOpen = false)" width="min(640px,100%)">
      <ModalHead kicker="INVOICE · APPLY" title="申请开票" sub="企业抬头须填写购方税号；价税合计以后端订单实付为准（当前仅前端校验）。" :on-close="() => (applyOpen = false)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">订单 ID *</span><input class="field" v-model="applyForm.orderId" placeholder="1" /></label>
          <label><span class="field-label">会员 ID</span><input class="field" v-model="applyForm.memberId" placeholder="0" /></label>
          <label><span class="field-label">抬头类型</span>
            <select class="field" v-model.number="applyForm.titleType"><option :value="1">个人</option><option :value="2">企业</option></select>
          </label>
          <label><span class="field-label">发票种类</span>
            <select class="field" v-model.number="applyForm.invoiceType"><option :value="1">电子普票</option><option :value="2">纸质专票</option><option :value="3">电子专票</option></select>
          </label>
          <label><span class="field-label">购方名称 *</span><input class="field" v-model="applyForm.buyerName" placeholder="张三 / 企业全称" /></label>
          <label><span class="field-label">购方税号</span><input class="field" v-model="applyForm.buyerTaxNo" placeholder="企业抬头必填" /></label>
          <label><span class="field-label">购方手机</span><input class="field" v-model="applyForm.buyerPhone" /></label>
          <label><span class="field-label">接收邮箱</span><input class="field" v-model="applyForm.buyerEmail" /></label>
          <label><span class="field-label">价税合计 *</span><input class="field" type="number" step="0.01" v-model.number="applyForm.amountWithTax" placeholder="19.80" /></label>
          <label><span class="field-label">税率</span><input class="field" type="number" step="0.0001" v-model.number="applyForm.taxRate" /></label>
        </div>
        <label style="display:block;margin-top:10px"><span class="field-label">开票行明细 JSON</span><textarea class="field" rows="2" v-model="applyForm.itemJson" placeholder='[{"name":"红富士苹果","qty":2,"amount":19.80}]'></textarea></label>
        <label style="display:block;margin-top:10px"><span class="field-label">备注</span><input class="field" v-model="applyForm.remark" /></label>
      </div>
      <ModalFoot note="申请成功后状态为“申请中”">
        <button class="btn btn-ghost" :disabled="applying" @click="applyOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="applying" @click="submitApply">{{ applying ? '提交中…' : '提交申请' }}</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="issueTarget" :on-close="() => (issueTarget = null)" width="min(520px,100%)">
      <ModalHead kicker="INVOICE · ISSUE" :title="`开具回填 · ${str(issueTarget.invoiceNo)}`" sub="回填开票结果：1-已开具 / 2-开具失败。" :on-close="() => (issueTarget = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">开票状态</span>
            <select class="field" v-model.number="issueForm.issueStatus"><option :value="1">已开具</option><option :value="2">开具失败</option></select>
          </label>
          <label><span class="field-label">税务发票号码</span><input class="field" v-model="issueForm.taxInvoiceNo" placeholder="044031900011" /></label>
          <label><span class="field-label">发票文件地址</span><input class="field" v-model="issueForm.pdfUrl" placeholder="https://…/invoice.pdf" /></label>
          <label><span class="field-label">备注</span><input class="field" v-model="issueForm.remark" /></label>
        </div>
      </div>
      <ModalFoot note="回填后不可再次开具">
        <button class="btn btn-ghost" :disabled="issuing" @click="issueTarget = null">取消</button>
        <button class="btn btn-primary" :disabled="issuing" @click="submitIssue">{{ issuing ? '提交中…' : '确认回填' }}</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="redTarget" :on-close="() => (redTarget = null)" width="min(520px,100%)">
      <ModalHead kicker="INVOICE · RED FLUSH" :title="`红冲 · ${str(redTarget.invoiceNo)}`" sub="仅已开具发票可红冲，红冲原因必填。" :on-close="() => (redTarget = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">红字发票号码</span><input class="field" v-model="redForm.redInvoiceNo" placeholder="044031900022" /></label>
          <label><span class="field-label">红冲原因 *</span><input class="field" v-model="redForm.reason" placeholder="整单退货" /></label>
        </div>
      </div>
      <ModalFoot note="红冲后状态变为“已红冲”">
        <button class="btn btn-ghost" :disabled="redding" @click="redTarget = null">取消</button>
        <button class="btn btn-danger" :disabled="redding" @click="submitRed">{{ redding ? '提交中…' : '确认红冲' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>