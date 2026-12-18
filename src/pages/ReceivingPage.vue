<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage, { Timeline } from '@/components/OpsPage.vue'
import { PRODUCTS } from '@/data/mock'
import { SUPPLIERS } from '@/data/operationsMock'
import { tint } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'
import type { Receiving } from '@/types'

const operations = useOperationsStore()
const app = useAppStore()

const newOpen = ref(false)
const selected = ref<Receiving | null>(null)
const productId = ref(PRODUCTS[0].id)
const ordered = ref(20)
const supplierId = ref(SUPPLIERS[0].id)
const gross = ref(0)
const tare = ref(0)
const deduction = ref(0)
const cert = ref(false)
const overConfirm = ref(false)
const error = ref('')

const counts = computed(() => ({
  pending: operations.receiving.filter((item) => item.status === '待验收').length,
  done: operations.receiving.filter((item) => item.status === '已入库').length,
  missing: operations.receiving.filter((item) => item.status === '待验收' && !item.cert).length,
}))

const stats = computed(() => [
  { label: '待验收', value: counts.value.pending, unit: '车', tone: 'warn' },
  { label: '今日已入库', value: counts.value.done, unit: '车', tone: 'green' },
  { label: '索证异常', value: counts.value.missing, unit: '车', tone: 'red' },
  { label: '冷链温度合格率', value: 100, unit: '%' },
])

const sortedReceiving = computed(() => [...operations.receiving].sort((a, b) => a.eta.localeCompare(b.eta)))

const supplier = computed(() => SUPPLIERS.find((item) => item.id === supplierId.value)?.name ?? '')

const net = computed(() => Math.round((gross.value - tare.value - deduction.value) * 1000) / 1000)
const over = computed(() => Boolean(selected.value && net.value > selected.value.ordered))

const openAcceptance = (item: Receiving) => {
  const done = item.status !== '待验收'
  selected.value = item
  gross.value = done ? item.actual ?? item.ordered : item.ordered + (item.unit === 'kg' ? 1.8 : 0.8)
  tare.value = item.unit === 'kg' ? 1.2 : 0.4
  deduction.value = item.unit === 'kg' ? 0.6 : 0.2
  cert.value = item.cert
  overConfirm.value = false
  error.value = ''
}

const register = async () => {
  const product = PRODUCTS.find((item) => item.id === productId.value)
  if (!product || ordered.value <= 0 || !supplier.value) {
    app.showToast('请填写商品、大于 0 的数量与供应商', true)
    return
  }
  const created = await operations.createReceiving({
    name: product.name,
    icon: product.icon,
    supplier: supplier.value,
    ordered: ordered.value,
    unit: product.loose ? 'kg' : '盒',
    batch: product.batch,
    storeId: app.currentStoreId,
    supplierId: supplierId.value,
    skuId: app.inventory.find((item) => item.name === product.name)?.skuId,
  })
  newOpen.value = false
  openAcceptance(created)
}

const submitAcceptance = async () => {
  if (!selected.value) return
  if (selected.value.temp < 0 || selected.value.temp > 4) {
    await operations.confirmReceiving(selected.value.id, net.value)
    selected.value = null
    app.showToast('温度异常，已拒绝入库并记录', true)
    return
  }
  if (!cert.value) {
    error.value = '检疫 / 检测证明不齐全，不得入库'
    return
  }
  if (net.value <= 0 || tare.value < 0 || deduction.value < 0) {
    error.value = '毛重、皮重与扣重计算异常，请复秤'
    return
  }
  if (over.value && !overConfirm.value) {
    error.value = '实收超过预约量，请先勾选超量确认'
    return
  }
  const current = selected.value
  const updated = await operations.confirmReceiving(current.id, net.value)
  selected.value = null
  app.showToast(`${current.name} 已入库 ${net.value} ${current.unit}，批次 ${updated?.batch ?? current.batch} 已生成`)
}
</script>

<template>
  <OpsPage
    eyebrow="RECEIVING · 索证 / 净重 / 批次"
    title="到货验收。"
    description="先核验供应商资质与检疫证明，再按毛重、皮重、扣重计算净重；验收合格才生成可售批次。"
    :stats="stats"
  >
    <template #date><span>今日到仓</span><b>3 车次</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('已刷新采购到货预报')"><Icon name="i-refresh" />刷新预报</button>
      <button class="btn btn-primary" @click="newOpen = true"><Icon name="i-plus" />到货登记</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>验收闸门</div><div class="panel-sub">任一强制项不通过即拒收</div></div></div>
        <div class="panel-body check-list">
          <div class="check-row"><b>供应商营业执照</b><span class="doc-chip ok">有效</span></div>
          <div class="check-row"><b>食品经营许可证</b><span class="doc-chip ok">有效</span></div>
          <div class="check-row"><b>本批次检疫 / 检测证明</b><span class="doc-chip bad">重点核验</span></div>
          <div class="check-row"><b>冷链温度</b><span class="temp-reading">2.8℃ · 合格</span></div>
          <div class="check-row"><b>到货数量</b><span>超预约量需确认</span></div>
          <div class="check-row"><b>剩余效期</b><span>低于标准拒绝入库</span></div>
        </div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>最近验收</div></div></div>
        <div class="panel-body">
          <Timeline :items="operations.receivingLogs.slice(0, 5).map((item) => ({ title: item.title, sub: `${item.time} · ${item.by}` }))" />
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>到货预报与验收单</div><div class="panel-sub">按预约到仓时间排序 · 净重 = 毛重 − 皮重 − 合理扣重</div></div><span class="status-pill"><span class="dot" />采购单据已同步</span></div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr><th>到货车次 / 商品</th><th>供应商</th><th>预约量</th><th>索证 / 温控</th><th>状态</th><th style="text-align: right">操作</th></tr></thead>
          <tbody>
            <tr v-for="item in sortedReceiving" :key="item.id">
              <td><div class="table-prod"><span class="thumb" :style="{ background: tint(item.icon) }"><Icon :name="'fruit-' + item.icon" /></span><div><b>{{ item.name }}</b><span>{{ item.no }} · {{ item.eta }}</span></div></div></td>
              <td>{{ item.supplier }}</td>
              <td><span class="num">{{ item.ordered }}</span> {{ item.unit }}</td>
              <td><span :class="['doc-chip', item.cert ? 'ok' : 'bad']">{{ item.cert ? '索证齐全' : '证明缺失' }}</span><span :class="['temp-reading', item.temp > 4 || item.temp < 0 ? 'bad' : '']" :style="{ marginLeft: 5 }">{{ item.temp }}℃</span></td>
              <td><span :class="['tag', item.status === '已入库' ? 'tag-green' : item.status === '已拒绝' ? 'tag-red' : 'tag-amber']">{{ item.status }}</span></td>
              <td><button class="action-link" @click="openAcceptance(item)">{{ item.status === '待验收' ? '验收' : '查看' }}</button></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot"><span>共 {{ operations.receiving.length }} 车次</span><span>验收记录与批次绑定，保留 ≥ 3 年</span></div>
      </div>
    </section>

    <ModalShell v-if="newOpen" :on-close="() => newOpen = false">
      <ModalHead kicker="ARRIVAL REGISTER" title="到货登记" sub="登记未在采购预报中的到货车次，再进入验收。" :on-close="() => newOpen = false" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">商品</span><select class="field" v-model="productId"><option v-for="item in PRODUCTS" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
          <label><span class="field-label">预约数量</span><input class="field" type="number" min="0" v-model.number="ordered" /></label>
          <label class="full"><span class="field-label">供应商</span><select class="field" v-model="supplierId"><option v-for="item in SUPPLIERS" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
        </div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="newOpen = false">取消</button><button class="btn btn-primary" @click="register">登记并验收</button></ModalFoot>
    </ModalShell>

    <ModalShell v-if="selected" :on-close="() => selected = null">
      <ModalHead :kicker="'RECEIVING · ' + selected.no" :title="'到货验收 · ' + selected.name" :sub="selected.supplier + ' · 预约 ' + selected.ordered + ' ' + selected.unit + ' · 到仓 ' + selected.eta" :on-close="() => selected = null" />
      <div class="modal-body">
        <div class="check-list">
          <div class="check-row"><b>营业执照 / 食品经营许可证</b><span class="doc-chip ok">已核验有效</span></div>
          <div class="check-row"><b>本批次检疫 / 检测证明</b><button v-if="selected.status === '待验收'" :class="['check-box', cert ? 'on' : '']" aria-label="核验检疫证明" @click="cert = !cert"><Icon name="i-check" /></button><span v-else :class="['doc-chip', selected.cert ? 'ok' : 'bad']">{{ selected.cert ? '已核验' : '缺失' }}</span></div>
          <div class="check-row"><b>到货温度</b><span :class="['temp-reading', selected.temp > 4 || selected.temp < 0 ? 'bad' : '']">{{ selected.temp }}℃ · {{ selected.temp >= 0 && selected.temp <= 4 ? '合格' : '异常' }}</span></div>
        </div>
        <div class="form-grid" :style="{ marginTop: 12 }">
          <label><span class="field-label">预约数量</span><input class="field" readonly :value="selected.ordered" /></label>
          <label><span class="field-label">单位</span><input class="field" readonly :value="selected.unit" /></label>
          <label><span class="field-label">毛重</span><input class="field" type="number" step="0.001" v-model.number="gross" :readonly="selected.status !== '待验收'" /></label>
          <label><span class="field-label">皮重</span><input class="field" type="number" step="0.001" v-model.number="tare" :readonly="selected.status !== '待验收'" /></label>
          <label><span class="field-label">合理扣重</span><input class="field" type="number" step="0.001" v-model.number="deduction" :readonly="selected.status !== '待验收'" /></label>
          <label><span class="field-label">验收净重</span><input class="field" readonly :value="net.toFixed(3)" /></label>
        </div>
        <button v-if="over && selected.status === '待验收'" class="check-row" :style="{ width: '100%', textAlign: 'left', marginTop: 10 }" @click="overConfirm = !overConfirm"><b>确认超预约量到货</b><span>已核对采购单与供应商随货单</span><span :class="['check-box', overConfirm ? 'on' : '']"><Icon name="i-check" /></span></button>
        <span v-if="error" class="field-err">{{ error }}</span>
        <div :class="['notice', over ? 'amber' : 'green']"><Icon :name="over ? 'i-warn' : 'i-check'" /><span>{{ over ? `实收净重超出预约量 ${(net - selected.ordered).toFixed(3)}，需值班经理确认。` : '净重与数量校验通过；仍需满足索证、温度和效期要求。' }}</span></div>
        <div class="notice soft"><Icon name="i-info" /><span>合格入库后生成批次 {{ selected.batch }}，同步验收单、供应商凭证与批次库存。</span></div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="selected = null">{{ selected.status === '待验收' ? '取消' : '关闭' }}</button><button v-if="selected.status === '待验收'" class="btn btn-primary" @click="submitAcceptance">确认验收结果</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>