<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import Icon from '@/components/Icon.vue'
import { round2, money } from '@/lib/format'
import { PRODUCTS } from '@/data/mock'
import { productById } from '@/lib/pricing'
import { useAppStore } from '@/store/useAppStore'

const store = useAppStore()
const grossEl = ref<HTMLInputElement | null>(null)
const grossText = ref('1.260')
const tareText = ref('0.020')

const product = computed(() => productById(store.currentLoose))

watch(
  () => store.currentLoose,
  () => {
    const p = productById(store.currentLoose)
    if (p) tareText.value = Number(p.tare ?? 0).toFixed(3)
  },
)

const gross = computed(() => Math.max(0, parseFloat(grossText.value) || 0))
const tare = computed(() => Math.max(0, parseFloat(tareText.value) || 0))
const net = computed(() => Math.max(0, round2(gross.value - tare.value)))
const amount = computed(() => round2((product.value?.price ?? 0) * (net.value / 0.5)))

const looseProducts = PRODUCTS.filter((p) => p.loose)

const handleAdd = () => {
  if (gross.value <= 0) {
    store.showToast('毛重必须大于 0', true)
    return
  }
  if (tare.value >= gross.value) {
    store.showToast('皮重不能大于毛重，请复秤（STR_002）', true)
    return
  }
  if (net.value > 50) {
    store.showToast('净重超出秤量范围 50kg（STR_002）', true)
    return
  }
  if (net.value <= 0) {
    store.showToast('净重异常，请复秤', true)
    return
  }
  store.addWeighLine(net.value)
  grossText.value = '0.000'
  tareText.value = Number(product.value?.tare ?? 0).toFixed(3)
  // 连续称重：加完一件立刻回到毛重输入，不用再点一次
  grossEl.value?.focus()
}

const focusGross = () => grossEl.value?.focus()
defineExpose({ focusGross })
</script>

<template>
  <div class="weigh-card">
    <div class="weigh-head">
      <div class="weigh-title">
        <Icon name="i-scale" />
        散称称重
        <span>电子秤 03 · 已稳定</span>
      </div>
      <button @click="store.showToast('复秤已记录：原称重记录保留，新增一条复秤流水')">
        <Icon name="i-refresh" />
        复秤留痕
      </button>
    </div>
    <div class="weigh-grid">
      <label class="weigh-field">
        <span>散称商品</span>
        <select :value="store.currentLoose" @change="store.setCurrentLoose(($event.target as HTMLSelectElement).value)">
          <option v-for="p in looseProducts" :key="p.id" :value="p.id">{{ p.name }} · ¥{{ p.price.toFixed(1) }}/500g</option>
        </select>
      </label>
      <label class="weigh-field">
        <span>毛重 / kg</span>
        <input ref="grossEl" inputmode="decimal" v-model="grossText" />
      </label>
      <label class="weigh-field">
        <span>皮重 / kg</span>
        <input inputmode="decimal" v-model="tareText" />
      </label>
      <div class="weigh-readout">
        <span>净重</span>
        <b>{{ net.toFixed(3) }}</b>
        <small>kg</small>
      </div>
      <div class="weigh-readout amount">
        <span>计价金额</span>
        <b>¥{{ money(amount) }}</b>
      </div>
      <button class="weigh-add" @click="handleAdd"><Icon name="i-plus" />加入清单</button>
    </div>
  </div>
</template>