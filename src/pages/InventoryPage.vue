<script setup lang="ts">
import { ref, computed } from 'vue'
import Icon from '@/components/Icon.vue'
import { inventoryStatus, replenishQty } from '@/features/inventory/modals.vue'
import { tint } from '@/lib/catalog'
import { demoNow, formatQty, round2 } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

const FILTERS = ['全部', '低库存', '临期', '缺货']

const stamp = () => {
  const d = demoNow()
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const store = useAppStore()
const keyword = ref('')
const syncedAt = ref(stamp())

const syncChannels = () => {
  syncedAt.value = stamp()
  store.showToast(`渠道可售量已同步：小程序 / 美团 / 饿了么 · ${syncedAt.value}`)
}

const filter = computed(() => store.inventoryFilter)

const kw = computed(() => keyword.value.trim().toLowerCase())
const nearBatches = computed(
  () => new Set(store.batches.filter((b) => b.status === '待处置').map((b) => b.batch)),
)
const list = computed(() =>
  store.inventory.filter((row) => {
    const st = inventoryStatus(row)
    const filterOK =
      filter.value === '全部' ||
      (filter.value === '低库存' && st === '偏紧') ||
      (filter.value === '缺货' && st === '缺货') ||
      (filter.value === '临期' && nearBatches.value.has(row.batch))
    const kwOK =
      !kw.value || row.name.toLowerCase().includes(kw.value) || row.batch.toLowerCase().includes(kw.value)
    return filterOK && kwOK
  }),
)

const lowCount = computed(() => store.inventory.filter((i) => inventoryStatus(i) === '偏紧').length)
const shortCount = computed(() => store.inventory.filter((i) => inventoryStatus(i) === '缺货').length)
const nearExpiry = computed(() => nearBatches.value.size)
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">INVENTORY · BR-03 / BR-10 / BR-18</p>
        <h1 class="page-title">库存批次。</h1>
        <p class="page-desc">
          以「SKU + 批次 + 库位」为最小单位；可用量 = 在库量 − 锁定量，任何操作不产生负库存。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">最近同步 <b>{{ syncedAt }}</b></div>
        <button class="btn btn-ghost" @click="syncChannels">
          <Icon name="i-refresh" />
          同步渠道
        </button>
        <button class="btn btn-primary" @click="store.openModal({ type: 'batchTrace', id: 'i1' })">
          <Icon name="i-stock" />
          查看批次
        </button>
      </div>
    </div>

    <div class="stock-stat-grid">
      <div class="stock-stat">
        <div class="ss-icon"><Icon name="i-stock" /></div>
        <div>
          <b>128</b>
          <span>在库 SKU</span>
        </div>
      </div>
      <div class="stock-stat warn">
        <div class="ss-icon"><Icon name="i-warn" /></div>
        <div>
          <b>{{ lowCount }}</b>
          <span>低库存 SKU</span>
        </div>
      </div>
      <div class="stock-stat amber">
        <div class="ss-icon"><Icon name="i-expiry" /></div>
        <div>
          <b>{{ nearExpiry }}</b>
          <span>临期批次</span>
        </div>
      </div>
      <div class="stock-stat red">
        <div class="ss-icon"><Icon name="i-box" /></div>
        <div>
          <b>{{ shortCount }}</b>
          <span>缺货 SKU</span>
        </div>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="f in FILTERS"
          :key="f"
          :class="['filter-chip', filter === f ? 'active' : '']"
          @click="store.setInventoryFilter(f)"
        >
          {{ f }}
        </button>
      </div>
      <div class="filter-tools">
        <div class="search-field" :style="{ width: '230px' }">
          <Icon name="i-search" />
          <input class="field" placeholder="搜索商品 / 批次号" v-model="keyword" />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>商品 / 批次</th>
            <th>在库</th>
            <th>锁定</th>
            <th>可用量</th>
            <th>安全线</th>
            <th>渠道可售</th>
            <th>状态</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="list.length">
            <tr v-for="row in list" :key="row.id">
              <td>
                <div class="table-prod">
                  <span class="thumb" :style="{ background: tint(row.icon) }"><Icon :name="`fruit-${row.icon}`" /></span>
                  <div>
                    <b>{{ row.name }}</b>
                    <span>{{ row.batch }}</span>
                  </div>
                </div>
              </td>
              <td><span class="num">{{ formatQty(row.onHand) }} {{ row.unit }}</span></td>
              <td><span class="num">{{ formatQty(row.locked) }}</span></td>
              <td>
                <span
                  :class="[
                    'num',
                    round2(row.onHand - row.locked) <= 0
                      ? 'qty-low'
                      : round2(row.onHand - row.locked) < row.safety
                        ? 'qty-warn'
                        : 'qty-ok',
                  ]"
                >
                  {{ formatQty(round2(row.onHand - row.locked)) }} {{ row.unit }}
                </span>
              </td>
              <td>
                <div class="stock-health">
                  <span class="mini-bar">
                    <i
                      :style="{ width: `${Math.max(0, Math.min(100, Math.round((round2(row.onHand - row.locked) / (row.safety || 1)) * 100)))}%` }"
                      :class="inventoryStatus(row) === '缺货' ? 'danger' : inventoryStatus(row) === '正常' ? '' : 'warn'"
                    />
                  </span>
                  <span>{{ row.safety }}</span>
                </div>
              </td>
              <td>
                <div class="channel-matrix">
                  <span class="channel-mini">小程序 <b>{{ row.channel.mp }}</b></span>
                  <span class="channel-mini">美团 <b>{{ row.channel.mt }}</b></span>
                  <span class="channel-mini">饿了么 <b>{{ row.channel.ele }}</b></span>
                </div>
                <span class="sub">
                  <span :class="['sync-dot', row.sync === '待同步' ? 'wait' : '']" />
                  {{ row.sync }}
                  {{ row.transit ? ` · 在途 ${row.transit}` : '' }}
                </span>
              </td>
              <td>
                <span
                  :class="[
                    'tag',
                    inventoryStatus(row) === '缺货' ? 'tag-red' : inventoryStatus(row) === '偏紧' ? 'tag-amber' : 'tag-green',
                  ]"
                >
                  {{ inventoryStatus(row) }}
                </span>
              </td>
              <td>
                <div class="row-actions">
                  <button v-if="replenishQty(row) > 0" class="action-link" @click="store.openModal({ type: 'replenish', id: row.id })">
                    补货 {{ replenishQty(row) }}
                  </button>
                  <button class="action-link" @click="store.openModal({ type: 'batchTrace', id: row.id })">明细</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="8">
              <div class="table-empty">没有匹配的库存批次</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>共 <b>{{ list.length }}</b> 条 · 可用量强一致，不允许负库存；渠道同步延迟 ≤ 1 分钟</span>
        <span>在途与锁定分列，防止“有货卖不出”误判</span>
      </div>
    </div>
  </section>
</template>