<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage, { Timeline } from '@/components/OpsPage.vue'
import { PRODUCTS } from '@/data/mock'
import { STORES } from '@/data/operationsMock'
import { useAppStore } from '@/store/useAppStore'
import { useOperationsStore } from '@/store/useOperationsStore'

const operations = useOperationsStore()
const app = useAppStore()

const availableItems = computed(() => app.inventory.filter((item) => item.onHand - item.locked > 0))

const open = ref(false)
const inventoryId = ref(availableItems.value[0]?.id ?? '')
const toStoreId = ref(STORES.find((item) => item.name === '玉林路店')?.id ?? STORES[0].id)
const qty = ref(5)
const reason = ref('')
const error = ref('')

const toStoreName = computed(() => STORES.find((item) => item.id === toStoreId.value)?.name ?? '')

const selected = computed(() => app.inventory.find((item) => item.id === inventoryId.value) ?? availableItems.value[0])
const product = computed(() => PRODUCTS.find((item) => item.name === selected.value?.name))
const available = computed(() => (selected.value ? Math.round((selected.value.onHand - selected.value.locked) * 100) / 100 : 0))

const counts = computed(() => ({
  pending: operations.transfers.filter((item) => item.status === '待审批').length,
  ready: operations.transfers.filter((item) => item.status === '待出库').length,
  transit: operations.transfers.filter((item) => item.status === '在途').length,
  done: operations.transfers.filter((item) => item.status === '已完成').length,
}))

const stats = computed(() => [
  { label: '待审批', value: counts.value.pending, unit: '单', tone: 'warn' },
  { label: '待出库', value: counts.value.ready, unit: '单' },
  { label: '在途', value: counts.value.transit, unit: '单', tone: 'warn' },
  { label: '本周已收货', value: counts.value.done, unit: '单', tone: 'green' },
])

const submit = async () => {
  if (!selected.value || qty.value <= 0) {
    error.value = '请选择批次并填写大于 0 的调拨数量'
    return
  }
  if (qty.value > available.value) {
    error.value = '调拨数量超过当前可用量'
    return
  }
  if ((product.value?.remain ?? 7) < 3) {
    error.value = `该批次剩余效期 ${product.value?.remain ?? 0} 天，少于鲜果调拨标准 3 天`
    return
  }
  const item = selected.value
  await operations.requestTransfer({
    name: item.name,
    batch: item.batch,
    qty: qty.value,
    unit: item.unit,
    to: toStoreName.value,
    remain: product.value?.remain ?? 7,
    applicant: app.employee.name || '当前员工',
    skuId: item.skuId,
    batchId: item.batchId ?? app.batches.find((batch) => batch.batch === item.batch)?.batchId,
    fromStoreId: item.storeId,
    toStoreId: toStoreId.value,
  })
  open.value = false
  error.value = ''
  app.showToast(`调拨申请已提交${reason.value.trim() ? `：${reason.value.trim()}` : '，审批通过后方可出库'}`)
}

const shipItem = async (item: { id: string; no: string }) => {
  await operations.advanceTransfer(item.id, 'ship')
  app.showToast(`调拨单 ${item.no} 已出库，进入在途`)
}

const receiveItem = async (item: { id: string; no: string }) => {
  await operations.advanceTransfer(item.id, 'receive')
  app.showToast(`调拨单 ${item.no} 已收货完成`)
}
</script>

<template>
  <OpsPage
    eyebrow="STOCK TRANSFER · 申请 / 出库 / 在途 / 收货"
    title="库存调拨。"
    description="门店缺货时可发起店际或仓到店调拨；审批通过后才允许出库，收货复核批次与剩余效期。"
    :stats="stats"
  >
    <template #date><span>本店范围</span><b>望江路店</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('在途调拨已刷新')"><Icon name="i-refresh" />刷新在途</button>
      <button class="btn btn-primary" @click="open = true"><Icon name="i-plus" />发起调拨</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>调拨规则</div></div></div>
        <div class="panel-body"><div class="rule-list">
          <div class="rule-item"><em>01</em><span><b>可用量：</b>调出数量不得超过在库减锁定。</span></div>
          <div class="rule-item"><em>02</em><span><b>效期：</b>冻品剩余效期不少于 7 天，鲜果不少于 3 天。</span></div>
          <div class="rule-item"><em>03</em><span><b>授权：</b>跨店调拨由调出店长审批，申请人不得自批。</span></div>
          <div class="rule-item"><em>04</em><span><b>签收：</b>实收与调出不一致时登记差异并冻结批次。</span></div>
        </div></div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>在途节点</div></div></div>
        <div class="panel-body">
          <Timeline :items="operations.transfers.filter((item) => item.status !== '已完成').slice(0, 3).map((item) => ({ title: `${item.no} · ${item.status}`, sub: `${item.name} ${item.qty} ${item.unit} · ${item.from} → ${item.to} · ${item.time}`, pending: item.status === '待审批' }))" />
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>调拨单据</div><div class="panel-sub">跨店调拨需双方确认 · 可用量不足不可提交</div></div></div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr><th>调拨单 / 商品</th><th>调出 → 调入</th><th>数量</th><th>效期</th><th>状态</th><th style="text-align: right">操作</th></tr></thead>
          <tbody>
            <tr v-for="item in operations.transfers" :key="item.id">
              <td><div class="table-prod"><span class="thumb" :style="{ background: '#E8EEDC' }"><Icon name="i-transfer" /></span><div><b>{{ item.name }}</b><span>{{ item.no }} · {{ item.batch }}</span></div></div></td>
              <td>{{ item.from }}<span class="sub">→ {{ item.to }}</span></td>
              <td><span class="num">{{ item.qty }}</span> {{ item.unit }}</td>
              <td><span :class="['remain-badge', item.remain < 3 ? 'critical' : '']">{{ item.remain }} 天</span></td>
              <td><span :class="['tag', item.status === '已完成' ? 'tag-green' : item.status === '在途' ? 'tag-soft' : 'tag-amber']">{{ item.status }}</span></td>
              <td><div class="row-actions">
                <button v-if="item.status === '待出库'" class="action-link" @click="shipItem(item)">确认出库</button>
                <button v-else-if="item.status === '在途'" class="action-link" @click="receiveItem(item)">确认收货</button>
                <button v-else class="action-link" @click="app.showToast(`${item.no} · ${item.status} · 申请人 ${item.applicant}`)">明细</button>
              </div></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot"><span>出库扣减在库，在途不重复计入可售量</span><span>批次与验收单全程绑定</span></div>
      </div>
    </section>

    <ModalShell v-if="open" :on-close="() => open = false">
      <ModalHead kicker="TRANSFER REQUEST" title="发起库存调拨" sub="提交后进入调出店审批，不立即扣减库存。" :on-close="() => open = false" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">调出批次</span><select class="field" v-model="inventoryId"><option v-for="item in availableItems" :key="item.id" :value="item.id">{{ item.name }} · {{ item.batch }}</option></select></label>
          <label><span class="field-label">调入门店</span><select class="field" v-model="toStoreId"><option v-for="item in STORES" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
          <label><span class="field-label">调拨数量</span><input class="field" type="number" min="0" v-model.number="qty" /></label>
          <label><span class="field-label">当前可用量</span><input class="field" readonly :value="available + ' ' + (selected?.unit ?? '')" /></label>
          <label class="full"><span class="field-label">调拨原因</span><textarea class="field" v-model="reason" placeholder="选填：门店缺货 / 门店间平衡" /></label>
        </div>
        <span v-if="error" class="field-err">{{ error }}</span>
        <div class="notice soft"><Icon name="i-info" /><span>鲜果剩余效期少于 3 天不可调拨；审批通过后由仓管确认出库。</span></div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="open = false">取消</button><button class="btn btn-primary" @click="submit">提交调拨申请</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>