<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import OpsPage from '@/components/OpsPage.vue'
import { LEVELS } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import type { AfterSale } from '@/types'

const money = (value: number) => value.toFixed(2)

const app = useAppStore()
const afterSales = computed(() => app.afterSales)

const open = ref(false)
const order = ref('')
const memberId = ref(app.members[0]?.id ?? '')
const type = ref('坏果')
const hours = ref(3)
const paid = ref(35.8)
const ratio = ref(30)
const restock = ref<'回库' | '报损'>('报损')
const proof = ref(true)
const error = ref('')

const amount = computed(() => Math.round(paid.value * ratio.value / 100 * 100) / 100)
const counts = computed(() => ({
  pending: afterSales.value.filter((item) => item.status === '待复检').length,
  approval: afterSales.value.filter((item) => item.status === '待审批').length,
  refunded: afterSales.value.filter((item) => item.status === '已退款').length,
}))

const stats = computed(() => [
  { label: '待复检', value: counts.value.pending, unit: '单', tone: 'warn' },
  { label: '待审批', value: counts.value.approval, unit: '单', tone: 'warn' },
  { label: '今日已退款', value: counts.value.refunded, unit: '单', tone: 'green' },
  { label: '平均处理时长', value: 18, unit: '分钟' },
])

onMounted(() => {
  void app.loadAfterSales()
})

const submit = async () => {
  const member = app.members.find((item) => item.id === memberId.value)
  if (!order.value.trim() || !member || !proof.value || hours.value < 0 || paid.value <= 0 || ratio.value <= 0 || ratio.value > 100) {
    error.value = '请完整填写原订单、会员、凭证、金额与占比'
    return
  }
  try {
    const created = await app.createAfterSaleTicket({
      order: order.value.trim(),
      memberId: member.id,
      type: type.value,
      paid: paid.value,
      ratio: ratio.value / 100,
      hours: hours.value,
      restock: restock.value,
      proof: proof.value,
    })
    open.value = false
    error.value = ''
    if (created.status === '待复检') await app.processAfterSaleTicket(created.id)
    app.showToast(`售后工单 ${created.no} 已受理，复检通过后原路退款`)
  } catch (err) {
    error.value = (err as Error).message || '受理失败，请重试'
    app.showToast(error.value, true)
  }
}

const confirmItem = ref<AfterSale | null>(null)

const askProcess = (item: AfterSale) => {
  confirmItem.value = item
}

const processItem = async () => {
  if (!confirmItem.value) return
  const id = confirmItem.value.id
  confirmItem.value = null
  try {
    const updated = await app.processAfterSaleTicket(id)
    app.showToast(
      updated?.status === '已退款'
        ? `快赔完成，¥${money(updated.amount)} 已原路退回`
        : '赔付已提交退款审批，通过后原路退回',
    )
  } catch (err) {
    app.showToast((err as Error).message || '退款处理失败，请重试', true)
  }
}

/** 创建赔付单（POST /oms/compensations） */
const createCompensationFor = async (item: AfterSale) => {
  const reasonMap: Record<string, string> = { 坏果: 'BAD_FRUIT', 短重: 'SHORT_WEIGHT', 退换货: 'DAMAGE' }
  try {
    await app.createCompensation(item.id, item.amount, reasonMap[item.type] ?? 'BAD_FRUIT')
  } catch (err) {
    app.showToast((err as Error).message || '创建赔付单失败', true)
  }
}
</script>

<template>
  <OpsPage
    eyebrow="AFTER SALES · 受理 / 复检 / 原路退款"
    title="售后退款。"
    description="核验订单凭证与售后时限；坏果、短重按可赔金额占比计算，退款必须原路返回并联动积分与券。"
    :stats="stats"
  >
    <template #date><span>售后时限</span><b>签收后 24 小时</b></template>
    <template #actions>
      <button class="btn btn-ghost" @click="app.showToast('售后工单已刷新')"><Icon name="i-refresh" />刷新工单</button>
      <button class="btn btn-primary" @click="open = true"><Icon name="i-plus" />受理售后</button>
    </template>
    <template #side>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>02</em>赔付计算</div></div></div>
        <div class="panel-body">
          <div class="money-summary">
            <div class="money-row"><span>可赔商品金额</span><b>¥35.80</b></div>
            <div class="money-row"><span>坏果占比</span><b>30%</b></div>
            <div class="money-row total"><span>应退金额</span><b>¥10.74</b></div>
          </div>
          <p class="page-desc">赔付金额 = 可赔商品实付 × 坏果占比，不超过该商品实付。</p>
        </div>
      </section>
      <section class="panel ops-panel">
        <div class="panel-head"><div><div class="panel-title"><em>03</em>复检去向</div></div></div>
        <div class="panel-body">
          <div class="flow-steps"><span class="flow-step active">取件</span><span class="flow-arrow">→</span><span class="flow-step active">复检</span><span class="flow-arrow">→</span><span class="flow-step">原路退款</span><span class="flow-arrow">→</span><span class="flow-step">回库 / 报损</span></div>
          <div class="notice soft"><Icon name="i-info" /><span>可售商品复检后回原批次；不可售商品走报损审批，不直接恢复可售量。</span></div>
        </div>
      </section>
    </template>

    <section class="panel ops-panel">
      <div class="panel-head"><div><div class="panel-title"><em>01</em>售后工单</div><div class="panel-sub">按签收时间校验时限 · 高信用小额可走快赔</div></div></div>
      <div class="table-wrap">
        <table class="data-table compact-table">
          <thead><tr><th>工单 / 原订单</th><th>会员 / 渠道</th><th>类型</th><th>申请金额</th><th>状态</th><th style="text-align: right">操作</th></tr></thead>
          <tbody>
            <tr v-for="item in afterSales" :key="item.id">
              <td><b>{{ item.no }}</b><span class="sub">{{ item.order }}</span></td>
              <td>{{ item.member }}<span class="sub">{{ LEVELS[item.level].short }} · {{ item.channel }}</span></td>
              <td>{{ item.type }}<span class="sub">签收 {{ item.hours }} 小时</span></td>
              <td><span class="num">¥{{ money(item.amount) }}</span><span class="sub">可赔 ¥{{ money(item.paid) }} · {{ Math.round(item.ratio * 100) }}%</span></td>
              <td><span :class="['tag', item.status === '已退款' ? 'tag-green' : item.status === '已拒绝' ? 'tag-red' : 'tag-amber']">{{ item.status }}</span></td>
              <td><div class="row-actions"><button v-if="item.status === '待复检'" class="action-link" @click="askProcess(item)">复检处理</button><button class="action-link" @click="createCompensationFor(item)">创建赔付</button><button v-if="item.status !== '待复检'" class="action-link" @click="app.showToast(`${item.no} · ${item.status}`)">详情</button></div></td>
            </tr>
            <tr v-if="!afterSales.length">
              <td colspan="6"><div class="table-empty">暂无售后工单，点击右上角「受理售后」登记</div></td>
            </tr>
          </tbody>
        </table>
        <div class="table-foot"><span>拒绝受理与审批驳回均记录原因</span><span>退款后按规则回退积分、返还用券</span></div>
      </div>
    </section>

    <ModalShell v-if="confirmItem" :on-close="() => (confirmItem = null)" width="min(460px,100%)">
      <ModalHead
        kicker="REFUND CONFIRM"
        title="确认复检并退款？"
        :sub="`工单 ${confirmItem.no} · 应退 ¥${money(confirmItem.amount)}`"
        :on-close="() => (confirmItem = null)"
      />
      <div class="modal-body">
        <div class="notice amber">
          <Icon name="i-warn" />
          <span>退款原路退回且不可撤回；{{ confirmItem.restock === '报损' ? '商品将走报损审批，不恢复可售量。' : '可售商品复检后回原批次。' }}</span>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="confirmItem = null">再想想</button>
        <button class="btn btn-primary" @click="processItem">确认退款</button>
      </ModalFoot>
    </ModalShell>

    <ModalShell v-if="open" :on-close="() => open = false">
      <ModalHead kicker="AFTER SALES INTAKE" title="受理店内售后" sub="核验原订单、签收时间与购买凭证，超时不可受理。" :on-close="() => open = false" />
      <div class="modal-body">
        <div class="form-grid">
          <label class="full"><span class="field-label">原订单号</span><input class="field" v-model="order" placeholder="例如 O20261103-0162" /></label>
          <label><span class="field-label">会员</span><select class="field" v-model="memberId"><option v-for="item in app.members" :key="item.id" :value="item.id">{{ item.name }} · {{ LEVELS[item.level].short }}</option></select></label>
          <label><span class="field-label">售后类型</span><select class="field" v-model="type"><option>坏果</option><option>短重</option><option>退换货</option></select></label>
          <label><span class="field-label">签收至现在（小时）</span><input class="field" type="number" min="0" v-model.number="hours" /></label>
          <label><span class="field-label">可赔商品实付</span><input class="field" type="number" min="0" step="0.01" v-model.number="paid" /></label>
          <label><span class="field-label">坏果 / 短重占比 %</span><input class="field" type="number" min="0" max="100" v-model.number="ratio" /></label>
          <label><span class="field-label">应退金额</span><input class="field" readonly :value="'¥' + money(amount)" /></label>
          <label><span class="field-label">复检去向</span><select class="field" v-model="restock"><option>报损</option><option>回库</option></select></label>
          <label class="full"><span class="field-label">购买凭证</span><button type="button" :class="['check-row', proof ? 'on' : '']" :style="{ width: '100%', textAlign: 'left' }" @click="proof = !proof"><b>已核验小票 / 线上订单凭证</b><span :class="['check-box', proof ? 'on' : '']"><Icon name="i-check" /></span></button></label>
        </div>
        <span v-if="error" class="field-err">{{ error }}</span>
        <div class="notice soft"><Icon name="i-info" /><span>金卡及以上且金额不超过 ¥50 可小额快赔；其余退款进入审批，均原路退回。</span></div>
      </div>
      <ModalFoot><button class="btn btn-ghost" @click="open = false">取消</button><button class="btn btn-primary" @click="submit">提交售后</button></ModalFoot>
    </ModalShell>
  </OpsPage>
</template>