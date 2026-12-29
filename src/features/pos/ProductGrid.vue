<script setup lang="ts">
import { computed, reactive } from 'vue'
import Icon from '@/components/Icon.vue'
import { tint } from '@/lib/catalog'
import { useAppStore } from '@/store/useAppStore'
import type { Product } from '@/types'

const emit = defineEmits<{ (e: 'pick', pid: string): void }>()
const store = useAppStore()

/** 商品主图加载失败（如无图/网络异常）时回退 icon 对应的水果 SVG 插画 */
const photoFailed = reactive<Record<string, boolean>>({})
const markFailed = (id: string) => {
  photoFailed[id] = true
}

const list = computed(() =>
  store.products.filter((p) => {
    const catOK = store.posCategory === '全部' || p.cat === store.posCategory
    const kwOK =
      !store.posSearch ||
      p.name.toLowerCase().includes(store.posSearch) ||
      p.pinyin.includes(store.posSearch) ||
      p.barcode.includes(store.posSearch)
    return catOK && kwOK
  }),
)

const isSoldOut = (p: Product) => String(p.stock).startsWith('0')
</script>

<template>
  <div
    v-if="!list.length"
    class="table-empty"
    :style="{
      gridColumn: '1/-1',
      background: 'var(--surface)',
      border: '1px dashed var(--line-strong)',
      borderRadius: '9px',
    }"
  >
    没有匹配的商品，换个关键词或分类试试。
  </div>

  <div v-else class="pos-grid-products">
    <article
      v-for="p in list"
      :key="p.id"
      class="pos-product"
      @click="emit('pick', p.id)"
      :style="isSoldOut(p) ? { opacity: 0.58 } : undefined"
    >
      <div class="pp-art" :style="{ background: tint(p.icon) }">
        <img
          v-if="p.image && !photoFailed[p.id]"
          class="pp-photo"
          :src="p.image"
          :alt="p.name"
          @error="markFailed(p.id)"
        />
        <Icon v-else :name="`fruit-${p.icon}`" />
        <span class="pp-type">{{ p.loose ? '散称' : p.cat }}</span>
        <span v-if="p.nearExpiry" class="pp-remain">临期 {{ p.remain }} 天</span>
      </div>
      <div class="pp-body">
        <div class="pp-name">{{ p.name }}</div>
        <div class="pp-meta">
          <span class="pp-price"><small>¥</small>{{ p.price.toFixed(1) }}<small>/{{ p.loose ? '500g' : '件' }}</small></span>
          <span class="pp-stock">{{ p.stock }}<br />{{ p.loose ? '点击称重' : '现货' }}</span>
        </div>
      </div>
      <span class="pp-add"><Icon name="i-plus" /></span>
    </article>
  </div>
</template>