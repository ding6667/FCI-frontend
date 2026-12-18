<script setup lang="ts">
import { ref, computed } from 'vue'
import Icon from '@/components/Icon.vue'
import { money } from '@/lib/format'
import { levelOf } from '@/lib/pricing'
import { useAppStore } from '@/store/useAppStore'

const FILTERS: { key: string; label: string; level?: string }[] = [
  { key: '全部', label: '全部' },
  { key: '金卡', label: '金卡', level: 'GOLD' },
  { key: '银卡', label: '银卡', level: 'SILVER' },
  { key: '普通', label: '普通会员', level: 'NORMAL' },
]

const store = useAppStore()
const keyword = ref('')

const filter = computed(() => store.memberFilter)
const kw = computed(() => keyword.value.trim())
const active = computed(() => FILTERS.find((f) => f.key === filter.value))
const list = computed(() =>
  store.members.filter((m) => {
    const filterOK = !active.value?.level || m.level === active.value.level
    const kwOK =
      !kw.value || m.name.includes(kw.value) || m.mask.includes(kw.value) || m.phone.endsWith(kw.value)
    return filterOK && kwOK
  }),
)

/** 搜索回车：唯一命中直接打开详情，减少一次点选 */
const onSearchEnter = () => {
  if (!list.value.length) {
    store.showToast('没有匹配的会员，请核对姓名或手机号后四位', true)
    return
  }
  if (list.value.length === 1) {
    store.openModal({ type: 'memberDetail', id: list.value[0].id })
    return
  }
  store.showToast(`匹配到 ${list.value.length} 位会员，请从列表中选择`)
}
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">MEMBER DESK · BR-04 / BR-31</p>
        <h1 class="page-title">会员。</h1>
        <p class="page-desc">
          线上线下共用同一会员账户；门店可代注册、查权益、发券，手机号全局唯一并脱敏展示。
        </p>
      </div>
      <div class="page-actions">
        <div class="page-date">本月新增 <b>86 位会员</b></div>
        <button class="btn btn-ghost" @click="store.showToast('会员台接待记录已更新')">
          <Icon name="i-members" />
          接待记录
        </button>
        <button class="btn btn-primary" @click="store.openModal({ type: 'memberRegister' })">
          <Icon name="i-plus" />
          代客注册
        </button>
      </div>
    </div>

    <div class="member-stats">
      <div class="member-stat">
        <span>会员总数</span>
        <b>3,486<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>今日新增</span>
        <b>18<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>金卡及以上</span>
        <b>526<small>人</small></b>
      </div>
      <div class="member-stat">
        <span>本月券核销率</span>
        <b>41.2<small>%</small></b>
      </div>
    </div>

    <div class="filter-row">
      <div class="filter-chips">
        <button
          v-for="f in FILTERS"
          :key="f.key"
          :class="['filter-chip', filter === f.key ? 'active' : '']"
          @click="store.setMemberFilter(f.key)"
        >
          {{ f.label }}
        </button>
      </div>
      <div class="filter-tools">
        <div class="search-field" :style="{ width: '250px' }">
          <Icon name="i-search" />
          <input class="field" placeholder="搜索姓名 / 手机号后四位，回车直达" v-model="keyword" @keydown.enter.prevent="onSearchEnter" />
        </div>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>会员</th>
            <th>手机号</th>
            <th>等级</th>
            <th>积分</th>
            <th>券</th>
            <th>近 30 天消费</th>
            <th>标签</th>
            <th style="text-align: right">操作</th>
          </tr>
        </thead>
        <tbody>
          <template v-if="list.length">
            <tr v-for="m in list" :key="m.id">
              <td>
                <div :class="['member-cell', m.level === 'NORMAL' ? 'bronze' : '']">
                  <span class="mc-avatar">{{ m.name.slice(0, 1) }}</span>
                  <div>
                    <b>{{ m.name }}</b>
                    <span>最近到店 {{ m.last }}</span>
                  </div>
                </div>
              </td>
              <td><span class="num">{{ m.mask }}</span></td>
              <td>
                <span :class="['level', levelOf(m).cls]">{{ levelOf(m).short }}</span>
                <span v-if="levelOf(m).discount < 1" class="sub">{{ (levelOf(m).discount * 10).toFixed(1) }} 折</span>
              </td>
              <td><span class="num">{{ m.points }}</span></td>
              <td><span class="num">{{ m.coupons }}</span></td>
              <td>
                <span class="num">¥{{ money(m.monthSpend) }}</span>
                <span class="sub">{{ m.monthOrders }} 单</span>
              </td>
              <td>
                <div class="tag-row">
                  <span v-for="t in m.tags" :key="t" class="tag-mini">{{ t }}</span>
                </div>
              </td>
              <td>
                <div class="row-actions">
                  <button class="action-link" @click="store.openModal({ type: 'memberDetail', id: m.id })">详情</button>
                  <button class="action-link warn" @click="store.openModal({ type: 'issueCoupon', id: m.id })">发券</button>
                </div>
              </td>
            </tr>
          </template>
          <tr v-else>
            <td :colspan="8">
              <div class="table-empty">没有匹配的会员</div>
            </td>
          </tr>
        </tbody>
      </table>
      <div class="table-foot">
        <span>当前筛选 <b>{{ list.length }}</b> 位会员 · 手机号展示脱敏，变更全部留痕</span>
        <span>储值功能本期未开通</span>
      </div>
    </div>
  </section>
</template>