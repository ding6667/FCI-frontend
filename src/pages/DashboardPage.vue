<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { CountUp } from '@/components/Feedback.vue'
import Icon from '@/components/Icon.vue'
import { tint } from '@/lib/catalog'
import { fmtDateCN, money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'
import { useNow } from '@/hooks/useNow'
import { biDashboard, queryMetric } from '@/api/biz/fin'
import { IS_API_MODE } from '@/api/env'

const router = useRouter()
const now = useNow(30_000)
const store = useAppStore()

type DashRec = Record<string, unknown>
const dash = ref<DashRec>({})
const dashError = ref('')
const metricVal = ref<unknown>(null)
const todayDate = () => { const d = new Date(); const p = (n: number) => String(n).padStart(2, '0'); return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}` }
const loadDashboard = async () => {
  if (!IS_API_MODE || !store.can('fin:bi:view')) return
  dashError.value = ''
  try {
    const sid = Number(store.currentStoreId) || 1
    dash.value = ((await biDashboard({ statDate: todayDate(), storeId: sid })) as DashRec) ?? {}
    try { metricVal.value = await queryMetric('BI001', { dateFrom: todayDate(), dateTo: todayDate(), storeId: sid }) } catch { /* 指标可选，失败不阻断看板 */ }
  } catch (e) {
    dash.value = {}
    dashError.value = (e as Error).message
    store.showToast(`看板数据加载失败：${dashError.value}`, true)
  }
}
onMounted(loadDashboard)
const saleAmount = computed(() => Number(dash.value.saleAmount || 0))
const orderCount = computed(() => Number(dash.value.orderCount || 0))
const avgTicket = computed(() => (orderCount.value ? saleAmount.value / orderCount.value : 0))
const wasteAmount = computed(() => Number(dash.value.wasteAmount || 0))
const wasteRate = computed(() => (saleAmount.value ? (wasteAmount.value / saleAmount.value) * 100 : 0))
const memberRatio = computed(() => Number(dash.value.memberOrderRatio || 0))

const pendingExpiry = computed(() => store.batches.filter((b) => b.status === '待处置'))
const inFlight = computed(() => store.orders.filter((o) => o.status !== '已完成'))
/** 待拣 + 待打包，与导航角标口径一致 */
const pickable = computed(() => store.orders.filter((o) => o.status === '待拣货' || o.status === '待打包'))
const lowStock = computed(() =>
  store.inventory.filter((i) => {
    const avail = Math.round((i.onHand - i.locked) * 100) / 100
    return avail > 0 && avail < i.safety
  }),
)

const greet = computed(() => {
  const h = now.value.getHours()
  if (h >= 5 && h < 12) return '早上好'
  return h < 18 ? '下午好' : '晚上好'
})
const expiryList = computed(() => [...pendingExpiry.value].sort((a, b) => a.remain - b.remain).slice(0, 4))
const queue = computed(() =>
  [...inFlight.value].sort((a, b) => a.promise.localeCompare(b.promise)).slice(0, 4),
)

const channelCls = (channel: string) => (channel === '美团' ? 'mt' : channel === '饿了么' ? 'ele' : '')
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">DASHBOARD · {{ fmtDateCN(now) }} · A 班</p>
        <h1 class="page-title">{{ greet }}，{{ store.employee.name || '店员' }}</h1>
        <p class="page-desc">
          今天有 <b>{{ pickable.length }}</b> 单待拣、<b>{{ pendingExpiry.length }}</b> 个临期批次需要处置；06:00
          到仓的丹东草莓已上架。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">营业中 <b>07:00 — 22:00</b></div>
        <button class="btn btn-ghost" @click="router.push('/app/expiry')">临期处置</button>
        <button class="btn btn-primary" @click="router.push('/app/pos')">
          <Icon name="i-pos" />
          开始收银
        </button>
      </div>
    </div>

    <div v-if="dashError" class="notice amber" style="margin-bottom:10px"><Icon name="i-warn" /><span>看板数据加载失败，已展示兜底：{{ dashError }}</span></div>

    <!-- 工作台下的四个作业系统入口：与侧栏「工作台」展开的二级项一一对应 -->
    <div class="subsys-row" aria-label="工作台二级系统">

      <div class="subsys-lead">
        <b>SUBSYSTEMS</b>
        <span>工作台二级</span>
      </div>
      <button class="subsys-card" @click="router.push('/app/pos')">
        <span class="s-icon">
          <Icon name="i-pos" />
        </span>
        <span class="s-text">
          <b>收银台</b>
          <span class="s-meta">称重 · 收款 · 挂单</span>
        </span>
        <span class="s-count">A01</span>
      </button>
      <button class="subsys-card" @click="router.push('/app/expiry')">
        <span class="s-icon">
          <Icon name="i-expiry" />
        </span>
        <span class="s-text">
          <b>临期处置</b>
          <span class="s-meta">折价 · 报损 · 退供</span>
        </span>
        <span class="s-count">{{ pendingExpiry.length }} 批</span>
      </button>
      <button class="subsys-card" @click="router.push('/app/orders')">
        <span class="s-icon">
          <Icon name="i-orders" />
        </span>
        <span class="s-text">
          <b>订单履约</b>
          <span class="s-meta">拣货 · 打包 · 交接</span>
        </span>
        <span class="s-count">{{ pickable.length }} 单</span>
      </button>
      <button class="subsys-card" @click="router.push('/app/inventory')">
        <span class="s-icon">
          <Icon name="i-stock" />
        </span>
        <span class="s-text">
          <b>库存批次</b>
          <span class="s-meta">在库 · 效期 · 周转</span>
        </span>
        <span class="s-count">{{ store.inventory.length }} 品</span>
      </button>
    </div>

    <div class="kpi-grid">
      <article class="kpi-card">
        <div class="kpi-label">
          今日销售额
          <Icon name="i-tag" />
        </div>
        <div class="kpi-value">
          <small>¥</small>
          <span><CountUp :value="saleAmount" :decimals="2" /></span>
        </div>
        <div class="kpi-foot"><span class="delta">BI</span> fin/bi/dashboard 实时</div>
        <svg class="kpi-spark" viewBox="0 0 72 26">
          <polyline points="0,20 10,17 20,18 30,12 40,14 50,8 61,10 72,3" fill="none" stroke="#2F6B49" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </article>
      <article class="kpi-card">
        <div class="kpi-label">
          今日订单数
          <Icon name="i-receipt" />
        </div>
        <div class="kpi-value">
          <span><CountUp :value="orderCount" /></span>
          <span class="unit">单</span>
        </div>
        <div class="kpi-foot"><span class="delta">会员占比</span> {{ memberRatio.toFixed(0) }}%</div>
        <svg class="kpi-spark" viewBox="0 0 72 26">
          <polyline points="0,18 10,19 20,13 30,15 40,10 50,12 61,7 72,8" fill="none" stroke="#E1591F" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </article>
      <article class="kpi-card">
        <div class="kpi-label">
          平均客单价
          <Icon name="i-members" />
        </div>
        <div class="kpi-value">
          <small>¥</small>
          <span><CountUp :value="avgTicket" :decimals="2" /></span>
        </div>
        <div class="kpi-foot"><span class="delta">客单价</span> 会员单占比 {{ memberRatio.toFixed(1) }}%</div>
        <svg class="kpi-spark" viewBox="0 0 72 26">
          <polyline points="0,16 10,12 20,15 30,9 40,13 50,7 61,9 72,5" fill="none" stroke="#D69B22" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </article>
      <article class="kpi-card">
        <div class="kpi-label">
          今日损耗率
          <Icon name="i-expiry" />
        </div>
        <div class="kpi-value">
          <span><CountUp :value="wasteRate" :decimals="1" /></span>
          <span class="unit">%</span>
        </div>
        <div class="kpi-foot"><span class="delta">损耗额</span> ¥{{ wasteAmount.toFixed(2) }}</div>
        <svg class="kpi-spark" viewBox="0 0 72 26">
          <polyline points="0,7 10,8 20,6 30,12 40,10 50,14 61,15 72,17" fill="none" stroke="#1B2A20" stroke-width="1.6" stroke-linecap="round" />
        </svg>
      </article>
    </div>

    <div class="dash-grid">
      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title"><em>01</em>今日销售 · 每小时</div>
            <div class="panel-sub">销售额按订单支付时间聚合 · 数据截至 10:03 · 含 POS 与线上渠道</div>
          </div>
          <div class="chart-legend">
            <i />
            销售额
            <i class="dash" />
            订单数
          </div>
        </div>
        <div class="chart-wrap">
          <svg class="chart-svg" viewBox="0 0 800 250" role="img" aria-label="今日销售曲线">
            <defs>
              <linearGradient id="area" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0" stop-color="#2F6B49" stop-opacity=".24" />
                <stop offset="1" stop-color="#2F6B49" stop-opacity="0" />
              </linearGradient>
            </defs>
            <g stroke="#E3E6E1" stroke-width="1">
              <line x1="48" y1="18" x2="780" y2="18" />
              <line x1="48" y1="70" x2="780" y2="70" />
              <line x1="48" y1="122" x2="780" y2="122" />
              <line x1="48" y1="174" x2="780" y2="174" />
              <line x1="48" y1="226" x2="780" y2="226" />
            </g>
            <g fill="#7B8578" font-family="Bahnschrift,sans-serif" font-size="8">
              <text x="8" y="21">6k</text>
              <text x="8" y="73">4k</text>
              <text x="8" y="125">2k</text>
              <text x="8" y="177">1k</text>
              <text x="8" y="229">0</text>
              <text x="48" y="244">08:00</text>
              <text x="196" y="244">10:00</text>
              <text x="344" y="244">12:00</text>
              <text x="492" y="244">14:00</text>
              <text x="640" y="244">16:00</text>
              <text x="756" y="244">18:00</text>
            </g>
            <path d="M48 196 L120 182 L192 188 L264 150 L336 162 L408 120 L480 128 L552 96 L624 108 L696 70 L780 82 L780 226 L48 226Z" fill="url(#area)" />
            <path d="M48 196 L120 182 L192 188 L264 150 L336 162 L408 120 L480 128 L552 96 L624 108 L696 70 L780 82" fill="none" stroke="#2F6B49" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round" />
            <circle cx="780" cy="82" r="4" fill="#2F6B49" stroke="#FFFFFF" stroke-width="2" />
            <path d="M48 208 L120 198 L192 204 L264 180 L336 188 L408 160 L480 168 L552 142 L624 152 L696 124 L780 132" fill="none" stroke="#CBD0CA" stroke-width="1.4" stroke-dasharray="4 5" />
            <g fill="#7B8578" font-family="Bahnschrift,sans-serif" font-size="8">
              <text x="318" y="34">¥12,486.50</text>
            </g>
          </svg>
        </div>
        <div class="panel-foot">
          <span>早高峰 10:00–11:00 · 销售额 ¥3,240</span>
          <span>口径版本 v1 · 与 BI 指标一致</span>
        </div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title"><em>02</em>晨会三件事</div>
            <div class="panel-sub">按优先级排好，三分钟能过完</div>
          </div>
        </div>
        <div class="morning-list">
          <button class="morning-item" @click="router.push('/app/expiry')">
            <span class="morning-icon"><Icon name="i-expiry" /></span>
            <span class="morning-main">
              <b>临期批次待处置</b>
              <span>批次 B20261028-03 剩余 2 天</span>
            </span>
            <span class="morning-count">{{ pendingExpiry.length }}<small>批</small></span>
            <span class="morning-arrow"><Icon name="i-chevron" /></span>
          </button>
          <button class="morning-item" @click="router.push('/app/inventory')">
            <span class="morning-icon"><Icon name="i-stock" /></span>
            <span class="morning-main">
              <b>低库存 SKU</b>
              <span>阳光玫瑰 · 蓝莓低于安全线</span>
            </span>
            <span class="morning-count">{{ lowStock.length }}<small>品</small></span>
            <span class="morning-arrow"><Icon name="i-chevron" /></span>
          </button>
          <button class="morning-item" @click="router.push('/app/orders')">
            <span class="morning-icon"><Icon name="i-orders" /></span>
            <span class="morning-main">
              <b>待拣货订单</b>
              <span>最早承诺 10:25 送达</span>
            </span>
            <span class="morning-count">{{ pickable.length }}<small>单</small></span>
            <span class="morning-arrow"><Icon name="i-chevron" /></span>
          </button>
        </div>
        <div class="panel-foot">
          <span>晨会 07:45 · 由值班店长主持</span>
          <button class="action-link" @click="store.showToast('晨会已记录：临期批次按 7 折优先出库')">标记已过</button>
        </div>
      </section>
    </div>

    <div class="dash-grid-2" :style="{ marginTop: '14px' }">
      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title"><em>03</em>临期批次清单</div>
            <div class="panel-sub">按剩余效期升序 · 建议动作依据品类阈值与成本线</div>
          </div>
          <div class="panel-actions">
            <button class="btn btn-ghost btn-sm" @click="router.push('/app/expiry')">
              全部批次 <Icon name="i-arrow" />
            </button>
          </div>
        </div>
        <table v-if="expiryList.length" class="mini-table">
          <thead>
            <tr>
              <th>商品 / 批次</th>
              <th>剩余</th>
              <th>在库</th>
              <th>售价</th>
              <th style="text-align: right">处置</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="b in expiryList" :key="b.id">
              <td>
                <div class="mini-prod">
                  <span class="thumb" :style="{ background: tint(b.icon) }"><Icon :name="`fruit-${b.icon}`" /></span>
                  <div>
                    <b>{{ b.name }}</b>
                    <span>{{ b.batch }}</span>
                  </div>
                </div>
              </td>
              <td><span :class="['remain', b.remain <= 1 ? 'danger' : 'warn']">{{ b.remain }} 天</span></td>
              <td><span class="num">{{ b.stock }} {{ b.unit }}</span></td>
              <td><span class="num">¥{{ money(b.price) }}</span></td>
              <td style="text-align: right">
                <button class="btn btn-ghost btn-sm" @click="store.openModal({ type: 'batch', id: b.id, mode: 'discount' })">去处置</button>
              </td>
            </tr>
          </tbody>
        </table>
        <div v-else class="table-empty">今日临期批次已全部处置完成</div>
        <div class="panel-foot">
          <span>临期折价不与会员价叠加</span>
          <span>扫描任务每 15 分钟刷新</span>
        </div>
      </section>

      <section class="panel">
        <div class="panel-head">
          <div>
            <div class="panel-title"><em>04</em>履约排队</div>
            <div class="panel-sub">按承诺时间升序，超时标红</div>
          </div>
          <div class="panel-actions">
            <button class="btn btn-ghost btn-sm" @click="router.push('/app/orders')">去履约 <Icon name="i-arrow" /></button>
          </div>
        </div>
        <div class="queue-list">
          <template v-if="queue.length">
            <div v-for="o in queue" :key="o.no" class="queue-item">
              <span :class="['queue-channel', channelCls(o.channel)]">{{ o.channel }}</span>
              <span class="queue-main">
                <b>{{ o.customer }} · {{ o.items.length }} 件</b>
                <span>{{ o.items.map((i) => i.name).join(' · ') }}</span>
              </span>
              <span :class="['queue-time', o.promise <= '10:05' ? 'late' : '']">{{ o.promise }}</span>
            </div>
          </template>
          <div v-else class="table-empty">履约队列已清空</div>
        </div>
        <div class="panel-foot">
          <span>{{ inFlight.length }} 单在途 · 平均拣货 6 分钟</span>
          <span>承诺准时率 98.6%</span>
        </div>
      </section>
    </div>

    <div class="quick-strip">
      <button class="quick-btn" @click="router.push('/app/pos')">
        <span class="q-icon"><Icon name="i-scale" /></span>
        <span>
          <b>散称称重</b>
          <span>电子秤 03 · 直接进单</span>
        </span>
        <span class="q-arrow"><Icon name="i-arrow" /></span>
      </button>
      <button class="quick-btn" @click="router.push('/app/expiry')">
        <span class="q-icon"><Icon name="i-tag" /></span>
        <span>
          <b>临期折价</b>
          <span>一品一策 · 成本保护</span>
        </span>
        <span class="q-arrow"><Icon name="i-arrow" /></span>
      </button>
      <button class="quick-btn" @click="router.push('/app/orders')">
        <span class="q-icon"><Icon name="i-box" /></span>
        <span>
          <b>拣货任务</b>
          <span>4 单待拣 · 最早 10:25</span>
        </span>
        <span class="q-arrow"><Icon name="i-arrow" /></span>
      </button>
      <button class="quick-btn" @click="store.openModal({ type: 'shift' })">
        <span class="q-icon"><Icon name="i-shift" /></span>
        <span>
          <b>交班日结</b>
          <span>备用金 ¥500 · 差异归零</span>
        </span>
        <span class="q-arrow"><Icon name="i-arrow" /></span>
      </button>
    </div>
  </section>
</template>