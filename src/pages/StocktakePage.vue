<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage from '@/components/OpsPage.vue'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import type { Stocktake, StocktakeRow } from '@/types'

const operations = useOperationsStore()
const app = useAppStore()

const formatQty = (value: number) => (Number.isInteger(value) ? String(value) : value.toFixed(1))

const createOpen = ref(false)
const inventoryId = ref(app.inventory[0]?.id ?? '')
const type = ref('循环盘')
const selected = ref<Stocktake | null>(null)
const rows = ref<StocktakeRow[]>([])
const reason = ref('')
const error = ref('')

const counts = computed(() => ({
  running: operations.stocktakes.filter((item) => item.status === '进行中').length,
  recount: operations.stocktakes.filter((item) => item.status === '待复盘').length,
  approval: operations.stocktakes.filter((item) => item.status === '待审批').length,
}))

const stats = computed(() => [
  { label: '进行中', value: counts.value.running, unit: '单', tone: 'warn' },
  { label: '待复盘', value: counts.value.recount, unit: '单', tone: 'warn' },
  { label: '待审批调整', value: counts.value.approval, unit: '单', tone: 'red' },
  { label: '账实相符率', value: 96.8, unit: '%', tone: 'green' },
])

const rowsFor = (task: Stocktake): StocktakeRow[] => {
  if (task.rows) return task.rows.map((row) => ({ ...row }))
  const items = task.id === 'st2'
    ? app.inventory.filter((item) => item.id === 'i9')
    : app.inventory.filter((item) => ['草莓', '车厘子', '蓝莓', '阳光玫瑰'].some((keyword) => item.name.includes(keyword))).slice(0, 4)
  const source = items.length ? items : app.inventory.slice(0, 1)
  return source.map((item) => ({
    inventoryId: item.id,
    snapshot: item.onHand,
    actual: task.status === '进行中' ? null : item.onHand,
    recount: task.id === 'st2' ? item.onHand + 2 : null,
  }))
}

const itemOf = (row: StocktakeRow) => app.inventory.find((entry) => entry.id === row.inventoryId)

const rowDiff = (row: StocktakeRow) => {
  if (row.actual === null) return 0
  return Math.round(((row.recount ?? row.actual) - row.snapshot) * 100) / 100
}

const diff = computed(() => Math.round(rows.value.reduce((sum, row) => sum + rowDiff(row), 0) * 100) / 100)
const needRecount = computed(() => rows.value.some((row) => {
  const value = rowDiff(row)
  return Math.abs(value) > 2 && Math.abs(value) / Math.max(1, row.snapshot) > 0.02 && row.recount === null
}))

const openWork = (task: Stocktake) => {
  selected.value = task
  rows.value = rowsFor(task)
  reason.value = task.reason ?? ''
  error.value = ''
}

const create = async () => {
  const item = app.inventory.find((row) => row.id === inventoryId.value)
  if (!item) return
  const created = await operations.createStocktake({
    type: type.value,
    scope: `${item.name} · ${item.batch}`,
    rows: [{ inventoryId: item.id, snapshot: item.onHand, actual: null, recount: null }],
    applicant: app.employee.name || '当前员工',
  })
  createOpen.value = false
  openWork(created)
}

const updateRow = (index: number, field: 'actual' | 'recount', event: Event) => {
  const value = (event.target as HTMLInputElement).value
  rows.value = rows.value.map((row, rowIndex) =>
    rowIndex === index ? { ...row, [field]: value === '' ? null : Number(value) } : row,
  )
}

const workOrView = (item: Stocktake) => {
  if (item.status === '进行中' || item.status === '待复盘') openWork(item)
  else app.showToast(`${item.no} · ${item.status}`)
}

const submit = async () => {
  if (!selected.value) return
  if (rows.value.some((row) => row.actual === null || row.actual < 0 || (row.recount !== null && row.recount < 0))) {
    error.value = '请填写大于等于 0 的实盘数量'
    return
  }
  if (needRecount.value) {
    error.value = '差异超过 2% 且 2 个单位，必须填写双人复盘数量'
    return
  }
  if (diff.value !== 0 && !reason.value.trim()) {
    error.value = '存在盘点差异，差异原因必填'
    return
  }
  const updated = await operations.submitStocktake(selected.value.id, rows.value, reason.value.trim())
  selected.value = null
  app.showToast(updated?.status === '已结案' ? '盘点完成，账实相符' : '盘点差异已提交调整审批，账面尚未修改')
}
</script>

<template>
  <OpsPage
    eyebrow="STOCKTAKE · 全盘 / 循环盘 / 复盘"
    title="库存盘点。"
    description="按库位与批次逐项实盘；超差异阈值必须双人复盘，库存调整经审批后才能写入账面。"
    :stats="stats"
  >
    <template #date><span>盘点日期</span><b>2026.11.03</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('PDA 盘点数据已同步')"><Icon name="i-refresh" />同步 PDA</button>
      <button class="btn btn-primary" @click="createOpen = true"><Icon name="i-plus" />新建盘点</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>差异分级</div></div></div>
        <div class="panel-body"><div class="metric-list">
          <div class="metric-row"><span>0 差异</span><b>自动结案</b></div>
          <div class="metric-row"><span>≤ 2% 且 ≤ 2 单位</span><b>记录原因</b></div>
          <div class="metric-row"><span>超阈值</span><b :style="{ color: 'var(--orange)' }">双人复盘</b></div>
          <div class="metric-row total"><span>调整入账</span><b>必须审批</b></div>
        </div></div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>PDA 同步状态</div></div></div>
        <div class="panel-body">
          <div class="notice green"><Icon name="i-check" /><span>PDA-02 已同步 8 个批次，最近回传 10:01:36。</span></div>
          <div class="notice soft"><Icon name="i-info" /><span>离线扫码记录本地保留，恢复网络后按设备与任务号去重上传。</span></div>
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>盘点任务</div><div class="panel-sub">红色差异需填写原因，超过 2% 且 2 个单位需复盘</div></div></div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr><th>盘点单</th><th>范围</th><th>进度</th><th>差异</th><th>状态</th><th style="text-align: right">操作</th></tr></thead>
          <tbody>
            <tr v-for="item in operations.stocktakes" :key="item.id">
              <td><b>{{ item.no }}</b><span class="sub">{{ item.type }}</span></td>
              <td>{{ item.scope }}</td>
              <td><div class="progress-track"><i :style="{ width: Math.round(item.done / item.total * 100) + '%' }" /></div><span class="sub">{{ item.done }} / {{ item.total }} 批次</span></td>
              <td><span :class="['num', item.diff ? 'qty-warn' : 'qty-ok']">{{ item.diff > 0 ? '+' : '' }}{{ item.diff }}</span></td>
              <td><span :class="['tag', item.status === '已结案' ? 'tag-green' : item.status === '待审批' ? 'tag-amber' : 'tag-soft']">{{ item.status }}</span></td>
              <td><button class="action-link" @click="workOrView(item)">{{ item.status === '进行中' || item.status === '待复盘' ? '录入实盘' : '查看' }}</button></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot"><span>账面快照锁定，盘点期间出入库单独登记</span><span>调整审批通过后仅追加流水</span></div>
      </div>
    </section>

    <ModalShell v-if="createOpen" :on-close="() => createOpen = false">
      <ModalHead kicker="NEW STOCKTAKE" title="新建盘点任务" sub="选择需要实盘的批次，系统锁定当前账面快照。" :on-close="() => createOpen = false" />
      <div class="modal-body"><div class="form-grid">
        <label><span class="field-label">盘点批次</span><select class="field" v-model="inventoryId"><option v-for="item in app.inventory" :key="item.id" :value="item.id">{{ item.name }} · {{ item.batch }}</option></select></label>
        <label><span class="field-label">盘点方式</span><select class="field" v-model="type"><option>循环盘</option><option>全盘</option></select></label>
      </div></div>
      <ModalFoot><button class="btn btn-ghost" @click="createOpen = false">取消</button><button class="btn btn-primary" @click="create">创建并录入</button></ModalFoot>
    </ModalShell>

    <ModalShell v-if="selected" :on-close="() => selected = null" width="min(860px,100%)">
      <ModalHead :kicker="'STOCKTAKE · ' + selected.no" :title="selected.type + ' · ' + selected.scope" sub="账面快照已锁定；超阈值差异必须填写复盘数量。" :on-close="() => selected = null" />
      <div class="modal-body">
        <div class="pick-head" :style="{ gridTemplateColumns: '1.4fr .8fr .8fr .8fr' }"><span>商品 / 批次</span><span>账面</span><span>实盘</span><span>复盘</span></div>
        <div class="pick-summary" :style="{ marginTop: 0 }">
          <div v-for="(row, index) in rows" :key="row.inventoryId" class="pick-line" :style="{ gridTemplateColumns: '1.4fr .8fr .8fr .8fr' }">
            <div><span class="name">{{ itemOf(row)?.name }}</span><span class="batch">{{ itemOf(row)?.batch }} · {{ itemOf(row)?.unit }}</span></div>
            <div class="num">{{ formatQty(row.snapshot) }}</div>
            <div><input class="field" type="number" min="0" step="0.1" :value="row.actual ?? ''" placeholder="实盘" @input="updateRow(index, 'actual', $event)" /></div>
            <div><input class="field" type="number" min="0" step="0.1" :value="row.recount ?? ''" placeholder="复盘" @input="updateRow(index, 'recount', $event)" /></div>
          </div>
        </div>
        <div class="money-summary"><div class="money-row"><span>当前差异合计</span><b>{{ diff > 0 ? '+' : '' }}{{ diff }}</b></div><div class="metric-row total"><span>处理结果</span><b>{{ needRecount ? '需双人复盘' : diff ? '将提交调整审批' : '账实相符，可结案' }}</b></div></div>
        <label class="field-label" :style="{ marginTop: 10 }">差异原因</label><textarea class="field" v-model="reason" placeholder="有差异时必填" />
        <span v-if="error" class="field-err">{{ error }}</span>
      </div>
      <ModalFoot note="超阈值：差异 > 2% 且 > 2 单位"><button class="btn btn-ghost" @click="selected = null">稍后录入</button><button class="btn btn-primary" @click="submit">提交盘点</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>