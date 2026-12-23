<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { reconPage, importRecon, autoMatchRecon, matchRecon, markDiffRecon, creditUsed } from '@/api/biz/fin'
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
const MATCH_STATUS: Record<number, string> = { 0: '待匹配', 1: '已匹配', 2: '平台单边', 3: '系统单边', 4: '金额不符', 5: '挂账' }
const CHANNELS = ['WECHAT', 'ALIPAY', 'MEITUAN', 'ELEME', 'DOUYIN', 'CASH']
const DIFF_TYPE: Record<number, string> = { 2: '平台单边', 3: '系统单边', 4: '金额不符', 5: '挂账' }
const statusTag = (s: number) => (s === 1 ? 'tag tag-green' : s === 0 ? 'tag' : s === 2 || s === 4 ? 'tag tag-amber' : 'tag tag-soft')

/* 列表 */
const loading = ref(false)
const error = ref('')
const rows = ref<Rec[]>([])
const current = ref(1)
const size = ref(10)
const total = ref(0)
const pages = ref(1)
const filterDate = ref('2026-12-01')
const filterChannel = ref('WECHAT')
const filterStatus = ref('')
const filterOrderNo = ref('')

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    const data = await reconPage({
      current: current.value,
      size: size.value,
      reconDate: filterDate.value || undefined,
      channel: filterChannel.value || undefined,
      matchStatus: filterStatus.value !== '' ? Number(filterStatus.value) : undefined,
      orderNo: filterOrderNo.value || undefined,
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
    store.showToast(`对账明细加载失败：${errText(e)}`, true)
  } finally {
    loading.value = false
  }
}
const search = () => { current.value = 1; void load() }
const go = (p: number) => { if (p < 1 || p > pages.value) return; current.value = p; void load() }

/* 自动匹配 */
const autoLoading = ref(false)
const summary = ref<Rec | null>(null)
const runAutoMatch = async () => {
  autoLoading.value = true
  try {
    summary.value = asRecord(await autoMatchRecon({ reconDate: filterDate.value || '2026-12-01', channel: filterChannel.value || 'WECHAT' }))
    store.showToast('已执行批量自动匹配')
    await load()
  } catch (e) {
    store.showToast(`自动匹配失败：${errText(e)}`, true)
  } finally {
    autoLoading.value = false
  }
}

/* 挂账额度 */
const credit = ref<Rec | null>(null)
const loadCredit = async () => {
  try {
    credit.value = asRecord(await creditUsed({ channel: filterChannel.value || 'WECHAT' }))
  } catch (e) {
    store.showToast(`挂账额度查询失败：${errText(e)}`, true)
  }
}

/* 单笔匹配 */
const matchingId = ref(0)
const doMatch = async (row: Rec) => {
  const id = num(row.id)
  if (!id) return
  matchingId.value = id
  try {
    const res = asRecord(await matchRecon(id))
    store.showToast(res.matched ? `匹配成功${res.matchMethod ? '（' + str(res.matchMethod) + '）' : ''}` : '未匹配到系统单')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    matchingId.value = 0
  }
}

/* 差异处置 */
const diffTarget = ref<Rec | null>(null)
const diffForm = reactive<Rec>({ diffType: 2, remark: '' })
const diffSaving = ref(false)
const openDiff = (row: Rec) => {
  Object.assign(diffForm, { diffType: 2, remark: '' })
  diffTarget.value = row
}
const submitDiff = async () => {
  const id = num(diffTarget.value?.id)
  if (!id) return
  if (!diffForm.remark) { store.showToast('请填写处置说明', true); return }
  diffSaving.value = true
  try {
    await markDiffRecon(id, { diffType: Number(diffForm.diffType) || 2, remark: diffForm.remark })
    diffTarget.value = null
    store.showToast('差异已处置')
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    diffSaving.value = false
  }
}

/* 导入账单 */
const importOpen = ref(false)
const importing = ref(false)
const importForm = reactive<Rec>({
  reconDate: '2026-12-01',
  channel: 'WECHAT',
  linesText: JSON.stringify([
    { platformTradeNo: '4200001234202612010001', orderNo: 'P20261201001', amount: 19.8, fee: 0, tradeTime: '2026-12-01 10:00:00', storeId: 1, platformId: 1 },
  ], null, 2),
})
const openImport = () => { importOpen.value = true }
const submitImport = async () => {
  if (!importForm.reconDate || !importForm.channel) { store.showToast('请填写对账日期与渠道', true); return }
  let lines: unknown
  try {
    lines = JSON.parse(str(importForm.linesText) || '[]')
    if (!Array.isArray(lines) || !lines.length) { store.showToast('账单行不能为空', true); return }
  } catch {
    store.showToast('账单行 JSON 格式有误', true)
    return
  }
  importing.value = true
  try {
    const count = await importRecon({ reconDate: importForm.reconDate, channel: importForm.channel, lines })
    importOpen.value = false
    store.showToast(`已导入 ${Number(count) || 0} 行账单`)
    await load()
  } catch (e) {
    store.showToast(errText(e), true)
  } finally {
    importing.value = false
  }
}

onMounted(() => { void load(); void loadCredit() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">FIN · RECONCILIATION</p>
        <h1 class="page-title">平台对账</h1>
        <p class="page-desc">导入平台账单、批量/单笔匹配、差异处置与挂账额度监控；匹配与差异以后端流水为准。</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-ghost" @click="load"><Icon name="i-refresh" />刷新</button>
        <button v-if="store.can('fin:recon:manage')" class="btn btn-ghost" :disabled="autoLoading" @click="runAutoMatch">{{ autoLoading ? '匹配中…' : '自动匹配' }}</button>
        <button v-if="store.can('fin:recon:manage')" class="btn btn-primary" @click="openImport">导入账单</button>
      </div>
    </div>

    <div class="filter-row">
      <input class="field" type="date" style="width:160px" v-model="filterDate" />
      <select class="field" style="width:150px" v-model="filterChannel">
        <option v-for="c in CHANNELS" :key="c" :value="c">{{ c }}</option>
      </select>
      <select class="field" style="width:150px" v-model="filterStatus" @change="search">
        <option value="">全部状态</option>
        <option v-for="(label, k) in MATCH_STATUS" :key="k" :value="k">{{ label }}</option>
      </select>
      <input class="field" style="width:170px" v-model="filterOrderNo" placeholder="订单号" @keyup.enter="search" />
      <button class="btn btn-ghost" @click="search">查询</button>
    </div>

    <div v-if="summary" class="stock-stat-grid" style="margin-bottom:14px">
      <div class="stock-stat"><div><b>{{ num(summary.total) }}</b><span>总行数</span></div></div>
      <div class="stock-stat green"><div><b>{{ num(summary.matched) }}</b><span>已匹配</span></div></div>
      <div class="stock-stat warn"><div><b>{{ num(summary.platformOnly) }} / {{ num(summary.systemOnly) }}</b><span>平台单边 / 系统单边</span></div></div>
      <div class="stock-stat warn"><div><b>{{ num(summary.amountDiff) }}</b><span>金额不符 · 池滞留 {{ num(summary.pendingPoolCount) }}</span></div></div>
    </div>

    <div v-if="credit" class="notice soft" style="margin-bottom:14px">
      渠道 {{ str(credit.channel) }} 近 {{ num(credit.windowDays) }} 日未到账累计 ¥{{ money(credit.usedAmount) }}
    </div>

    <section class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">对账明细</div></div>
      <div class="panel-body">
        <div class="table-wrap">
          <table class="data-table dense" style="min-width:1180px">
            <thead>
              <tr><th>对账单号</th><th>日期</th><th>渠道</th><th>订单号</th><th>平台流水号</th><th>平台金额</th><th>系统金额</th><th>差异</th><th>状态</th><th>匹配方式</th><th style="text-align:right">操作</th></tr>
            </thead>
            <tbody>
              <tr v-if="loading"><td colspan="11"><div class="table-empty">加载中…</div></td></tr>
              <tr v-else-if="error"><td colspan="11"><div class="table-empty">{{ error }}</div></td></tr>
              <template v-else-if="rows.length">
                <tr v-for="row in rows" :key="str(row.id)">
                  <td><b>{{ str(row.reconNo) }}</b></td>
                  <td>{{ str(row.reconDate) }}</td>
                  <td>{{ str(row.channel) }}</td>
                  <td>{{ str(row.orderNo, '—') }}</td>
                  <td>{{ str(row.platformTradeNo, '—') }}</td>
                  <td>¥{{ money(row.platformAmount) }}</td>
                  <td>¥{{ money(row.systemAmount) }}</td>
                  <td>¥{{ money(row.diffAmount) }}</td>
                  <td><span :class="statusTag(num(row.matchStatus))">{{ MATCH_STATUS[num(row.matchStatus)] ?? num(row.matchStatus) }}</span></td>
                  <td>{{ str(row.matchMethod, '—') }}</td>
                  <td>
                    <div class="row-actions">
                      <button v-if="store.can('fin:recon:manage') && num(row.matchStatus) !== 1" class="action-link" :disabled="matchingId === num(row.id)" @click="doMatch(row)">单笔匹配</button>
                      <button v-if="store.can('fin:recon:manage')" class="action-link red" @click="openDiff(row)">差异处置</button>
                    </div>
                  </td>
                </tr>
              </template>
              <tr v-else><td colspan="11"><div class="table-empty">该条件下暂无对账明细</div></td></tr>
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

    <ModalShell v-if="importOpen" :on-close="() => (importOpen = false)" width="min(680px,100%)">
      <ModalHead kicker="RECON · IMPORT" title="导入平台账单" sub="同日同渠道行级幂等；账单行需为 JSON 数组，platformTradeNo 用于与支付流水匹配。" :on-close="() => (importOpen = false)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">对账日期 *</span><input class="field" type="date" v-model="importForm.reconDate" /></label>
          <label><span class="field-label">渠道 *</span>
            <select class="field" v-model="importForm.channel"><option v-for="c in CHANNELS" :key="c" :value="c">{{ c }}</option></select>
          </label>
        </div>
        <label style="display:block;margin-top:10px"><span class="field-label">账单行（JSON 数组）*</span>
          <textarea class="field" rows="8" v-model="importForm.linesText" spellcheck="false"></textarea>
        </label>
      </div>
      <ModalFoot note="导入后可执行自动匹配">
        <button class="btn btn-ghost" :disabled="importing" @click="importOpen = false">取消</button>
        <button class="btn btn-primary" :disabled="importing" @click="submitImport">{{ importing ? '导入中…' : '确认导入' }}</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="diffTarget" :on-close="() => (diffTarget = null)" width="min(520px,100%)">
      <ModalHead kicker="RECON · MARK DIFF" :title="`差异处置 · ${str(diffTarget.reconNo)}`" sub="差异类型与处置说明必填，处置后写入处理人与完成时间。" :on-close="() => (diffTarget = null)" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">差异类型</span>
            <select class="field" v-model.number="diffForm.diffType">
              <option v-for="(label, k) in DIFF_TYPE" :key="k" :value="Number(k)">{{ label }}</option>
            </select>
          </label>
          <label><span class="field-label">平台 / 系统金额</span>
            <input class="field" :value="`¥${money(diffTarget.platformAmount)} / ¥${money(diffTarget.systemAmount)}`" disabled />
          </label>
        </div>
        <label style="display:block;margin-top:10px"><span class="field-label">处置说明 *</span><input class="field" v-model="diffForm.remark" placeholder="平台少结算 0.15 元，属手续费口径差异" /></label>
      </div>
      <ModalFoot note="处置结果不可撤销">
        <button class="btn btn-ghost" :disabled="diffSaving" @click="diffTarget = null">取消</button>
        <button class="btn btn-primary" :disabled="diffSaving" @click="submitDiff">{{ diffSaving ? '提交中…' : '确认处置' }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>