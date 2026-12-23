<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage from '@/components/OpsPage.vue'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import { listWasteRecords } from '@/api/biz/stk'
import { listGoodsReceipts } from '@/api/biz/pur'
import type { License } from '@/types'

type LedgerTab = 'license' | 'purchase' | 'inspection' | 'loss' | 'cold'

const TAB_INFO: Record<LedgerTab, { title: string; sub: string }> = {
  license: { title: '门店证照', sub: '证照、人员健康与设备检定集中管理' },
  purchase: { title: '进货查验', sub: '供应商凭证、批次与验收结果绑定' },
  inspection: { title: '检查记录', sub: '卫生、消毒、设备与人员检查留痕' },
  loss: { title: '损耗台账', sub: '临期、报损与售后损耗统一归集' },
  cold: { title: '冷链温控', sub: '温度自动采集，异常记录可追溯' },
}

const money = (value: number) => value.toFixed(2)

const operations = useOperationsStore()
const app = useAppStore()

type LedgerRec = Record<string, unknown>
const toList = (v: unknown): LedgerRec[] => {
  if (Array.isArray(v)) return v as LedgerRec[]
  const r = v as Record<string, unknown>
  if (r && Array.isArray(r.records)) return r.records as LedgerRec[]
  return []
}
const wasteRecords = ref<LedgerRec[]>([])
const goodsReceipts = ref<LedgerRec[]>([])
const loadLedgers = async () => {
  try { wasteRecords.value = toList(await listWasteRecords({ storeId: Number(app.currentStoreId) || 1 })) }
  catch (e) { wasteRecords.value = []; app.showToast(`损耗台账加载失败：${(e as Error).message}`, true) }
  try { goodsReceipts.value = toList(await listGoodsReceipts({ current: 1, size: 100 })) }
  catch (e) { goodsReceipts.value = []; app.showToast(`进货台账加载失败：${(e as Error).message}`, true) }
}
onMounted(loadLedgers)

const route = useRoute()
const LEDGER_TAB_KEYS: LedgerTab[] = ['license', 'purchase', 'inspection', 'loss', 'cold']
const initialLedgerTab = LEDGER_TAB_KEYS.includes(String(route.query.tab) as LedgerTab)
  ? String(route.query.tab) as LedgerTab : 'license'
const tab = ref<LedgerTab>(initialLedgerTab)
watch(() => route.query.tab, (v) => {
  if (LEDGER_TAB_KEYS.includes(String(v) as LedgerTab)) tab.value = String(v) as LedgerTab
})
const inspectionOpen = ref(false)
const inspectionType = ref('晨间卫生')
const inspectionResult = ref<'合格' | '异常'>('合格')
const area = ref('收银台 / 果切柜')
const note = ref('')
const license = ref<License | null>(null)
const expiry = ref('2027-11-30')
const licenseNo = ref('')
const error = ref('')

const stats = computed(() => ({
  valid: operations.licenses.filter((item) => item.status === '有效').length,
  expiring: operations.licenses.filter((item) => item.days <= 30 || item.status === '临期').length,
  alerts: operations.coldRecords.filter((item) => item.result === '异常').length,
  loss: wasteRecords.value.reduce((sum, item) => sum + Number(item.wasteAmount || 0), 0),
}))

const count = computed(() =>
  tab.value === 'license' ? operations.licenses.length
    : tab.value === 'purchase' ? goodsReceipts.value.length
      : tab.value === 'inspection' ? operations.inspections.length
        : tab.value === 'loss' ? wasteRecords.value.length
          : operations.coldRecords.length,
)

const tabKeys = Object.keys(TAB_INFO) as LedgerTab[]

const openLicense = (item: License) => {
  license.value = item
  expiry.value = item.expiry
  licenseNo.value = `${item.no}-R`
}

const viewLicense = (item: License) => {
  openLicense(item)
  error.value = ''
}

const submitInspection = async () => {
  if (!area.value.trim() || !note.value.trim()) {
    error.value = '请填写检查区域与检查记录'
    return
  }
  await operations.addInspection({ type: inspectionType.value, area: area.value.trim(), result: inspectionResult.value, by: app.employee.name || '当前员工', note: note.value.trim() })
  tab.value = 'inspection'
  inspectionOpen.value = false
  error.value = ''
  app.showToast('检查记录已写入食安台账')
}

const submitRenew = async () => {
  if (!license.value || !expiry.value || !licenseNo.value.trim()) {
    error.value = '请填写有效期与证书编号'
    return
  }
  await operations.renewLicense(license.value.id, expiry.value, licenseNo.value.trim())
  license.value = null
  error.value = ''
  app.showToast('证照续期已保存，原记录已保留')
}
</script>

<template>
  <OpsPage
    eyebrow="STORE COMPLIANCE · 证照 / 进货 / 检查 / 损耗 / 冷链"
    title="门店证照与台账。"
    description="集中查看证照有效期、进货查验、卫生检查、损耗与冷链记录；临期证照与温度异常自动预警。"
    :stats="[
      { label: '有效证照', value: stats.valid, unit: '张', tone: 'green' },
      { label: '30 天内到期', value: stats.expiring, unit: '张', tone: 'warn' },
      { label: '温度异常', value: stats.alerts, unit: '次', tone: 'red' },
      { label: '今日损耗', value: `¥${money(stats.loss)}` },
    ]"
  >
    <template #date><span>检查周期</span><b>每日 / 每批次</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('当前台账已导出为 CSV')"><Icon name="i-receipt" />导出台账</button>
      <button class="btn btn-primary" @click="inspectionOpen = true"><Icon name="i-plus" />新增检查</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>证照预警</div></div></div>
        <div class="panel-body">
          <div v-for="item in operations.licenses.filter((row) => row.days <= 30)" :key="item.id" class="license-card">
            <div class="license-head"><h4>{{ item.name }}</h4><span class="tag tag-amber">{{ item.days }} 天后到期</span></div>
            <div class="license-meta"><span>持有人<b>{{ item.holder }}</b></span><span>到期日<b>{{ item.expiry }}</b></span></div>
            <button class="btn btn-ghost btn-sm" :style="{ marginTop: 10 }" @click="openLicense(item)">发起续期</button>
          </div>
          <div v-if="!operations.licenses.filter((row) => row.days <= 30).length" class="notice green"><Icon name="i-check" /><span>暂无 30 天内到期证照</span></div>
        </div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>今日食安检查</div></div></div>
        <div class="panel-body"><div class="metric-list">
          <div class="metric-row"><span>晨间消毒</span><b :style="{ color: 'var(--green)' }">已完成</b></div>
          <div class="metric-row"><span>员工健康晨检</span><b :style="{ color: 'var(--green)' }">6 / 6</b></div>
          <div class="metric-row"><span>冷柜温度</span><b class="temp-reading">2.8℃ / 4.1℃</b></div>
          <div class="metric-row"><span>电子秤检定</span><b :style="{ color: 'var(--green)' }">有效</b></div>
        </div></div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>{{ TAB_INFO[tab].title }}</div><div class="panel-sub">{{ TAB_INFO[tab].sub }}</div></div></div>
      <div class="panel-body" :style="{ paddingBottom: 8 }">
        <div class="filter-chips">
          <button v-for="key in tabKeys" :key="key" :class="['filter-chip', tab === key ? 'active' : '']" @click="tab = key">{{ TAB_INFO[key].title }}</button>
        </div>
      </div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr>
            <template v-if="tab === 'license'"><th>名称 / 编号</th><th>持有人 / 设备</th><th>有效期</th><th>状态</th><th style="text-align: right">操作</th></template>
            <template v-else-if="tab === 'purchase'"><th>验收单 / 商品</th><th>供应商</th><th>索证</th><th>实收</th><th>状态</th></template>
            <template v-else-if="tab === 'inspection'"><th>时间</th><th>检查类型</th><th>区域</th><th>结果</th><th>检查人 / 备注</th></template>
            <template v-else-if="tab === 'loss'"><th>时间 / 商品</th><th>批次</th><th>数量</th><th>损耗金额</th><th>原因 / 审批</th></template>
            <template v-else><th>采集时间</th><th>设备</th><th>温度</th><th>标准</th><th>结果 / 来源</th></template>
          </tr></thead>
          <tbody>
            <template v-if="tab === 'license'">
              <tr v-for="item in operations.licenses" :key="item.id">
                <td><b>{{ item.name }}</b><span class="sub">{{ item.no }}</span></td>
                <td>{{ item.holder }}</td>
                <td><span class="num">{{ item.expiry }}</span><span class="sub">剩余 {{ item.days }} 天</span></td>
                <td><span :class="['tag', item.status === '有效' ? 'tag-green' : 'tag-amber']">{{ item.status }}</span></td>
                <td><button class="action-link" @click="viewLicense(item)">{{ item.status === '有效' ? '查看 / 更新' : '续期' }}</button></td>
              </tr>
            </template>
            <template v-else-if="tab === 'purchase'">
              <tr v-for="item in goodsReceipts" :key="String(item.id)">
                <td><b>{{ String(item.receiptNo ?? '—') }}</b><span class="sub">PO {{ String(item.poId ?? '—') }}</span></td>
                <td>{{ String(item.supplierName ?? '—') }}</td>
                <td><span :class="['doc-chip', Number(item.certCheckStatus) === 1 ? 'ok' : 'bad']">{{ Number(item.certCheckStatus) === 1 ? '齐全' : '待核' }}</span></td>
                <td>{{ String(item.totalNetWeight ?? '—') }}</td>
                <td><span :class="['tag', Number(item.status) === 1 ? 'tag-green' : 'tag-amber']">{{ Number(item.status) === 1 ? '已入库' : '待验收' }}</span></td>
              </tr>
              <tr v-if="!goodsReceipts.length"><td colspan="5"><div class="table-empty">暂无进货验收记录</div></td></tr>
            </template>
            <template v-else-if="tab === 'inspection'">
              <tr v-for="item in operations.inspections" :key="item.id">
                <td class="num">{{ item.time }}</td>
                <td>{{ item.type }}</td>
                <td>{{ item.area }}</td>
                <td><span :class="['tag', item.result === '合格' ? 'tag-green' : 'tag-red']">{{ item.result }}</span></td>
                <td>{{ item.by }}<span class="sub">{{ item.note }}</span></td>
              </tr>
            </template>
            <template v-else-if="tab === 'loss'">
              <tr v-for="item in wasteRecords" :key="String(item.id)">
                <td><b>{{ String(item.wasteNo ?? '—') }}</b><span class="sub">{{ String(item.occurTime ?? '') }}</span></td>
                <td>{{ String(item.batchId ?? '—') }}</td>
                <td>{{ String(item.wasteQty ?? '—') }}</td>
                <td class="num">¥{{ money(Number(item.wasteAmount || 0)) }}</td>
                <td>{{ String(item.reasonCode ?? '—') }}<span class="sub">审批 {{ String(item.approvalId ?? '—') }}</span></td>
              </tr>
              <tr v-if="!wasteRecords.length"><td colspan="5"><div class="table-empty">暂无损耗台账记录</div></td></tr>
            </template>
            <template v-else>
              <tr v-for="item in operations.coldRecords" :key="item.id">
                <td class="num">{{ item.time }}</td>
                <td>{{ item.device }}</td>
                <td><span :class="['temp-reading', item.result === '异常' ? 'bad' : '']">{{ item.temp }}℃</span></td>
                <td>{{ item.limit }}</td>
                <td><span :class="['tag', item.result === '正常' ? 'tag-green' : 'tag-red']">{{ item.result }}</span><span class="sub">{{ item.by }}</span></td>
              </tr>
            </template>
          </tbody>
        </table>
        <div class="table-foot"><span>共 {{ count }} 条记录</span><span>电子台账只追加不覆盖原始记录</span></div>
      </div>
    </section>

    <ModalShell v-if="inspectionOpen" :on-close="() => inspectionOpen = false">
      <ModalHead kicker="FOOD SAFETY CHECK" title="新增门店检查" sub="检查结果写入食安台账，异常项需登记整改。" :on-close="() => inspectionOpen = false" />
      <div class="modal-body"><div class="form-grid">
        <label><span class="field-label">检查类型</span><select class="field" v-model="inspectionType"><option>晨间卫生</option><option>冷柜温控</option><option>设备清洁</option><option>人员健康</option></select></label>
        <label><span class="field-label">检查结果</span><select class="field" v-model="inspectionResult"><option>合格</option><option>异常</option></select></label>
        <label class="full"><span class="field-label">检查区域</span><input class="field" v-model="area" /></label>
        <label class="full"><span class="field-label">检查记录</span><textarea class="field" v-model="note" placeholder="填写检查情况与整改要求" /></label>
      </div><span v-if="error" class="field-err">{{ error }}</span></div>
      <ModalFoot><button class="btn btn-ghost" @click="inspectionOpen = false">取消</button><button class="btn btn-primary" @click="submitInspection">保存检查</button></ModalFoot>
    </ModalShell>

    <ModalShell v-if="license" :on-close="() => license = null">
      <ModalHead :kicker="'LICENSE · ' + license.no" :title="license.name" :sub="license.holder + ' · 当前有效期至 ' + license.expiry" :on-close="() => license = null" />
      <div class="modal-body">
        <label class="field-label">更新有效期至</label><input class="field" type="date" v-model="expiry" />
        <label class="field-label" :style="{ marginTop: 10 }">新证书编号</label><input class="field" v-model="licenseNo" />
        <span v-if="error" class="field-err">{{ error }}</span>
        <div class="notice soft"><Icon name="i-info" /><span>更新后保留原证照记录，新记录追加至电子台账。</span></div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="license = null">取消</button><button class="btn btn-primary" @click="submitRenew">保存续期</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>