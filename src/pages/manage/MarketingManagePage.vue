<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { listCouponTemplates, createCouponTemplate, stopCouponTemplate } from '@/api/biz/crm'
import { listPromotions, savePromotion, stopPromotion } from '@/api/biz/art'
import { useAppStore } from '@/store/useAppStore'

type Rec = Record<string, unknown>
const asRecord = (v: unknown): Rec => (v && typeof v === 'object' ? (v as Rec) : {})
const listOf = (v: unknown, ...keys: string[]): Rec[] => {
  if (Array.isArray(v)) return v as Rec[]
  const r = asRecord(v)
  for (const k of keys) if (Array.isArray(r[k])) return r[k] as Rec[]
  if (Array.isArray(r.records)) return r.records as Rec[]
  return []
}
const num = (v: unknown, d = 0) => { const n = Number(v); return Number.isFinite(n) ? n : d }
const str = (v: unknown, d = '') => (v === null || v === undefined ? d : String(v))

const store = useAppStore()
const route = useRoute()
const initialTab = route.query.tab === 'promotions' ? 'promotions' : 'coupons'
const tab = ref<'coupons' | 'promotions'>(initialTab)
watch(() => route.query.tab, (v) => { tab.value = v === 'promotions' ? 'promotions' : 'coupons' })
const loading = ref(false)
const COUPON_STATUS: Record<number, string> = { 0: '草稿', 1: '发放中', 2: '已停发', 3: '已结束' }
const PROMO_STATUS: Record<number, string> = { 0: '草稿', 1: '进行中', 2: '已停用', 3: '已结束' }

/* 券模板 */
const coupons = ref<Rec[]>([])
const couponForm = reactive<Rec>({ couponType: 1, scopeType: 1, validType: 2, validDays: 30, totalNum: 1000, perMemberLimit: 1, stackable: 0, status: 1, channelLimit: 'POS,APP' })
const showCouponForm = ref(false)
const loadCoupons = async () => {
  loading.value = true
  try { coupons.value = listOf(await listCouponTemplates({ current: 1, size: 100 }), 'records') }
  catch (e) { coupons.value = []; store.showToast(`券模板加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const submitCoupon = async () => {
  if (!couponForm.couponName) { store.showToast('请填写券名称', true); return }
  try {
    await createCouponTemplate({
      couponName: couponForm.couponName, couponType: Number(couponForm.couponType),
      discountAmount: couponForm.discountAmount ? Number(couponForm.discountAmount) : undefined,
      discountRate: couponForm.discountRate ? Number(couponForm.discountRate) : undefined,
      thresholdAmount: couponForm.thresholdAmount ? Number(couponForm.thresholdAmount) : undefined,
      scopeType: Number(couponForm.scopeType), validType: Number(couponForm.validType),
      validDays: Number(couponForm.validDays), totalNum: Number(couponForm.totalNum),
      perMemberLimit: Number(couponForm.perMemberLimit), stackable: Number(couponForm.stackable),
      channelLimit: couponForm.channelLimit, status: Number(couponForm.status),
    })
    showCouponForm.value = false
    store.showToast('券模板已创建')
    await loadCoupons()
  } catch (e) { store.showToast((e as Error).message, true) }
}
const stopCoupon = async (row: Rec) => {
  try { await stopCouponTemplate(str(row.id)); store.showToast('券模板已停发'); await loadCoupons() }
  catch (e) { store.showToast((e as Error).message, true) }
}

/* 促销活动 */
const promotions = ref<Rec[]>([])
const promoForm = reactive<Rec>({ promoType: 1, status: 1, ruleJson: '{"threshold":99,"discount":10}' })
const showPromoForm = ref(false)
const loadPromotions = async () => {
  loading.value = true
  try { promotions.value = listOf(await listPromotions({ page: 0, size: 100 }), 'content') }
  catch (e) { promotions.value = []; store.showToast(`促销活动加载失败：${(e as Error).message}`, true) }
  finally { loading.value = false }
}
const submitPromo = async () => {
  if (!promoForm.promoName) { store.showToast('请填写活动名称', true); return }
  const start = promoForm.startTime ? new Date(String(promoForm.startTime)).toISOString() : new Date().toISOString()
  const end = promoForm.endTime ? new Date(String(promoForm.endTime)).toISOString() : new Date(Date.now() + 7 * 86400000).toISOString()
  try {
    await savePromotion({ promoName: promoForm.promoName, promoType: Number(promoForm.promoType), ruleJson: promoForm.ruleJson, startTime: start, endTime: end, budgetAmount: promoForm.budgetAmount ? Number(promoForm.budgetAmount) : undefined, status: Number(promoForm.status) })
    showPromoForm.value = false
    store.showToast('促销活动已创建')
    await loadPromotions()
  } catch (e) { store.showToast((e as Error).message, true) }
}
const stopPromo = async (row: Rec) => {
  try { await stopPromotion(str(row.id)); store.showToast('活动已停用'); await loadPromotions() }
  catch (e) { store.showToast((e as Error).message, true) }
}

onMounted(async () => { await loadCoupons(); await loadPromotions() })
</script>

<template>
  <section class="page active">
    <div class="page-head">
      <div>
        <p class="eyebrow">MARKETING · BR-04 / MKT</p>
        <h1 class="page-title">营销管理</h1>
        <p class="page-desc">券模板与促销活动统一维护；停发/停用后不再对外发放与生效。</p>
      </div>
      <div class="page-actions"><button class="btn btn-ghost" @click="loadCoupons(); loadPromotions()"><Icon name="i-refresh" />刷新</button></div>
    </div>

    <div class="filter-row"><div class="filter-chips">
      <button :class="['filter-chip', tab === 'coupons' ? 'active' : '']" @click="tab = 'coupons'">优惠券模板</button>
      <button :class="['filter-chip', tab === 'promotions' ? 'active' : '']" @click="tab = 'promotions'">促销活动</button>
    </div></div>

    <section v-if="tab === 'coupons'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">优惠券模板</div><button class="btn btn-primary btn-sm" @click="showCouponForm = true">新建券模板</button></div>
      <div class="panel-body">
        <div v-if="showCouponForm" class="panel" style="padding:12px;margin-bottom:10px">
          <div class="form-grid">
            <label><span class="field-label">券名称</span><input class="field" v-model="couponForm.couponName" /></label>
            <label><span class="field-label">券类型</span><select class="field" v-model="couponForm.couponType"><option value="1">满减</option><option value="2">折扣</option></select></label>
            <label><span class="field-label">减免金额</span><input class="field" type="number" v-model.number="couponForm.discountAmount" /></label>
            <label><span class="field-label">折扣率(0.85)</span><input class="field" type="number" step="0.01" v-model.number="couponForm.discountRate" /></label>
            <label><span class="field-label">门槛金额</span><input class="field" type="number" v-model.number="couponForm.thresholdAmount" /></label>
            <label><span class="field-label">有效天数</span><input class="field" type="number" v-model.number="couponForm.validDays" /></label>
            <label><span class="field-label">发行总量</span><input class="field" type="number" v-model.number="couponForm.totalNum" /></label>
            <label><span class="field-label">适用渠道</span><input class="field" v-model="couponForm.channelLimit" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showCouponForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitCoupon">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>券名称</th><th>券号</th><th>类型</th><th>门槛/减免</th><th>已发/已用</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
            <tbody>
              <tr v-for="c in coupons" :key="str(c.id)">
                <td><b>{{ str(c.couponName) }}</b></td>
                <td>{{ str(c.couponNo) }}</td>
                <td>{{ num(c.couponType) === 2 ? '折扣' : '满减' }}</td>
                <td>满¥{{ str(c.thresholdAmount,'0') }} / {{ num(c.couponType)===2 ? `${str(c.discountRate)}` : `减¥${str(c.discountAmount,'0')}` }}</td>
                <td>{{ str(c.issuedNum,'0') }} / {{ str(c.usedNum,'0') }}</td>
                <td><span class="tag">{{ COUPON_STATUS[num(c.status)] ?? num(c.status) }}</span></td>
                <td><button class="action-link" v-if="num(c.status) === 1" @click="stopCoupon(c)">停发</button></td>
              </tr>
              <tr v-if="loading"><td colspan="7"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !coupons.length"><td colspan="7"><div class="table-empty">暂无券模板</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section v-if="tab === 'promotions'" class="panel ops-panel">
      <div class="panel-head"><div class="panel-title">促销活动</div><button class="btn btn-primary btn-sm" @click="showPromoForm = true">新建活动</button></div>
      <div class="panel-body">
        <div v-if="showPromoForm" class="panel" style="padding:12px;margin-bottom:10px">
          <div class="form-grid">
            <label><span class="field-label">活动名称</span><input class="field" v-model="promoForm.promoName" /></label>
            <label><span class="field-label">活动类型</span><select class="field" v-model="promoForm.promoType"><option value="1">满减</option><option value="2">折扣</option><option value="3">特价</option></select></label>
            <label><span class="field-label">规则 JSON</span><input class="field" v-model="promoForm.ruleJson" /></label>
            <label><span class="field-label">预算金额</span><input class="field" type="number" v-model.number="promoForm.budgetAmount" /></label>
            <label><span class="field-label">开始时间</span><input class="field" type="datetime-local" v-model="promoForm.startTime" /></label>
            <label><span class="field-label">结束时间</span><input class="field" type="datetime-local" v-model="promoForm.endTime" /></label>
          </div>
          <div style="margin-top:10px"><button class="btn btn-ghost" @click="showPromoForm=false">取消</button><button class="btn btn-primary" style="margin-left:8px" @click="submitPromo">保存</button></div>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>活动名称</th><th>活动号</th><th>类型</th><th>预算/已用</th><th>状态</th><th style="text-align:right">操作</th></tr></thead>
            <tbody>
              <tr v-for="p in promotions" :key="str(p.id)">
                <td><b>{{ str(p.promoName) }}</b></td>
                <td>{{ str(p.promoNo) }}</td>
                <td>{{ str(p.promoType) }}</td>
                <td>¥{{ str(p.budgetAmount,'0') }} / ¥{{ str(p.usedAmount,'0') }}</td>
                <td><span class="tag">{{ PROMO_STATUS[num(p.status)] ?? num(p.status) }}</span></td>
                <td><button class="action-link" v-if="num(p.status) === 1" @click="stopPromo(p)">停用</button></td>
              </tr>
              <tr v-if="loading"><td colspan="6"><div class="table-empty">加载中…</div></td></tr>
              <tr v-if="!loading && !promotions.length"><td colspan="6"><div class="table-empty">暂无促销活动</div></td></tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>
  </section>
</template>