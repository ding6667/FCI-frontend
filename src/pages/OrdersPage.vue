<script setup lang="ts">
import { computed, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'
import type { Order, OrderStatus } from '@/types'

const CHANNELS = ['全部', '小程序', '美团', '饿了么', 'POS']

interface Column {
  key: OrderStatus
  cls: string
  action: string
  primary?: boolean
}

const COLUMNS: Column[] = [
  { key: '待拣货', cls: '', action: '开始拣货', primary: true },
  { key: '待打包', cls: 'pack', action: '交接出库' },
  { key: '配送中', cls: '', action: '确认送达' },
  { key: '已完成', cls: 'done', action: '查看明细' },
]

const channelClass = (channel: string): string => {
  if (channel === '美团') return 'mt'
  if (channel === '饿了么') return 'ele'
  if (channel === 'POS') return 'pos'
  return ''
}

const itemsSummary = (order: Order): string =>
  order.items
    .map((i) => (i.loose ? `${i.name} ${Number(i.weight ?? i.est ?? 0).toFixed(2)}kg` : `${i.name} ×${i.qty}`))
    .join(' · ')

const store = useAppStore()

const channel = computed(() => store.orderChannel)
const filtered = computed(() => store.orders.filter((o) => channel.value === '全部' || o.channel === channel.value))
const lateCount = computed(
  () => store.orders.filter((o) => o.status !== '已完成' && o.promise <= '10:05').length,
)

const listOf = (status: OrderStatus) => filtered.value.filter((o) => o.status === status)

const pendingPick = computed(() => filtered.value.filter((o) => o.status === '待拣货').length)

const earliestPromise = computed(() => {
  const pending = filtered.value.filter((o) => o.status !== '已完成').map((o) => o.promise)
  return pending.length ? pending.sort()[0] : '—'
})

const confirmTarget = ref<{ order: Order; action: string; tip: string } | null>(null)

const cardClick = (o: Order) => {
  if (o.status === '待拣货') {
    store.openModal({ type: 'pick', no: o.no })
    return
  }
  if (o.status === '已完成') {
    store.openModal({ type: 'orderDetail', no: o.no })
    return
  }
  confirmTarget.value =
    o.status === '待打包'
      ? { order: o, action: '交接出库', tip: '交接后骑手接单，订单进入配送中，不可撤回。' }
      : { order: o, action: '确认送达', tip: '确认送达后订单完结并触发评价邀请，不可撤回。' }
}

const confirmAdvance = () => {
  if (!confirmTarget.value) return
  const no = confirmTarget.value.order.no
  confirmTarget.value = null
  store.advanceOrder(no)
}

const refreshTasks = async () => {
  await store.reloadOrders()
  store.showToast(`拣货任务已刷新：${pendingPick.value} 单待拣货，最早承诺 ${earliestPromise.value}`)
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">FULFILLMENT · BR-11 / BR-15 / BR-19</p>
        <h1 class="page-title">订单履约。</h1>
        <p class="page-desc">
          按承诺时间推进拣货、打包与交接；散称商品实称后差额多退少不补，拣货按近效期批次优先。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">最早承诺 <b>{{ earliestPromise }} 送达</b></div>
        <button class="btn btn-ghost" @click="refreshTasks">
          <Icon name="i-refresh" />
          刷新
        </button>
        <button class="btn btn-primary" @click="store.showToast('拣货汇总单已发送至打印机（演示）')">
          <Icon name="i-print" />
          打印拣货单
        </button>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="c in CHANNELS"
          :key="c"
          :class="['filter-chip', channel === c ? 'active' : '']"
          @click="store.setOrderChannel(c)"
        >
          {{ c === 'POS' ? '门店 POS' : c }}
        </button>
      </div>
      <div class="filter-tools">
        <span class="status-pill">
          <span class="dot" />
          承诺准时率 98.6%
        </span>
        <span class="status-pill warn">
          <span class="dot" />
          {{ lateCount }} 单临近超时
        </span>
      </div>
    </div>

    <div class="kanban">
      <section v-for="col in COLUMNS" :key="col.key" class="kanban-col">
        <div class="kanban-head">
          <div class="kanban-title">
            <span class="dot" />
            {{ col.key }}
          </div>
          <span class="kanban-count">{{ listOf(col.key).length }}</span>
        </div>
        <template v-if="listOf(col.key).length">
          <article v-for="o in listOf(col.key)" :key="o.no" :class="['order-card', channelClass(o.channel), col.cls]">
            <div class="oc-top">
              <span :class="['channel-badge', channelClass(o.channel)]">{{ o.channel }}</span>
              <span :class="['oc-promise', o.status !== '已完成' && o.promise <= '10:05' ? 'warn' : '']">
                <Icon name="i-clock" />
                承诺 {{ o.promise }}
              </span>
            </div>
            <div class="oc-customer">
              {{ o.customer }}
              <span>{{ o.memberLevel }} · {{ o.time }}</span>
            </div>
            <div class="oc-items">{{ itemsSummary(o) }}</div>
            <div class="oc-meta">
              <span class="fulfill">{{ o.fulfillment }}</span>
              <span class="amount">¥{{ money(o.amount) }}</span>
            </div>
            <button :class="['oc-action', col.primary ? 'primary' : '']" @click="cardClick(o)">{{ col.action }}</button>
          </article>
        </template>
        <div v-else class="kanban-empty">暂无{{ col.key }}订单</div>
      </section>
    </div>

    <ModalShell v-if="confirmTarget" :on-close="() => (confirmTarget = null)" width="min(460px,100%)">
      <ModalHead
        kicker="ORDER ACTION"
        :title="`确认${confirmTarget.action}？`"
        :sub="`订单 ${confirmTarget.order.no} · ${confirmTarget.order.customer}`"
        :on-close="() => (confirmTarget = null)"
      />
      <div class="modal-body">
        <div class="notice amber">
          <Icon name="i-warn" />
          <span>{{ confirmTarget.tip }}</span>
        </div>
      </div>
      <ModalFoot>
        <button class="btn btn-ghost" @click="confirmTarget = null">再想想</button>
        <button class="btn btn-primary" @click="confirmAdvance">确认{{ confirmTarget.action }}</button>
      </ModalFoot>
    </ModalShell>
  </section>
</template>