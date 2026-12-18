<script setup lang="ts">
import { ref, computed, nextTick, onMounted, onUnmounted, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import { PRODUCTS } from '@/data/mock'
import ProductGrid from '@/features/pos/ProductGrid.vue'
import TicketPanel from '@/features/pos/TicketPanel.vue'
import WeighCard from '@/features/pos/WeighCard.vue'
import { productById } from '@/lib/pricing'
import { useAppStore } from '@/store/useAppStore'

const CATEGORIES = ['全部', ...Array.from(new Set(PRODUCTS.map((p) => p.cat)))]

const store = useAppStore()
const searchRef = ref<HTMLInputElement | null>(null)
const weighRef = ref<InstanceType<typeof WeighCard> | null>(null)
const searchText = ref('')

const category = computed(() => store.posCategory)

const startPayment = () => {
  if (!store.posLines.length) {
    store.showToast('购物单为空，先加点商品', true)
    return
  }
  store.openModal({ type: store.posPay === 'cash' ? 'cash' : 'scan' })
}

/** 快捷键：F2 收款 / F3 聚焦搜索 / F4 挂单，与设计稿标注一致 */
const onKey = (e: KeyboardEvent) => {
  if (store.modal) return
  if (e.key === 'F2') {
    e.preventDefault()
    startPayment()
  }
  if (e.key === 'F3') {
    e.preventDefault()
    searchRef.value?.focus()
  }
  if (e.key === 'F4') {
    e.preventDefault()
    store.holdTicket()
  }
}
onMounted(() => {
  window.addEventListener('keydown', onKey)
  // 打开收银台即聚焦搜索框，扫码枪/USB 即插即用，无需先点一下
  nextTick(() => searchRef.value?.focus())
})
onUnmounted(() => window.removeEventListener('keydown', onKey))

// 收款完成关闭小票后，光标自动回到搜索框，直接扫下一单
watch(
  () => store.modal?.type,
  (next, prev) => {
    if (prev === 'receipt' && !next) nextTick(() => searchRef.value?.focus())
  },
)

const handlePick = (pid: string) => {
  const p = productById(pid)
  if (!p) return
  if (String(p.stock).startsWith('0')) {
    store.showToast('该商品门店缺货，已生成补货建议', true)
    return
  }
  if (p.loose) {
    store.setCurrentLoose(pid)
    weighRef.value?.focusGross()
    store.showToast(`请将「${p.name}」放上电子秤，确认毛重后加入清单`)
    return
  }
  store.addLine(pid, 1)
  store.showToast(`${p.name} ×1 已加入清单`)
}

const onSearchInput = (e: Event) => {
  const v = (e.target as HTMLInputElement).value
  searchText.value = v
  store.setPosSearch(v)
}

const searchMatches = computed(() => {
  const kw = searchText.value.trim().toLowerCase()
  if (!kw) return []
  return PRODUCTS.filter(
    (p) => p.barcode === kw || p.pinyin.includes(kw) || p.name.toLowerCase().includes(kw),
  )
})

/** 扫码枪回车：条码精确命中或唯一匹配时直接加购，不用再点商品卡片 */
const onSearchEnter = () => {
  const kw = searchText.value.trim()
  if (!kw) return
  const exact = PRODUCTS.find((p) => p.barcode === kw)
  const target = exact ?? (searchMatches.value.length === 1 ? searchMatches.value[0] : null)
  if (!target) {
    store.showToast(
      searchMatches.value.length
        ? '匹配到多个商品，请点选，或继续扫完整条码'
        : `未找到「${kw}」对应商品，请核对条码后重扫`,
      true,
    )
    return
  }
  handlePick(target.id)
  searchText.value = ''
  store.setPosSearch('')
}
</script>

<template>
  <section class="page active">
    <div class="pos-head">
      <div>
        <p class="eyebrow">COUNTER · {{ store.storeName }} · {{ store.employee.name || '当班收银' }}</p>
        <h1 class="page-title">收银台。</h1>
        <p class="page-desc">称重 → 识别会员 → 优惠计算 → 收款 → 出小票。离线现金可收，联网后自动补传。</p>
      </div>
      <div class="pos-status">
        <span class="status-pill">
          <span class="dot" />
          电子秤 03 已检定
        </span>
        <span class="status-pill">
          <span class="dot" />
          小票机在线
        </span>
        <span class="status-pill warn">
          <span class="dot" />
          近效期优先
        </span>
      </div>
    </div>

    <div class="pos-grid">
      <div class="pos-left">
        <div class="pos-toolbar">
          <div class="search-field pos-search">
            <Icon name="i-search" />
            <input
              ref="searchRef"
              class="field"
              placeholder="扫码枪扫描 / 输入条码或商品名"
              :value="searchText"
              @input="onSearchInput"
              @keydown.enter.prevent="onSearchEnter"
            />
          </div>
          <div class="pos-cats">
            <button
              v-for="c in CATEGORIES"
              :key="c"
              :class="['cat-chip', category === c ? 'active' : '']"
              @click="store.setPosCategory(c)"
            >
              {{ c }}
            </button>
          </div>
          <span class="scan-hint">
            <span class="kbd">F3</span> 聚焦搜索
          </span>
        </div>

        <WeighCard ref="weighRef" />
        <ProductGrid @pick="handlePick" />
      </div>

      <TicketPanel @start-payment="startPayment" />
    </div>
  </section>
</template>