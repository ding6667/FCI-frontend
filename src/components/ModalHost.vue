<script lang="ts">
import { defineComponent, h } from 'vue'
import Icon from '@/components/Icon.vue'
import ModalShell, { ModalFoot, ModalHead } from '@/components/ModalShell.vue'
import { BatchCutModal, BatchDiscountModal, BatchWasteModal } from '@/features/expiry/modals.vue'
import { BatchTraceModal, ReplenishModal } from '@/features/inventory/modals.vue'
import { IssueCouponModal, MemberDetailModal, MemberRegisterModal } from '@/features/members/modals.vue'
import { OrderDetailModal, PickModal } from '@/features/orders/modals.vue'
import { CashModal, CouponPickerModal, MemberPickerModal, ReceiptModal, ScanModal } from '@/features/pos/modals.vue'
import * as ShiftModalModule from '@/features/shift/ShiftModal.vue'
import { useAppStore } from '@/store/useAppStore'

// 源以命名导出提供 ShiftModal；兼容 SFC 的默认/命名两种导出形态
const ShiftModal = (ShiftModalModule as { ShiftModal?: unknown; default?: unknown }).ShiftModal ?? ShiftModalModule.default

/** 全局弹窗宿主：由 store 中的判别联合驱动，替代原型的 openModal(html) */
export default defineComponent({
  name: 'ModalHost',
  setup() {
    const store = useAppStore()

    return () => {
      const modal = store.modal
      if (!modal) return null

      switch (modal.type) {
        case 'logout':
          return h(LogoutModal)
        case 'clearTicket':
          return h(ClearTicketModal)
        case 'shift':
          return h(ShiftModal)
        case 'memberPicker':
          return h(MemberPickerModal)
        case 'couponPicker':
          return h(CouponPickerModal)
        case 'cash':
          return h(CashModal)
        case 'scan':
          return h(ScanModal)
        case 'receipt':
          return h(ReceiptModal)
        case 'batch':
          return modal.mode === 'discount'
            ? h(BatchDiscountModal, { key: modal.id, id: modal.id })
            : modal.mode === 'cut'
              ? h(BatchCutModal, { key: modal.id, id: modal.id })
              : h(BatchWasteModal, { key: modal.id, id: modal.id })
        case 'pick':
          return h(PickModal, { key: modal.no, no: modal.no })
        case 'orderDetail':
          return h(OrderDetailModal, { key: modal.no, no: modal.no })
        case 'replenish':
          return h(ReplenishModal, { key: modal.id, id: modal.id })
        case 'batchTrace':
          return h(BatchTraceModal, { key: modal.id, id: modal.id })
        case 'memberDetail':
          return h(MemberDetailModal, { key: modal.id, id: modal.id })
        case 'issueCoupon':
          return h(IssueCouponModal, { key: modal.id, id: modal.id })
        case 'memberRegister':
          return h(MemberRegisterModal)
        default:
          return null
      }
    }
  },
})

const LogoutModal = defineComponent({
  name: 'LogoutModal',
  setup() {
    const store = useAppStore()

    return () =>
      h(ModalShell, { onClose: () => store.closeModal(), width: 'min(480px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'SIGN OUT',
            title: '退出门店台？',
            sub: '未完成的购物单会保留在当前班次，下次登录可继续。',
            onClose: () => store.closeModal(),
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'notice soft' }, [
              h(Icon, { name: 'i-shield' }),
              h('span', null, '敏感操作（改价、报损、退款、手工改重）均按授权额度留痕，退出不会清除操作记录。'),
            ]),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: () => store.closeModal() }, '继续当班'),
              h(
                'button',
                {
                  class: 'btn btn-primary',
                  onClick: () => {
                    store.signOut()
                    store.showToast('已退出门店台')
                  },
                },
                '退出登录',
              ),
            ],
          }),
        ],
      })
  },
})

const ClearTicketModal = defineComponent({
  name: 'ClearTicketModal',
  setup() {
    const store = useAppStore()

    return () =>
      h(ModalShell, { onClose: () => store.closeModal(), width: 'min(480px,100%)' }, {
        default: () => [
          h(ModalHead, {
            kicker: 'CANCEL TICKET',
            title: '清空当前购物单？',
            sub: '尚未收款，清空不会影响库存与会员资产。',
            onClose: () => store.closeModal(),
          }),
          h('div', { class: 'modal-body' }, [
            h('div', { class: 'notice amber' }, [
              h(Icon, { name: 'i-warn' }),
              h('span', null, '若顾客只是暂时离开，可先「挂单」，稍后取回继续结算。'),
            ]),
          ]),
          h(ModalFoot, null, {
            default: () => [
              h('button', { class: 'btn btn-ghost', onClick: () => store.closeModal() }, '取消'),
              h('button', { class: 'btn btn-danger', onClick: () => store.clearTicket() }, '确认清空'),
            ],
          }),
        ],
      })
  },
})
</script>