<script setup lang="ts">
import { computed } from 'vue'
import Icon from '@/components/Icon.vue'
import { tint } from '@/lib/catalog'
import { money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

const FILTERS = [
  { key: '全部', label: '全部' },
  { key: '24h', label: '24 小时内' },
  { key: '48h', label: '48 小时内' },
  { key: '3d', label: '3 天内' },
]

const RULES = [
  { no: '01', title: '临期阈值：', text: '剩余效期 ≤ 品类阈值（水果默认 2 天）触发预警。' },
  { no: '02', title: '阶梯折价：', text: '按剩余效期落档，7 折 / 5 折；同批次只取一档。' },
  { no: '03', title: '成本保护线：', text: '折后价低于成本价时需店长审批，审批通过才可生效。' },
  { no: '04', title: '不叠加：', text: '临期折价不与会员价、券折扣叠加，取对顾客最优的一档。' },
  { no: '05', title: '可追溯：', text: '折价写价格计划，报损写损耗台账，动作与操作人留痕。' },
]

const store = useAppStore()

const filter = computed(() => store.expiryFilter)
const pending = computed(() => store.batches.filter((b) => b.status === '待处置'))
const urgent = computed(() => pending.value.filter((b) => b.remain <= 1))
const loss = computed(() => pending.value.reduce((s, b) => s + b.stock * b.price * 0.3, 0))

const countOf = (key: string) => {
  if (key === '24h') return store.batches.filter((b) => b.remain <= 1).length
  if (key === '48h') return store.batches.filter((b) => b.remain <= 2).length
  if (key === '3d') return store.batches.filter((b) => b.remain <= 3).length
  return store.batches.length
}

const list = computed(() =>
  store.batches
    .filter((b) => {
      if (filter.value === '24h') return b.remain <= 1
      if (filter.value === '48h') return b.remain <= 2
      if (filter.value === '3d') return b.remain <= 3
      return true
    })
    .sort((a, b) => a.remain - b.remain),
)

const openEarliest = () => {
  const b = [...pending.value].sort((x, y) => x.remain - y.remain)[0]
  if (!b) {
    store.showToast('今日临期批次已全部处置')
    return
  }
  store.openModal({ type: 'batch', id: b.id, mode: 'discount' })
}

const refreshList = () =>
  store.showToast(`临期清单已刷新：待处置 ${pending.value.length} 批，24 小时内到期 ${urgent.value.length} 批`)

const statusCls = (status: string) =>
  status === '待处置' ? 'tag-amber' : status === '已报损' ? 'tag-red' : 'tag-green'
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">EXPIRY CONTROL · BR-05 / BR-13 / BR-14</p>
        <h1 class="page-title">临期处置。</h1>
        <p class="page-desc">
          按剩余效期分档处置，折后价不得低于成本保护线；低于成本线的折价需店长审批后生效。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">扫描任务 <b>06:30 已执行</b></div>
        <button class="btn btn-ghost" @click="refreshList">
          <Icon name="i-refresh" />
          刷新清单
        </button>
        <button class="btn btn-primary" @click="openEarliest">处置最早批次</button>
      </div>
    </div>

    <div class="expiry-stat-row">
      <div class="expiry-stat amber">
        <span>待处置批次</span>
        <b>{{ pending.length }}<small>批</small></b>
      </div>
      <div class="expiry-stat red">
        <span>24 小时内到期</span>
        <b>{{ urgent.length }}<small>批</small></b>
      </div>
      <div class="expiry-stat green">
        <span>预计折让金额</span>
        <b>¥{{ Math.round(loss).toLocaleString('zh-CN') }}<small>预估</small></b>
      </div>
    </div>

    <div class="expiry-layout">
      <div class="expiry-main">
        <div class="filter-row">
          <div class="filter-chips">
            <button
              v-for="f in FILTERS"
              :key="f.key"
              :class="['filter-chip', filter === f.key ? 'active' : '']"
              @click="store.setExpiryFilter(f.key)"
            >
              {{ f.label }}
              <span>{{ countOf(f.key) }}</span>
            </button>
          </div>
          <div class="filter-tools">
            <button class="btn btn-ghost btn-sm" @click="store.showToast('已导出临期清单 CSV（演示）')">
              <Icon name="i-receipt" />
              导出清单
            </button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>批次 / 商品</th>
                <th>剩余效期</th>
                <th>在库</th>
                <th>售价 / 成本线</th>
                <th>建议动作</th>
                <th>状态</th>
                <th style="text-align: right">操作</th>
              </tr>
            </thead>
            <tbody>
              <template v-if="list.length">
                <tr v-for="b in list" :key="b.id">
                  <td>
                    <div class="table-prod">
                      <span class="thumb" :style="{ background: tint(b.icon) }"><Icon :name="`fruit-${b.icon}`" /></span>
                      <div>
                        <b>{{ b.name }}</b>
                        <span>{{ b.batch }}</span>
                      </div>
                    </div>
                  </td>
                  <td>
                    <span :class="['remain-badge', b.remain <= 1 ? 'critical' : '']">{{ b.remain }} 天</span>
                  </td>
                  <td>
                    <span class="num">{{ b.stock }}</span>
                    <span class="sub">{{ b.unit }}</span>
                  </td>
                  <td>
                    <span class="num">¥{{ money(b.price) }}</span>
                    <span class="sub">成本 ¥{{ money(b.cost) }}</span>
                  </td>
                  <td>
                    <span :class="['tag', b.suggest.includes('审批') ? 'tag-red' : 'tag-soft']">{{ b.suggest }}</span>
                  </td>
                  <td><span :class="['tag', statusCls(b.status)]">{{ b.status }}</span></td>
                  <td>
                    <div class="row-actions">
                      <template v-if="b.status === '待处置'">
                        <button class="action-link" @click="store.openModal({ type: 'batch', id: b.id, mode: 'discount' })">折价</button>
                        <button class="action-link warn" @click="store.openModal({ type: 'batch', id: b.id, mode: 'cut' })">转果切</button>
                        <button class="action-link red" @click="store.openModal({ type: 'batch', id: b.id, mode: 'waste' })">报损</button>
                      </template>
                      <span v-else-if="b.status === '审批中'" class="status-text amber">待审批 · 留痕</span>
                      <span v-else class="status-text muted">已处置 · 留痕</span>
                    </div>
                  </td>
                </tr>
              </template>
              <tr v-else>
                <td :colspan="7">
                  <div class="table-empty">该筛选条件下没有批次</div>
                </td>
              </tr>
            </tbody>
          </table>
          <div class="table-foot">
            <span>共 <b>{{ list.length }}</b> 个批次 · 按剩余效期升序</span>
            <span>折价 / 报损均写入损耗台账</span>
          </div>
        </div>
      </div>

      <aside class="expiry-side">
        <div class="side-card">
          <div class="side-card-head">处置口径 <Icon name="i-shield" /></div>
          <div class="side-card-body">
            <div class="rule-list">
              <div v-for="r in RULES" :key="r.no" class="rule-item">
                <em>{{ r.no }}</em>
                <span>
                  <b>{{ r.title }}</b>
                  {{ r.text }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <div class="side-card">
          <div class="side-card-head">处置记录 <Icon name="i-clock" /></div>
          <div class="side-card-body">
            <div class="log-list">
              <div v-for="(l, idx) in store.expiryLogs.slice(0, 6)" :key="`${l.time}-${idx}`" class="log-item">
                <time>{{ l.time }}</time>
                <div>
                  <b>{{ l.title }}</b>
                  {{ l.by }}
                </div>
              </div>
            </div>
          </div>
        </div>
      </aside>
    </div>
  </section>
</template>