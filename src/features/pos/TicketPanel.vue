<script setup lang="ts">
import { computed, reactive } from 'vue'
import Icon from '@/components/Icon.vue'
import { useNow } from '@/hooks/useNow'
import { tint } from '@/lib/catalog'
import { money, nowHM, pad4 } from '@/lib/format'
import { calcTotals, couponById, levelOf, lineBase, lineNet, productById } from '@/lib/pricing'
import { useAppStore } from '@/store/useAppStore'
import type { PayMethod } from '@/types'

const PAY_METHODS: { key: PayMethod; label: string; icon: string }[] = [
  { key: 'wechat', label: '微信', icon: 'i-wechat' },
  { key: 'alipay', label: '支付宝', icon: 'i-alipay' },
  { key: 'cash', label: '现金', icon: 'i-cash' },
  { key: 'balance', label: '余额', icon: 'i-wallet' },
]

const emit = defineEmits<{ (e: 'start-payment'): void }>()
const now = useNow(10_000)
const store = useAppStore()

/** 销售单缩略图：主图加载失败时回退水果 SVG 插画 */
const thumbFailed = reactive<Record<number, boolean>>({})
const markThumbFailed = (uid: number) => {
  thumbFailed[uid] = true
}

const member = computed(() =>
  store.posMemberId ? store.members.find((m) => m.id === store.posMemberId) ?? null : null,
)
const totals = computed(() => calcTotals(store.posLines, member.value, store.posCouponId))
const coupon = computed(() => couponById(store.posCouponId))
const level = computed(() => levelOf(member.value))

const lineRows = computed(() =>
  store.posLines
    .map((l) => {
      const p = productById(l.pid)
      if (!p) return null
      const base = lineBase(l)
      const net = lineNet(l)
      const discounted = !!(p.nearExpiry && l.discounted)
      const meta = p.loose ? `${p.batch} · 去皮 ${Number(l.weight).toFixed(3)}kg` : `${p.batch} · 剩余 ${p.remain} 天`
      return { l, p, base, net, discounted, meta }
    })
    .filter((x): x is NonNullable<typeof x> => !!x),
)

const pendingExpiry = computed(() =>
  store.posLines.filter((l) => {
    const p = productById(l.pid)
    return p?.nearExpiry && !l.discounted
  }),
)
const firstPending = computed(() => pendingExpiry.value[0] ?? null)

const payDisabled = (m: { key: PayMethod }) => (store.offline ? m.key !== 'cash' : m.key === 'balance')
const payTitle = (m: { key: PayMethod }) =>
  store.offline && m.key !== 'cash' ? '离线模式仅支持现金收款' : m.key === 'balance' ? '储值功能未开通' : ''
</script>

<template>
  <aside class="ticket">
    <div class="ticket-head">
      <div>
        <div class="ticket-title"><Icon name="i-receipt" />销售单</div>
        <div class="ticket-no">A01-{{ pad4(store.ticketSeq) }} · {{ nowHM(now) }} · 收银员 {{ store.employee.name }}</div>
      </div>
      <div class="ticket-head-actions">
        <button @click="store.holdTicket()">挂单</button>
        <button v-if="store.held" @click="store.restoreTicket()">取单 (1)</button>
      </div>
    </div>

    <button :class="['member-strip', member ? '' : 'guest']" @click="store.openModal({ type: 'memberPicker' })">
      <template v-if="member">
        <span class="ms-avatar">{{ member.name.slice(0, 1) }}</span>
        <span class="ms-main">
          <b>{{ member.name }} <span class="tag tag-green">{{ level.short }}</span></b>
          <span>
            {{ level.discount < 1 ? `${(level.discount * 10).toFixed(1)} 折` : '无折扣' }} · 积分 {{ member.points }} · 券
            {{ member.coupons }} 张
          </span>
        </span>
        <span class="ms-action">换会员 <Icon name="i-chevron" /></span>
      </template>
      <template v-else>
        <span class="ms-avatar">客</span>
        <span class="ms-main">
          <b>散客</b>
          <span>识别会员可享会员价与积分</span>
        </span>
        <span class="ms-action">识别会员 <Icon name="i-chevron" /></span>
      </template>
    </button>

    <div class="ticket-lines">
      <div v-if="!store.posLines.length" class="ticket-empty">
        <Icon name="i-pos" />
        <b>购物单还是空的</b>
        <p>
          扫描商品条码，或从左侧点选；
          <br />
          散称商品先在称重区录入。
        </p>
      </div>
      <template v-else>
        <div v-for="row in lineRows" :key="row.l.uid" class="ticket-line">
          <div class="tl-top">
            <span class="tl-thumb" :style="{ background: tint(row.p.icon) }">
              <img
                v-if="row.p.image && !thumbFailed[row.l.uid]"
                class="tl-photo"
                :src="row.p.image"
                :alt="row.p.name"
                @error="markThumbFailed(row.l.uid)"
              />
              <Icon v-else :name="`fruit-${row.p.icon}`" />
            </span>
            <div class="tl-main">
              <div class="tl-name">
                {{ row.p.name }}
                <span v-if="row.p.nearExpiry" class="tag tag-amber">临期</span>
              </div>
              <div class="tl-meta">{{ row.meta }}</div>
            </div>
            <div class="tl-price">¥{{ money(row.net) }}</div>
          </div>
          <div class="tl-actions">
            <div>
              <span v-if="row.p.loose" class="tl-weight">净重 {{ Number(row.l.weight).toFixed(3) }} kg</span>
              <div v-else class="tl-qty">
                <button @click="store.changeLineQty(row.l.uid, -1)" aria-label="减少"><Icon name="i-minus" /></button>
                <span>{{ row.l.qty }}</span>
                <button @click="store.changeLineQty(row.l.uid, 1)" aria-label="增加"><Icon name="i-plus" /></button>
              </div>
            </div>
            <button class="tl-remove" @click="store.removeLine(row.l.uid)">移除</button>
          </div>
          <div v-if="row.discounted" class="tl-discount">
            临期 7 折已应用：¥{{ money(row.base) }} → ¥{{ money(row.net) }} · 不再叠加会员价
          </div>
        </div>
      </template>
    </div>

    <div v-if="pendingExpiry.length && firstPending" class="expiry-alert">
      <div class="ea-text">
        <b>批次 {{ productById(firstPending.pid)?.batch }} · 剩余 {{ productById(firstPending.pid)?.remain }} 天</b>
        可一键转 7 折：¥{{ money(lineBase(firstPending)) }} → ¥{{ money(lineBase(firstPending) * 0.7) }}
      </div>
      <button @click="store.applyExpiryDiscount()">一键 7 折</button>
    </div>

    <button class="ticket-coupon" @click="store.openModal({ type: 'couponPicker' })">
      <span class="tc-left">
        <Icon name="i-ticket" />
        优惠券 <b>{{ coupon ? coupon.title : '不使用优惠券' }}</b>
      </span>
      <span class="tc-right">
        {{ coupon ? (totals.couponOK ? `- ¥${money(totals.couponAmount)}` : coupon.locked || '未满门槛') : '选择' }}
        <Icon name="i-chevron" />
      </span>
    </button>

    <div class="ticket-totals">
      <div class="tt-row">
        <span>应收（原价）</span>
        <b>¥{{ money(totals.base) }}</b>
      </div>
      <div class="tt-row">
        <span>会员优惠 {{ member ? `· ${level.short} ${(level.discount * 10).toFixed(1)} 折` : '' }}</span>
        <b class="neg">- ¥{{ money(totals.memberSaving) }}</b>
      </div>
      <div v-if="totals.expirySaving > 0" class="tt-row">
        <span>临期折让</span>
        <b class="neg">- ¥{{ money(totals.expirySaving) }}</b>
      </div>
      <div class="tt-row">
        <span>优惠券抵扣</span>
        <b class="neg">- ¥{{ money(totals.couponAmount) }}</b>
      </div>
      <div class="tt-row main">
        <span>实收</span>
        <b>¥{{ money(totals.payable) }}</b>
      </div>
    </div>

    <div class="pay-methods">
      <button
        v-for="m in PAY_METHODS"
        :key="m.key"
        :class="['pay-method', store.posPay === m.key ? 'selected' : '']"
        @click="store.setPay(m.key)"
        :disabled="payDisabled(m)"
        :title="payTitle(m)"
      >
        <Icon :name="m.icon" />
        {{ m.label }}
      </button>
    </div>

    <button class="collect-btn" @click="emit('start-payment')" :disabled="!store.posLines.length">
      <Icon name="i-cash" :style="{ width: '17px', height: '17px' }" />
      <span>完成收款</span>
      <span class="amt">¥{{ money(totals.payable) }}</span>
      <span class="kbd">F2</span>
    </button>

    <div class="ticket-actions">
      <button @click="store.showToast('整单折扣需值班经理授权（BR-07），演示环境不开放')">整单折扣</button>
      <button class="danger" @click="store.openModal({ type: 'clearTicket' })">整单取消</button>
    </div>

    <div class="ticket-foot">
      <span>离线现金可用 · 自动补传</span>
      <span>称重留痕 · 近效期优先</span>
    </div>
  </aside>
</template>