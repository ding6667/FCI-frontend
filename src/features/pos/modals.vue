<script lang="ts">
import { computed, defineComponent, h, nextTick, onMounted, ref } from 'vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'

import { money, round2 } from '@/lib/format'
import { levelOf } from '@/lib/pricing'
import { selectPosTotals, useAppStore } from '@/store/useAppStore'

/* ============================ 会员识别 ============================ */

export const MemberPickerModal = defineComponent({
  name: 'MemberPickerModal',
  setup() {
    const store = useAppStore()
    const kw = ref('')
    const list = computed(() =>
      store.members
        .filter((m) => {
          const k = kw.value.trim()
          return !k || m.name.includes(k) || m.mask.includes(k) || m.phone.includes(k)
        })
        .slice(0, 60),
    )
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: 'MEMBER',
            title: '识别会员',
            sub: '输入姓名或手机号即可快速识别，识别后享会员价与积分',
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('input', {
              class: 'field',
              placeholder: '搜索会员姓名 / 手机号',
              value: kw.value,
              onInput: (e: Event) => (kw.value = (e.target as HTMLInputElement).value),
            }),
            list.value.length
              ? h(
                  'div',
                  { class: 'member-picker-list' },
                  list.value.map((m) =>
                    h(
                      'button',
                      { key: m.id, class: 'member-item', onClick: () => store.chooseMember(m.id) },
                      [
                        h('span', { class: 'member-avatar' }, m.name.slice(0, 1)),
                        h('span', { class: 'member-main' }, [
                          h('span', { class: 'member-line' }, [
                            h('b', { class: 'member-name' }, m.name),
                            h('span', { class: `member-level ${levelOf(m).cls}` }, levelOf(m).name),
                          ]),
                          h('span', { class: 'member-meta' }, `${m.mask} · 积分 ${m.points} · 优惠券 ${m.coupons} 张`),
                        ]),
                        h('span', { class: 'member-choose' }, '选择'),
                      ],
                    ),
                  ),
                )
              : h('div', { class: 'empty', style: { padding: '16px', textAlign: 'center' } }, '未找到会员，可直接按散客结算'),
          ]),
          h(ModalFoot, null, {
            default: () => h('button', { class: 'btn btn-ghost', onClick: () => store.chooseMember(null) }, '按散客结算'),
          }),
        ],
      })
  },
})

/* ============================ 优惠券 ============================ */

export const CouponPickerModal = defineComponent({
  name: 'CouponPickerModal',
  setup() {
    const store = useAppStore()
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: 'COUPON',
            title: '选择优惠券',
            sub: '仅展示可用券；门槛按会员价 / 临期折价后金额判断',
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, store.coupons.length
            ? store.coupons.map((c) =>
                h(
                  'button',
                  { key: c.id, class: 'coupon-opt', disabled: c.locked, onClick: () => store.chooseCoupon(c.id) },
                  [
                    h('b', null, c.title ?? '优惠券'),
                    h('span', { class: 'meta' }, `满 ¥${c.threshold} 减 ¥${c.amount || 0}${c.locked ? ' · 已锁' : ''}`),
                  ],
                ),
              )
            : [h('div', { class: 'empty', style: { padding: '16px', textAlign: 'center' } }, '当前会员暂无可用优惠券')]),
          h(ModalFoot, null, {
            default: () => h('button', { class: 'btn btn-ghost', onClick: () => store.chooseCoupon(null) }, '不使用优惠券'),
          }),
        ],
      })
  },
})

/* ============================ 现金收款 ============================ */

export const CashModal = defineComponent({
  name: 'CashModal',
  setup() {
    const store = useAppStore()
    const received = ref(selectPosTotals(store).payable)
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => {
          const t = selectPosTotals(store)
          const change = round2(Math.max(0, received.value - t.payable))
          return [
            h(ModalHead, {
              kicker: 'CASH',
              title: `现金收款 · ¥${money(t.payable)}`,
              sub: '收现后立即完成交易；离线模式仅支持现金',
              onClose: store.closeModal,
            }),
            h('div', { class: 'modal-body' }, [
              h('div', { class: 'money-row total' }, [h('span', null, '应收'), h('b', null, `¥${money(t.payable)}`)]),
              h(
                'div',
                { class: 'filter-chips', style: { margin: '10px 0' } },
                Array.from(
                  new Set(
                    [t.payable, Math.ceil(t.payable / 10) * 10, Math.ceil(t.payable / 50) * 50, 100, 200]
                      .map((v) => Math.round(v * 100) / 100)
                      .filter((v) => v >= t.payable - 0.001),
                  ),
                )
                  .sort((a, b) => a - b)
                  .slice(0, 4)
                  .map((v) =>
                    h(
                      'button',
                      { key: v, class: 'filter-chip', onClick: () => (received.value = v) },
                      v === t.payable ? '整付应收' : `¥${money(v)}`,
                    ),
                  ),
              ),
              h('input', {
                class: 'field',
                type: 'number',
                value: String(received.value),
                onInput: (e: Event) => (received.value = parseFloat((e.target as HTMLInputElement).value) || 0),
              }),
              h('div', { class: 'money-row' }, [h('span', null, '找零'), h('b', null, `¥${money(change)}`)]),
            ]),
            h(ModalFoot, null, {
              default: () => [
                h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
                h('button', { class: 'btn btn-primary', disabled: store.posSubmitting, onClick: () => store.finalizeSale('cash', received.value) }, store.posSubmitting ? '处理中…' : '确认收款'),
              ],
            }),
          ]
        },
      })
  },
})

/* ============================ 扫码 ============================ */

export const ScanModal = defineComponent({
  name: 'ScanModal',
  setup() {
    const store = useAppStore()
    const code = ref('')
    const codeEl = ref<HTMLInputElement | null>(null)
    onMounted(() => nextTick(() => codeEl.value?.focus()))
    const submit = () => {
      const v = code.value.trim()
      if (!v) return
      store.addLine(v)
      code.value = ''
      store.showToast('已扫描加入购物单 · 可继续下一件')
      codeEl.value?.focus()
    }
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, { kicker: 'SCAN', title: '扫码加购', sub: '扫码枪扫描或输入编码后回车，连续扫描自动累加', onClose: store.closeModal }),
          h('div', { class: 'modal-body' }, [
            h('input', {
              ref: codeEl,
              class: 'field',
              placeholder: '条码 / 编码',
              value: code.value,
              onInput: (e: Event) => (code.value = (e.target as HTMLInputElement).value),
              onKeydown: (e: KeyboardEvent) => {
                if (e.key === 'Enter') submit()
              },
            }),
          ]),
          h(ModalFoot, null, {
            default: () => {
              const t = selectPosTotals(store)
              return [
                h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
                h(
                  'button',
                  {
                    class: 'btn btn-primary',
                    disabled: store.posSubmitting || !store.posLines.length,
                    onClick: () => store.finalizeSale(store.posPay, 0),
                  },
                  store.posSubmitting ? '处理中…' : `确认收款 ¥${money(t.payable)}`,
                ),
              ]
            },
          }),
        ],
      })
  },
})

/* ============================ 小票 ============================ */

export const ReceiptModal = defineComponent({
  name: 'ReceiptModal',
  setup() {
    const store = useAppStore()
    return () => {
      const r = store.lastReceipt
      if (!r) return null
      return h(ModalShell, { onClose: store.nextSale }, {
        default: () => [
          h(ModalHead, {
            kicker: `RECEIPT · ${r.slip}`,
            title: '收款成功',
            sub: `${r.payName} · ${r.time}${r.offline ? ' · 离线' : ''}${r.member ? ` · 会员 ${r.member.name}` : ''}`,
            onClose: store.nextSale,
          }),
          h('div', { class: 'modal-body' }, [
            ...r.items.map((it, i) =>
              h('div', { class: 'pick-line', key: i, style: { gridTemplateColumns: '1fr 90px' } }, [
                h('div', null, [h('span', { class: 'name' }, it.name), h('span', { class: 'batch' }, it.meta)]),
                h('div', { class: 'num', style: { textAlign: 'right' } }, `¥${money(it.amount)}`),
              ]),
            ),
            h('div', { class: 'money-row total' }, [h('span', null, '实收'), h('b', null, `¥${money(r.payable)}`)]),
            r.change > 0 ? h('div', { class: 'money-row' }, [h('span', null, '找零'), h('b', null, `¥${money(r.change)}`)]) : null,
            h('div', { class: 'money-row' }, [h('span', null, '积分'), h('b', null, `+${r.points}`)]),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: () => store.showToast('小票已打印') }, '打印小票'),
              h('button', { class: 'btn btn-primary', onClick: store.nextSale }, '开启新单'),
            ],
          }),
        ],
      })
    }
  },
})

export default {}
</script>