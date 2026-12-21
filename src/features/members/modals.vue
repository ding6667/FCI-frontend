<script lang="ts">
import { computed, defineComponent, h, onMounted, ref } from 'vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { money } from '@/lib/format'
import { useAppStore } from '@/store/useAppStore'

/* ============================ 会员详情 ============================ */

export const MemberDetailModal = defineComponent({
  name: 'MemberDetailModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const member = computed(() => store.members.find((m) => m.id === props.id))
    const pointsDelta = ref(100)
    const adjustPoints = () => {
      const delta = Number(pointsDelta.value) || 0
      void store.adjustMemberPoints(props.id, delta, '门店人工调整')
    }
    const rechargeAmount = ref(100)
    const giftAmount = ref(0)
    const showRecords = ref(false)
    const balance = computed(() => store.memberBalanceInfo)
    const doRecharge = () => {
      void store.rechargeMemberBalance(props.id, Number(rechargeAmount.value) || 0, Number(giftAmount.value) || 0)
    }
    const toggleRecords = async () => {
      await store.loadMemberBalanceRecords(props.id)
      showRecords.value = true
    }
    onMounted(() => {
      void store.loadMemberBalance(props.id)
    })
    return () => {
      const m = member.value
      if (!m) return null
      const body: unknown[] = [
        h('div', { class: 'money-row' }, [h('span', null, '本月订单'), h('b', null, String(m.monthOrders))]),
        h('div', { class: 'money-row' }, [h('span', null, '本月消费'), h('b', null, `¥${money(m.monthSpend)}`)]),
        h('div', { class: 'money-row' }, [h('span', null, '成长值'), h('b', null, String(m.growth))]),
        h('div', { class: 'money-row' }, [
          h('span', null, '储值余额'),
          h('b', null, balance.value ? `¥${money(Number(balance.value.balance || 0))}` : '—'),
        ]),
        h('div', { class: 'money-row' }, [
          h('span', null, '充值本金'),
          h('input', {
            class: 'field', type: 'number', style: { width: '110px' }, value: String(rechargeAmount.value),
            onInput: (e: Event) => (rechargeAmount.value = Number((e.target as HTMLInputElement).value) || 0),
          }),
        ]),
        h('div', { class: 'money-row' }, [
          h('span', null, '赠送金额'),
          h('input', {
            class: 'field', type: 'number', style: { width: '110px' }, value: String(giftAmount.value),
            onInput: (e: Event) => (giftAmount.value = Number((e.target as HTMLInputElement).value) || 0),
          }),
        ]),
        h('div', { class: 'money-row' }, [
          h('span', null, '积分调整'),
          h('input', {
            class: 'field', type: 'number', style: { width: '110px' }, value: String(pointsDelta.value),
            onInput: (e: Event) => (pointsDelta.value = parseInt((e.target as HTMLInputElement).value, 10) || 0),
          }),
        ]),
      ]
      if (showRecords.value) {
        const records = store.memberBalanceRecords
        body.push(
          h('div', { class: 'table-wrap', style: { marginTop: '8px' } },
            records.length
              ? records.map((r) =>
                  h('div', { class: 'money-row', key: String(r.id) }, [
                    h('span', null, `类型${String(r.changeType ?? '')} · ${String(r.refNo ?? '')}`),
                    h('b', null, `¥${money(Number(r.amount || 0))} → ¥${money(Number(r.afterBalance || 0))}`),
                  ]),
                )
              : [h('div', { class: 'empty', style: { padding: '10px', textAlign: 'center' } }, '暂无储值流水')]),
        )
      }
      return h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: 'MEMBER',
            title: m.name,
            sub: `${m.mask} · ${m.level} · 积分 ${m.points} · 券 ${m.coupons}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, body),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '关闭'),
              h('button', { class: 'btn btn-ghost', onClick: adjustPoints }, '调整积分'),
              h('button', { class: 'btn btn-ghost', onClick: toggleRecords }, '储值流水'),
              h('button', { class: 'btn btn-ghost', onClick: doRecharge }, '充值'),
              h('button', { class: 'btn btn-primary', onClick: () => store.openModal({ type: 'issueCoupon', id: m.id }) }, '发放优惠券'),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 发放优惠券 ============================ */

export const IssueCouponModal = defineComponent({
  name: 'IssueCouponModal',
  props: { id: { type: String, required: true } },
  setup(props) {
    const store = useAppStore()
    const selectedId = ref('')
    onMounted(async () => {
      await store.loadCouponTemplates()
      if (!selectedId.value) selectedId.value = store.couponTemplates[0]?.id ?? ''
    })
    return () => {
      const templates = store.couponTemplates
      const selected = templates.find((t) => t.id === selectedId.value)
      return h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, { kicker: 'COUPON', title: '发放优惠券', sub: '选择券模板后立即进入会员券包', onClose: store.closeModal }),
          h('div', { class: 'modal-body' }, [
            templates.length
              ? h(
                  'select',
                  {
                    class: 'field',
                    value: selectedId.value,
                    onChange: (e: Event) => (selectedId.value = (e.target as HTMLSelectElement).value),
                  },
                  templates.map((t) =>
                    h(
                      'option',
                      { value: t.id, key: t.id },
                      `${t.name}${t.threshold ? ` · 满¥${t.threshold}` : ''}${t.discount ? ` 减¥${t.discount}` : ''}`,
                    ),
                  ),
                )
              : h('div', { class: 'empty', style: { padding: '16px', textAlign: 'center' } }, '暂无可用券模板，请到营销后台配置'),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
              h(
                'button',
                {
                  class: 'btn btn-primary',
                  disabled: !selectedId.value,
                  onClick: () => store.issueCouponById(props.id, selectedId.value, selected?.name),
                },
                '确认发放',
              ),
            ],
          }),
        ],
      })
    }
  },
})

/* ============================ 注册会员 ============================ */

export const MemberRegisterModal = defineComponent({
  name: 'MemberRegisterModal',
  setup() {
    const store = useAppStore()
    const name = ref('')
    const phone = ref('')
    const submit = async () => {
      const err = await store.registerMember({ name: name.value.trim(), phone: phone.value.trim() })
      if (err) store.showToast(err, true)
    }
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, { kicker: 'NEW MEMBER', title: '注册会员', sub: '手机号即会员账号，注册后自动发放新人券', onClose: store.closeModal }),
          h('div', { class: 'modal-body' }, [
            h('input', {
              class: 'field',
              placeholder: '会员昵称',
              value: name.value,
              onInput: (e: Event) => (name.value = (e.target as HTMLInputElement).value),
            }),
            h('input', {
              class: 'field',
              placeholder: '手机号',
              inputMode: 'tel',
              value: phone.value,
              onInput: (e: Event) => (phone.value = (e.target as HTMLInputElement).value),
            }),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
              h('button', { class: 'btn btn-primary', onClick: submit }, '确认注册'),
            ],
          }),
        ],
      })
  },
})

export default {}
</script>