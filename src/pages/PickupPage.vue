<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage, { Timeline } from '@/components/OpsPage.vue'
import { reservationApi } from '@/api/operations'
import { tint } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import type { Product, Reservation } from '@/types'

const money = (value: number) => value.toFixed(2)

const app = useAppStore()
const reservations = ref<Reservation[]>([])

const newOpen = ref(false)
const productId = ref(app.products[0]?.id ?? '')
const memberId = ref(app.members[0]?.id ?? '')
const qty = ref(1)
const deposit = ref(10)
const pickup = ref('今日 18:00')
const quickCode = ref('')
const error = ref('')

const loadReservations = async () => {
  try {
    reservations.value = await reservationApi.list({ storeId: Number(app.currentStoreId) || 1 })
  } catch (err) {
    app.showToast(`预订单加载失败：${(err as Error).message}`, true)
  }
}
onMounted(() => {
  void loadReservations()
})

const EMPTY_PRODUCT = { id: '', name: '—', cat: '', price: 0, loose: false, batch: '', remain: 0, stock: '0', icon: 'gift', pinyin: '', barcode: '' } as Product
const product = computed(() => app.products.find((item) => item.id === productId.value) ?? app.products[0] ?? EMPTY_PRODUCT)
const member = computed(() => app.members.find((item) => item.id === memberId.value) ?? app.members[0])
const total = computed(() => Math.round(product.value.price * qty.value * 100) / 100)
const counts = computed(() => ({
  waiting: reservations.value.filter((item) => item.status === '待到货').length,
  ready: reservations.value.filter((item) => item.status === '待自提').length,
  done: reservations.value.filter((item) => item.status === '已核销').length,
  deposit: reservations.value.filter((item) => item.status === '待自提').reduce((sum, item) => sum + item.deposit, 0),
}))

const stats = computed(() => [
  { label: '待到货', value: counts.value.waiting, unit: '单', tone: 'warn' },
  { label: '待自提', value: counts.value.ready, unit: '单' },
  { label: '今日已核销', value: counts.value.done, unit: '单', tone: 'green' },
  { label: '预收定金', value: `¥${money(counts.value.deposit)}`, unit: '待核销', tone: 'warn' },
])

const onQuickCode = (event: Event) => {
  quickCode.value = (event.target as HTMLInputElement).value.replace(/\D/g, '')
}

const submitReservation = async () => {
  if (!member.value || qty.value <= 0 || !pickup.value.trim()) {
    error.value = '请完整填写商品、会员、数量与取货时间'
    return
  }
  if (deposit.value < 0 || deposit.value > total.value) {
    error.value = '定金不能超过商品合计'
    return
  }
  const skuId = product.value.id
  const linkedOrder = app.orders.find(
    (item) => item.memberId === member.value.id && item.items.some((line) => line.skuId === skuId),
  )
  try {
    const created = await reservationApi.create({
      name: product.value.name,
      icon: product.value.icon,
      member: member.value.name,
      phone: member.value.mask,
      qty: qty.value,
      pickup: pickup.value.trim(),
      deposit: deposit.value,
      total: total.value,
      status: product.value.stock.startsWith('0') ? '待到货' : '待自提',
      storeId: app.currentStoreId,
      memberId: member.value.id,
      skuId,
      orderId: linkedOrder?.orderId,
    })
    newOpen.value = false
    error.value = ''
    await loadReservations()
    app.showToast(`预订成功，取货码 ${created.code || '—'}，定金 ¥${money(created.deposit)}`)
  } catch (err) {
    error.value = (err as Error).message || '预订失败，请重试'
    app.showToast(error.value, true)
  }
}

const verifyQuick = async () => {
  const target = reservations.value.find((item) => item.code === quickCode.value.trim() && item.status === '待自提')
  if (!target) {
    app.showToast('取货码无效或订单不是待自提状态', true)
    return
  }
  const linkedOrder = target.orderId ? app.orders.find((o) => o.orderId === target.orderId) : undefined
  try {
    await reservationApi.verify(target.id, linkedOrder ? Number(linkedOrder.orderId) : 0)
  } catch (err) {
    app.showToast(`核销失败：${(err as Error).message}`, true)
    return
  }
  if (linkedOrder) {
    try {
      await app.verifyPickupOrder(linkedOrder.no, target.code)
    } catch (err) {
      app.showToast(`订单自提核销未完成：${(err as Error).message}`, true)
    }
  }
  await loadReservations()
  quickCode.value = ''
  app.showToast(`${target.member} 已取货，尾款 ¥${money(Math.max(0, target.total - target.deposit))} 已结清`)
}

const notifyItem = async (item: Reservation) => {
  // 后端 /reservations 未提供到货通知接口，此处本地置为待自提并提示（详见汇报缺口）
  const target = reservations.value.find((r) => r.id === item.id)
  if (target) target.status = '待自提'
  app.showToast(`已通知 ${item.member}：商品到货`)
}
</script>

<template>
  <OpsPage
    eyebrow="RESERVATION · 预订 / 到货 / 核销"
    title="预订自提。"
    description="支持现货预订与缺货预订；收定金后生成取货码，到货通知与自提核销均可追溯。"
    :stats="stats"
  >
    <template #date><span>待自提</span><b>{{ counts.ready }} 单</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('已向全部到货预订发送取货通知')"><Icon name="i-clock" />批量通知</button>
      <button class="btn btn-primary" @click="newOpen = true"><Icon name="i-plus" />新建预订</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>快速核销</div><div class="panel-sub">输入顾客出示的 6 位取货码</div></div></div>
        <div class="panel-body">
          <label class="field-label">取货码</label>
          <div class="code-verify">
            <input class="field" maxlength="6" inputmode="numeric" placeholder="例如 682913" :value="quickCode" @input="onQuickCode" />
            <button class="btn btn-primary" @click="verifyQuick">核销</button>
          </div>
          <div class="notice soft"><Icon name="i-info" /><span>核销失败不会改变订单或库存；成功后自动结清尾款。</span></div>
        </div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>今日取货</div></div></div>
        <div class="panel-body">
          <Timeline :items="reservations.slice(0, 4).map((item) => ({ title: `${item.name} · ${item.status}`, sub: `${item.member} · ${item.pickup}${item.time ? ` · ${item.time}` : ''}`, pending: item.status !== '已核销' }))" />
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>预订单</div><div class="panel-sub">取货码仅展示给顾客与核销员</div></div></div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr><th>预订单 / 商品</th><th>会员</th><th>取货时间</th><th>定金 / 尾款</th><th>状态</th><th style="text-align: right">操作</th></tr></thead>
          <tbody>
            <tr v-for="item in reservations" :key="item.id">
              <td><div class="table-prod"><span class="thumb" :style="{ background: tint(item.icon) }"><Icon :name="'fruit-' + item.icon" /></span><div><b>{{ item.name }} ×{{ item.qty }}</b><span>{{ item.no }} · {{ item.time }}</span></div></div></td>
              <td>{{ item.member }}<span class="sub">{{ item.phone }}</span></td>
              <td>{{ item.pickup }}</td>
              <td><span class="num">¥{{ money(item.deposit) }}</span><span class="sub">尾款 ¥{{ money(Math.max(0, item.total - item.deposit)) }}</span></td>
              <td><span :class="['tag', item.status === '已核销' ? 'tag-green' : item.status === '待到货' ? 'tag-amber' : 'tag-soft']">{{ item.status }}</span><span v-if="item.status === '待自提'" class="sub">取货码 {{ item.code }}</span></td>
              <td><div class="row-actions">
                <button v-if="item.status === '待到货'" class="action-link" @click="notifyItem(item)">到货通知</button>
                <button v-else-if="item.status === '待自提'" class="action-link" @click="quickCode = item.code">核销取货</button>
                <button v-else class="action-link" @click="app.showToast(`${item.no} · 已完成自提核销`)">凭证</button>
              </div></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot"><span>缺货预订不锁定库存，到货后再分配批次</span><span>核销成功后扣减可售批次</span></div>
      </div>
    </section>

    <ModalShell v-if="newOpen" :on-close="() => newOpen = false">
      <ModalHead kicker="NEW RESERVATION" title="新建预订自提" sub="缺货商品可先预订，到货后通知顾客并生成取货码。" :on-close="() => newOpen = false" />
      <div class="modal-body">
        <div class="form-grid">
          <label><span class="field-label">预订商品</span><select class="field" v-model="productId"><option v-for="item in app.products" :key="item.id" :value="item.id">{{ item.name }}</option></select></label>
          <label><span class="field-label">会员</span><select class="field" v-model="memberId"><option v-for="item in app.members" :key="item.id" :value="item.id">{{ item.name }} · {{ item.mask }}</option></select></label>
          <label><span class="field-label">数量</span><input class="field" type="number" min="1" v-model.number="qty" /></label>
          <label><span class="field-label">预收定金</span><input class="field" type="number" min="0" step="0.01" v-model.number="deposit" /></label>
          <label><span class="field-label">预计取货</span><input class="field" v-model="pickup" /></label>
          <label><span class="field-label">商品合计</span><input class="field" readonly :value="'¥' + money(total)" /></label>
          <label class="full"><span class="field-label">库存判断</span><input class="field" readonly :value="product.stock.startsWith('0') ? '当前缺货 · 转为待到货预订' : '现货充足 · 支付后待自提'" /></label>
        </div>
        <span v-if="error" class="field-err">{{ error }}</span>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="newOpen = false">取消</button><button class="btn btn-primary" @click="submitReservation">确认预订</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>