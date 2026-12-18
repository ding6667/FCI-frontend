<script lang="ts">
import { computed, defineComponent, h, ref } from 'vue'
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
    return () => {
      const m = member.value
      if (!m) return null
      return h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, {
            kicker: 'MEMBER',
            title: m.name,
            sub: `${m.mask} · ${m.level} · 积分 ${m.points} · 券 ${m.coupons}`,
            onClose: store.closeModal,
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'money-row' }, [h('span', null, '本月订单'), h('b', null, String(m.monthOrders))]),
            h('div', { class: 'money-row' }, [h('span', null, '本月消费'), h('b', null, `¥${money(m.monthSpend)}`)]),
            h('div', { class: 'money-row' }, [h('span', null, '成长值'), h('b', null, String(m.growth))]),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '关闭'),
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
    const title = ref('新人券 ¥10')
    return () =>
      h(ModalShell, { onClose: store.closeModal }, {
        default: () => [
          h(ModalHead, { kicker: 'COUPON', title: '发放优惠券', sub: '确认后立即进入会员券包', onClose: store.closeModal }),
          h('div', { class: 'modal-body' }, [
            h('input', {
              class: 'field',
              placeholder: '券名称',
              value: title.value,
              onInput: (e: Event) => (title.value = (e.target as HTMLInputElement).value),
            }),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: store.closeModal }, '取消'),
              h('button', { class: 'btn btn-primary', onClick: () => store.issueCoupon(props.id, title.value.trim() || '优惠券') }, '确认发放'),
            ],
          }),
        ],
      })
  },
})

/* ============================ 注册会员 ============================ */

export const MemberRegisterModal = defineComponent({
  name: 'MemberRegisterModal',
  setup() {
    const store = useAppStore()
    const name = ref('')
    const phone = ref('')
    const submit = () => {
      const err = store.registerMember({ name: name.value.trim(), phone: phone.value.trim() })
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