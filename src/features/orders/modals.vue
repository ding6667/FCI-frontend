<script lang="ts">
import { defineComponent, h, ref, computed } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { money, round2 } from '@/lib/format'
import { productById } from '@/lib/pricing'
import { useAppStore } from '@/store/useAppStore'

/* ============================ 拣货任务 ============================ */

export const PickModal = defineComponent({
  name: 'PickModal',
  props: { no: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const order = computed(() => store.orders.find((o) => o.no === props.no))
    const weights = ref<number[]>(
      (order.value?.items ?? []).map((it) => Number((it.weight ?? it.est ?? 0).toFixed(2))),
    )

    return () => {
      const o = order.value
      if (!o) return null

      let diffTotal = 0
      const rows = o.items.map((it, idx) => {
        const p = productById(it.name)
        const price = p?.price ?? 0
        if (!it.loose) {
          return { it, idx, price, diffKg: 0, diff: 0, subtotal: round2(price * it.qty) }
        }
        const est = it.est ?? 0
        const val = weights.value[idx] ?? est
        const diffKg = round2(val - est)
        const diff = round2(diffKg * (price / 0.5))
        diffTotal += diff
        return { it, idx, price, diffKg, diff, subtotal: round2(price * (val / 0.5)) }
      })
      diffTotal = round2(diffTotal)

      return h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: `PICKING · ${o.no}`,
            title: `拣货任务 · ${o.customer}`,
            sub: `${o.channel} · 承诺 ${o.promise} · ${o.fulfillment} · 按近效期批次优先`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'pick-head' }, [
              h('span', null, '商品 / 批次 / 库位'),
              h('span', null, '实称 / 数量'),
              h('span', null, '差额'),
              h('span', { style: { textAlign: 'right' } }, '小计'),
            ]),
            h(
              'div',
              { class: 'pick-summary', style: { marginTop: '0' } },
              rows.map(({ it, idx, diffKg, diff, subtotal }) =>
                h('div', { class: 'pick-line', key: `${it.name}-${idx}` }, [
                  h('div', null, [
                    h('span', { class: 'name' }, [it.name, it.loose ? h('span', { class: 'tag tag-amber' }, '散称') : null]),
                    h('span', { class: 'batch' }, `${it.batch} · 库位 ${it.loc}`),
                  ]),
                  h('div', null, [
                    it.loose
                      ? h('input', {
                          class: 'field pick-weight',
                          inputMode: 'decimal',
                          value: Number(weights.value[idx] ?? 0).toFixed(2),
                          onInput: (e: Event) => {
                            const next = [...weights.value]
                            next[idx] = parseFloat((e.target as HTMLInputElement).value) || 0
                            weights.value = next
                          },
                        })
                      : h('span', { class: 'num' }, `× ${it.qty}`),
                  ]),
                  h(
                    'div',
                    { class: `diff ${Math.abs(diff) > 2 ? 'warn' : ''}` },
                    it.loose ? `${diffKg >= 0 ? '+' : ''}${diffKg.toFixed(2)} kg / ¥${money(diff)}` : '按件拣货',
                  ),
                  h('div', { style: { textAlign: 'right', fontFamily: 'var(--mono)', fontSize: '10px' } }, `¥${money(subtotal)}`),
                ]),
              ),
            ),
            h('div', { class: 'money-summary' }, [
              h('div', { class: 'money-row' }, [h('span', null, '订单预估金额'), h('b', null, `¥${money(o.amount)}`)]),
              h('div', { class: 'money-row' }, [
                h('span', null, '实称差额（多退少不补）'),
                h(
                  'b',
                  { style: { color: Math.abs(diffTotal) > 2 ? 'var(--orange)' : 'var(--green)' } },
                  `${diffTotal >= 0 ? '+' : ''}¥${money(diffTotal)}`,
                ),
              ]),
              h('div', { class: 'money-row total' }, [h('span', null, '拣货后金额'), h('b', null, `¥${money(round2(o.amount + diffTotal))}`)]),
            ]),
            h('div', { class: 'pick-note' }, '散称商品按实称净重结算；差额在阈值内自动结案（多退少不补），超阈值需顾客确认。复核后锁定批次出库。'),
          ]),
          h(ModalFoot, { note: `库存锁定中 · 幂等键 ${o.no}` }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '稍后处理'),
              h('button', { class: 'btn btn-primary', onClick: () => store.confirmPick(o.no, weights.value) }, [
                h(Icon, { name: 'i-print' }),
                '完成拣货 · 打印标签',
              ]),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 订单明细 ============================ */

export const OrderDetailModal = defineComponent({
  name: 'OrderDetailModal',
  props: { no: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const order = computed(() => store.orders.find((o) => o.no === props.no))

    return () => {
      const o = order.value
      if (!o) return null
      return h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: `ORDER · ${o.no}`,
            title: '订单明细',
            sub: `${o.channel} · ${o.customer} · ${o.fulfillment} · 承诺 ${o.promise}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            ...o.items.map((it, idx) => {
              const price = productById(it.name)?.price ?? 0
              const qty = it.loose ? (it.weight ?? it.est ?? 0) / 0.5 : it.qty
              return h('div', { class: 'pick-line', key: idx, style: { gridTemplateColumns: '1fr 90px 90px' } }, [
                h('div', null, [h('span', { class: 'name' }, it.name), h('span', { class: 'batch' }, `${it.batch} · 库位 ${it.loc}`)]),
                h('div', { style: { textAlign: 'center' } }, it.loose ? `${Number(it.weight ?? it.est).toFixed(2)} kg` : `× ${it.qty}`),
                h('div', { style: { textAlign: 'right' }, class: 'num' }, `¥${money(price * qty)}`),
              ])
            }),
            h('div', { class: 'money-summary' }, [h('div', { class: 'money-row total' }, [h('span', null, '订单金额'), h('b', null, `¥${money(o.amount)}`)])]),
            h('div', { class: 'notice soft', style: { marginTop: '10px' } }, [
              h(Icon, { name: 'i-info' }),
              h('span', null, `当前节点：${o.status} · 已按近效期批次锁定库存；批次可追溯到供应商与到货验收单。`),
            ]),
          ]),
          h(ModalFoot, { note: `订单号 ${o.no}` }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '关闭'),
              h(
                'button',
                {
                  class: 'btn btn-primary',
                  onClick: () => {
                    store.showToast('小票已补打（演示）')
                    store.closeModal()
                  },
                },
                '补打小票',
              ),
            ],
          }),
        ],
      })
    }
  },
})

export default {}
</script>