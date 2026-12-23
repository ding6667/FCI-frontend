<script lang="ts">
import { defineComponent, h, ref, computed } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { money, round2 } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

/* ============================ 临期折价 ============================ */

export const BatchDiscountModal = defineComponent({
  name: 'BatchDiscountModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const b = computed(() => store.batches.find((x) => x.id === props.id))
    const rate = ref(0.7)
    const busy = ref(false)

    const confirm = async () => {
      busy.value = true
      try {
        await store.applyBatchDiscount(props.id, rate.value)
      } finally {
        busy.value = false
      }
    }

    return () => {
      const batch = b.value
      if (!batch) return null

      const newPrice = round2(batch.price * rate.value)
      const below = newPrice < batch.cost
      const discountAmount = round2((batch.price - newPrice) * batch.stock)
      const autoPass = discountAmount <= store.approvalLimit

      return h(ModalShell, { onClose: store.closeModal, width: 'min(680px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'NEAR EXPIRY · BR-05 / BR-14',
            title: `临期折价 · ${batch.name}`,
            sub: `${batch.batch} · 剩余 ${batch.remain} 天 · 在库 ${batch.stock} ${batch.unit} · 成本线 ¥${money(batch.cost)}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'radio-cards' }, [
              h('button', { class: ['radio-card', rate.value === 0.7 ? 'active' : ''], onClick: () => (rate.value = 0.7) }, [
                h('b', null, '7 折'),
                h('span', null, [`新价 ¥${money(batch.price * 0.7)} / ${batch.unit}`, h('br'), '适合剩余 2–3 天']),
              ]),
              h('button', { class: ['radio-card', rate.value === 0.5 ? 'active' : ''], onClick: () => (rate.value = 0.5) }, [
                h('b', null, '5 折'),
                h('span', null, [`新价 ¥${money(batch.price * 0.5)} / ${batch.unit}`, h('br'), '适合 24 小时内到期']),
              ]),
            ]),
            h('div', { class: 'money-summary', style: { marginTop: '10px' } }, [
              h('div', { class: 'money-row' }, [h('span', null, '原售价'), h('b', null, `¥${money(batch.price)}`)]),
              h('div', { class: 'money-row' }, [
                h('span', null, '折后价'),
                h('b', { style: { color: 'var(--orange)' } }, `¥${money(newPrice)}`),
              ]),
              h('div', { class: 'money-row' }, [h('span', null, '成本保护线'), h('b', null, `¥${money(batch.cost)}`)]),
              h('div', { class: 'money-row' }, [
                h('span', null, `单件让利 / ${batch.unit}`),
                h('b', null, `¥${money(batch.price - newPrice)}`),
              ]),
              h('div', { class: 'money-row total' }, [
                h('span', null, `让利合计 · 在库 ${batch.stock} ${batch.unit}`),
                h('b', null, `¥${money(discountAmount)}`),
              ]),
            ]),
            below
              ? h('div', { class: 'notice amber' }, [
                  h(Icon, { name: 'i-warn' }),
                  h('span', null, [
                    `折后价 ¥${money(newPrice)} 低于成本保护线 ¥${money(batch.cost)}`,
                    autoPass
                      ? `，让利 ¥${money(discountAmount)} 在你的审批额度 ¥${money(store.approvalLimit)} 内，提交后自动通过并留痕（BR-14）。`
                      : `，让利 ¥${money(discountAmount)} 超出你的审批额度 ¥${money(store.approvalLimit)}，需店长审批后生效（BR-14）。`,
                  ]),
                ])
              : h('div', { class: 'notice green' }, [h(Icon, { name: 'i-shield' }), h('span', null, '折后价高于成本保护线，可直接生效。')]),
            h('div', { class: 'notice soft' }, [
              h(Icon, { name: 'i-info' }),
              h('span', null, '折价后写入价格计划（price_type=4），临期批次状态转为“折价中”；折后价不得低于成本保护线，低于成本需店长审批。'),
            ]),
          ]),
          h(ModalFoot, { note: below && !autoPass ? '提交后进入审批中心，通过前不改变售价' : '动作将写入处置记录' }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal, disabled: busy.value }, '取消'),
              h(
                'button',
                { class: below ? 'btn btn-orange' : 'btn btn-primary', onClick: confirm, disabled: busy.value },
                busy.value ? '提交中…' : below ? '提交审批' : `确认 ${rate.value === 0.7 ? '7' : '5'} 折`,
              ),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 转果切 ============================ */

export const BatchCutModal = defineComponent({
  name: 'BatchCutModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const b = computed(() => store.batches.find((x) => x.id === props.id))
    const busy = ref(false)

    const confirm = async () => {
      busy.value = true
      try {
        await store.applyBatchDisposition(props.id, 'cut')
      } finally {
        busy.value = false
      }
    }

    return () => {
      const batch = b.value
      if (!batch) return null
      return h(ModalShell, { onClose: store.closeModal, width: 'min(680px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'RE-PROCESS',
            title: `转果切 · ${batch.name}`,
            sub: `${batch.batch} · 在库 ${batch.stock} ${batch.unit} · 剩余 ${batch.remain} 天`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'notice green' }, [
              h(Icon, { name: 'i-check' }),
              h('span', null, '转果切可继续销售并减少报损；操作后生成加工领料单，原料按批次出库。'),
            ]),
            h('div', { class: 'batch-detail-grid' }, [
              h('div', { class: 'batch-detail' }, [h('span', null, '预计出品'), h('b', { class: 'sans' }, `${Math.floor(batch.stock * 0.8)} 盒`)]),
              h('div', { class: 'batch-detail' }, [h('span', null, '加工损耗'), h('b', { class: 'sans' }, '约 20%')]),
              h('div', { class: 'batch-detail' }, [
                h('span', null, '执行人'),
                h('b', { class: 'sans' }, `${store.employee.name || '店员'} · ${store.employee.role || '员工'}`),
              ]),
              h('div', { class: 'batch-detail' }, [h('span', null, '库存动作'), h('b', { class: 'sans' }, '原料出库 → 成品入库')]),
            ]),
          ]),
          h(ModalFoot, { note: '成品需重新登记批次' }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal, disabled: busy.value }, '取消'),
              h('button', { class: 'btn btn-primary', onClick: confirm, disabled: busy.value }, busy.value ? '处理中…' : '确认转果切'),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 报损 ============================ */

export const BatchWasteModal = defineComponent({
  name: 'BatchWasteModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const b = computed(() => store.batches.find((x) => x.id === props.id))
    const reason = ref('品质下降 · 不可售')
    const remark = ref('')
    const busy = ref(false)

    const confirm = async () => {
      busy.value = true
      try {
        await store.applyBatchDisposition(props.id, 'waste', { reason: reason.value, remark: remark.value })
      } finally {
        busy.value = false
      }
    }

    return () => {
      const batch = b.value
      if (!batch) return null
      const loss = round2(batch.cost * batch.stock)
      const autoPass = loss <= store.approvalLimit
      return h(ModalShell, { onClose: store.closeModal, width: 'min(680px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'WASTE · BR-07',
            title: `报损 · ${batch.name}`,
            sub: `${batch.batch} · 在库 ${batch.stock} ${batch.unit} · 成本 ¥${money(batch.cost * batch.stock)}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'notice red' }, [
              h(Icon, { name: 'i-warn' }),
              h('span', null, [
                `报损将写入损耗台账并扣减批次库存；本次损耗 ¥${money(loss)}，`,
                autoPass
                  ? `在你的审批额度 ¥${money(store.approvalLimit)} 内，提交后自动通过并留痕。`
                  : `超出你的审批额度 ¥${money(store.approvalLimit)}，需值班店长审批并上传凭证。`,
              ]),
            ]),
            h('label', { class: 'field-label', style: { marginTop: '10px', display: 'block' } }, '报损原因'),
            h(
              'select',
              { class: 'field', value: reason.value, onChange: (e: Event) => (reason.value = (e.target as HTMLSelectElement).value) },
              ['品质下降 · 不可售', '过期未售', '运损', '盘点差异'].map((o) => h('option', { value: o }, o)),
            ),
            h('label', { class: 'field-label', style: { marginTop: '9px', display: 'block' } }, '备注'),
            h('textarea', {
              class: 'field',
              placeholder: '选填：处置说明与凭证编号',
              value: remark.value,
              onInput: (e: Event) => (remark.value = (e.target as HTMLTextAreaElement).value),
            }),
          ]),
          h(ModalFoot, { note: autoPass ? '额度内自动通过，单号可查' : '审批人：值班店长' }, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal, disabled: busy.value }, '取消'),
              h('button', { class: 'btn btn-danger', onClick: confirm, disabled: busy.value }, busy.value ? '提交中…' : '确认报损'),
            ],
          }),
        ],
      })
    }
  },
})

export default {}
</script>