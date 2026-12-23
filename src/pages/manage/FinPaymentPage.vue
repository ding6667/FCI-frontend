<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { paymentsByOrder, paymentByPayNo, paymentsReceived } from '@/api/biz/fin'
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
const PAY_STATUS: Record<number, string> = { 0: '待支付', 1: '支付中', 2: '成功', 3: '失败', 4: '部分退款', 5: '全额退款' }
const PAY_CHANNEL: Record<number, string> = { 1: '现金', 2: '微信', 3: '支付宝', 4: '银联', 5: '平台代收', 6: '会员余额', 7: '离线POS挂账' }
const RECON_STATUS: Record<number, string> = { 0: '待对账', 1: '已平', 2: '差异', 3: '挂账' }

/* 1. 按订单查支付流水 */
const orderId = ref('1')
const payLoading = ref(false)
const payError = ref('')
const payRows = ref<Rec[]>([])
const loadByOrder = async () => {
  if (!orderId.value) { store.showToast('请填写订单 ID', true); return }
  payLoading.value = true
  payError.value = ''
  try {
    payRows.value = listOf(await paymentsByOrder({ orderId: Number(orderId.value) }))
  } catch (e) {
    payRows.value = []
    payError.value = errText(e)
    store.showToast(`支付流水加载失败：${errText(e)}`, true)
  } finally {
    payLoading.value = false
  }
}

/* 2. 按支付流水号查单条 */
const payNo = ref('P20261201001')
const payNoLoading = ref(false)
const payNoError = ref('')
const payDetail = ref<Rec | null>(null)
const loadByPayNo = async () => {
  if (!payNo.value) { store.showToast('请填支付流水号', true); return }
  payNoLoading.value = true
  payNoError.value = ''
  payDetail.value = null
  try {
    payDetail.value = asRecord(await paymentByPayNo(payNo.value.trim()))
  } catch (e) {
    payNoError.value = errText(e)
    store.showToast(`支付流水查询失败：${errText(e)}`, true)
  } finally {
    payNoLoading.value = false
  }
}

/* 3. 日结实收 */
const sumForm = reactive<Rec>({ storeId: String(store.currentStoreId || 1), bizDate: '2026-12-01', channel: '' })
const sumLoading = ref(false)
const sumError = ref('')
const received = ref<number | null>(null)
const loadReceived = async () => {
  if (!sumForm.storeId) { store.showToast('请填写门店 ID', true); return }
  if (!sumForm.bizDate) { store.showToast('请选择营业日期', true); return }
  sumLoading.value = true
  sumError.value = ''
  received.value = null
  try {
    const data = await paymentsReceived({
      storeId: Number(sumForm.storeId),
      bizDate: sumForm.bizDate,
      channel: sumForm.channel !== '' ? Number(sumForm.channel) : undefined,
    })
    received.value = data === null || data === undefined ? 0 : Number(data)
  } catch (e) {
    sumError.value = errText(e)
    store.showToast(`日结实收查询失败：${errText(e)}`, true)
  } finally {
    sumLoading.value = false
  }
}

onMounted(() => { void loadByOrder(); void loadByPayNo(); void loadReceived() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">FIN · PAYMENT</p>
        <h1 class="page-title">收付款流水</h1>
        <p class="page-desc">按订单查支付与退款流水、按支付流水号查单笔、按营业日汇总实收；本页只读，不发起支付。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="loadByOrder(); loadByPayNo(); loadReceived()"><Icon name="i-refresh" />刷新</button>
      </div>
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">按订单查支付与退款流水</div></div>
      <div class="panel-body">
        <div class="filter-row">
          <input class="field" style="width:170px" v-model="orderId" placeholder="订单 ID" @keyup.enter="loadByOrder" />
          <button class="btn btn-primary" @click="loadByOrder">查询订单流水</button>
        </div>
        <div class="table-wrap">
          <table class="data-table dense" style="min-width:1120px">
            <thead>
              <tr><th>支付流水号</th><th>平台流水号</th><th>订单</th><th>渠道</th><th>收款</th><th>退款</th><th>手续费</th><th>到账净额</th><th>支付状态</th><th>对账</th><th>回调时间</th></tr>
            </thead>
            <tbody>
              <tr v-if="payLoading"><td colspan="11"><div class="table-empty">加载中…</div></td></tr>
              <tr v-else-if="payError"><td colspan="11"><div class="table-empty">{{ payError }}</div></td></tr>
              <template v-else-if="payRows.length">
                <tr v-for="row in payRows" :key="str(row.id)">
                  <td><b>{{ str(row.payNo) }}</b></td>
                  <td>{{ str(row.platformTradeNo, '—') }}</td>
                  <td>{{ str(row.orderId) }}</td>
                  <td>{{ PAY_CHANNEL[num(row.payChannel)] ?? num(row.payChannel) }}</td>
                  <td>¥{{ money(row.payAmount) }}</td>
                  <td>¥{{ money(row.refundAmount) }}</td>
                  <td>¥{{ money(row.feeAmount) }}</td>
                  <td>¥{{ money(row.netAmount) }}</td>
                  <td><span class="tag">{{ PAY_STATUS[num(row.payStatus)] ?? num(row.payStatus) }}</span></td>
                  <td>{{ RECON_STATUS[num(row.reconStatus)] ?? num(row.reconStatus) }}</td>
                  <td>{{ str(row.callbackTime, '—') }}</td>
                </tr>
              </template>
              <tr v-else><td colspan="11"><div class="table-empty">该订单暂无支付流水</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section class="panel ops-panel" style="margin-top:14px">
      <div class="panel-head"><div class="panel-title">按支付流水号查询</div></div>
      <div class="panel-body">
        <div class="filter-row">
          <input class="field" style="width:220px" v-model="payNo" placeholder="支付流水号，如 P20261201001" @keyup.enter="loadByPayNo" />
          <button class="btn btn-primary" @click="loadByPayNo">查询单笔</button>
        </div>
        <div v-if="payNoLoading" class="table-empty">加载中…</div>
        <div v-else-if="payNoError" class="table-empty">{{ payNoError }}</div>
        <div v-else-if="payDetail" class="form-grid">
          <div><span class="field-label">支付流水号</span><b>{{ str(payDetail.payNo) }}</b></div>
          <div><span class="field-label">订单 / 门店</span><b>{{ str(payDetail.orderId) }} / {{ str(payDetail.storeId) }}</b></div>
          <div><span class="field-label">渠道</span><b>{{ PAY_CHANNEL[num(payDetail.payChannel)] ?? num(payDetail.payChannel) }}</b></div>
          <div><span class="field-label">收款 / 退款</span><b>¥{{ money(payDetail.payAmount) }} / ¥{{ money(payDetail.refundAmount) }}</b></div>
          <div><span class="field-label">手续费 / 到账净额</span><b>¥{{ money(payDetail.feeAmount) }} / ¥{{ money(payDetail.netAmount) }}</b></div>
          <div><span class="field-label">支付状态</span><b>{{ PAY_STATUS[num(payDetail.payStatus)] ?? num(payDetail.payStatus) }}</b></div>
          <div><span class="field-label">对账状态</span><b>{{ RECON_STATUS[num(payDetail.reconStatus)] ?? num(payDetail.reconStatus) }}</b></div>
          <div><span class="field-label">平台流水号</span><b>{{ str(payDetail.platformTradeNo, '—') }}</b></div>
          <div><span class="field-label">发起 / 回调</span><b>{{ str(payDetail.requestTime, '—') }} / {{ str(payDetail.callbackTime, '—') }}</b></div>
        </div>
        <div v-else class="table-empty">输入支付流水号后查询</div>
      </div>
    </section>

    <section class="panel ops-panel" style="margin-top:14px">
      <div class="panel-head"><div class="panel-title">日结实收合计</div></div>
      <div class="panel-body">
        <div class="filter-row">
          <input class="field" style="width:130px" v-model="sumForm.storeId" placeholder="门店 ID" />
          <input class="field" type="date" style="width:170px" v-model="sumForm.bizDate" />
          <select class="field" style="width:170px" v-model="sumForm.channel">
            <option value="">全部渠道</option>
            <option v-for="(label, k) in PAY_CHANNEL" :key="k" :value="k">{{ label }}</option>
          </select>
          <button class="btn btn-primary" @click="loadReceived">查询实收</button>
        </div>
        <div v-if="sumLoading" class="table-empty">合计中…</div>
        <div v-else-if="sumError" class="table-empty">{{ sumError }}</div>
        <div v-else-if="received !== null" class="stock-stat-grid" style="margin-top:8px">
          <div class="stock-stat green">
            <div><b>¥{{ money(received) }}</b><span>日结实收（已扣退款）· {{ sumForm.bizDate }}</span></div>
          </div>
        </div>
        <div v-else class="table-empty">选择门店与营业日后查询</div>
      </div>
    </section>
  </section>
</template>