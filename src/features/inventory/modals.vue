<script lang="ts">
import { defineComponent, h, ref, computed } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { formatQty, round2 } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

/** 可用量 = 在库 − 锁定；状态按可用量与水线判定（BR-03 / BR-18） */
export const inventoryStatus = (row: { onHand: number; locked: number; safety: number }) => {
  const avail = round2(row.onHand - row.locked)
  if (avail <= 0) return '缺货'
  if (avail < row.safety) return '偏紧'
  return '正常'
}

export const replenishQty = (row: { onHand: number; locked: number; safety: number; transit: number }) => {
  const avail = round2(row.onHand - row.locked)
  return Math.max(0, Math.ceil(row.safety * 1.5 - avail - row.transit))
}

/* ============================ 补货申请 ============================ */

export const ReplenishModal = defineComponent({
  name: 'ReplenishModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const row = computed(() => store.inventory.find((x) => x.id === props.id))
    const qty = ref(row.value ? Math.max(1, replenishQty(row.value)) : 1)

    return () => {
      const r = row.value
      if (!r) return null
      const avail = round2(r.onHand - r.locked)
      return h(ModalShell, { onClose: store.closeModal, width: 'min(480px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'REPLENISH · BR-03',
            title: `补货申请 · ${r.name}`,
            sub: `${r.batch} · 可用 ${formatQty(avail)} ${r.unit} · 安全线 ${r.safety} ${r.unit}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'form-grid' }, [
              h('label', null, [
                h('span', { class: 'field-label' }, '建议补货量'),
                h('input', {
                  class: 'field',
                  inputMode: 'numeric',
                  value: String(qty.value),
                  onInput: (e: Event) => (qty.value = parseInt((e.target as HTMLInputElement).value, 10) || 0),
                }),
              ]),
              h('label', null, [
                h('span', { class: 'field-label' }, '预计到货'),
                h('input', { class: 'field', value: '明天 06:00', readOnly: true }),
              ]),
              h('label', { class: 'full' }, [
                h('span', { class: 'field-label' }, '补货备注'),
                h('textarea', { class: 'field', placeholder: '选填：供应商 / 车辆 / 温区要求' }),
              ]),
            ]),
            h('div', { class: 'notice soft', style: { marginTop: '10px' } }, [
              h(Icon, { name: 'i-info' }),
              h('span', null, '补货申请推送采购；入库后按批次登记并同步渠道可售量。可售量 = 在库 − 锁定，不产生负库存。'),
            ]),
          ]),
          h(ModalFoot, { note: '采购建议依据近 7 日销量' }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
              h('button', { class: 'btn btn-primary', onClick: () => store.confirmReplenish(r.id, qty.value) }, '提交补货申请'),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 批次明细 ============================ */

export const BatchTraceModal = defineComponent({
  name: 'BatchTraceModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const row = computed(() => store.inventory.find((x) => x.id === props.id))

    return () => {
      const r = row.value
      if (!r) return null
      const avail = round2(r.onHand - r.locked)
      const status = inventoryStatus(r)
      return h(ModalShell, { onClose: store.closeModal, width: 'min(480px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: `BATCH TRACE · ${r.batch}`,
            title: `${r.name} · 批次明细`,
            sub: '批次为最小管理单位；库存、锁定、在途与渠道可售量实时联动。',
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'batch-detail-grid' }, [
              h('div', { class: 'batch-detail' }, [
                h('span', null, '在库 / 锁定'),
                h('b', null, `${formatQty(r.onHand)} / ${formatQty(r.locked)} ${r.unit}`),
              ]),
              h('div', { class: 'batch-detail' }, [
                h('span', null, '可用量'),
                h('b', null, `${formatQty(avail)} ${r.unit}`),
              ]),
              h('div', { class: 'batch-detail' }, [h('span', null, '安全库存'), h('b', null, `${r.safety} ${r.unit}`)]),
              h('div', { class: 'batch-detail' }, [h('span', null, '在途'), h('b', null, `${r.transit} ${r.unit}`)]),
              h('div', { class: 'batch-detail' }, [
                h('span', null, '小程序 / 美团 / 饿了么'),
                h('b', { class: 'sans' }, `${r.channel.mp} / ${r.channel.mt} / ${r.channel.ele}`),
              ]),
              h('div', { class: 'batch-detail' }, [h('span', null, '渠道同步'), h('b', { class: 'sans' }, r.sync)]),
            ]),
            h('div', { class: 'money-summary' }, [
              h('div', { class: 'money-row' }, [
                h('span', null, '可用量公式'),
                h('b', null, `在库 ${formatQty(r.onHand)} − 锁定 ${formatQty(r.locked)} = ${formatQty(avail)}`),
              ]),
              h('div', { class: 'money-row' }, [h('span', null, '批次状态'), h('b', null, status)]),
            ]),
            h('div', { class: 'notice soft', style: { marginTop: '10px' } }, [
              h(Icon, { name: 'i-shield' }),
              h('span', null, '渠道可售量按保守值下发（BR-18）；同步失败时宁可少卖不超卖。批次可追溯到验收单与供应商。'),
            ]),
          ]),
          h(ModalFoot, { note: '最近同步 10:02:48' }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '关闭'),
              h(
                'button',
                {
                  class: 'btn btn-primary',
                  onClick: () => {
                    store.closeModal()
                    store.openModal({ type: 'replenish', id: r.id })
                  },
                },
                '发起补货',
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