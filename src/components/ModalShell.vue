<script lang="ts">
import { defineComponent, h, onMounted, onBeforeUnmount, Teleport, type PropType } from 'vue'
import Icon from './Icon.vue'

/**
 * 弹窗外壳：沿用设计稿的 .modal-layer / .modal 结构与动效，
 * 同时补齐 Esc 关闭与背景点击关闭。挂到 body，避免 .page transform 造成的裁剪。
 */
export default defineComponent({
  name: 'ModalShell',
  props: {
    onClose: { type: Function as PropType<() => void>, required: true },
    width: { type: String, default: undefined },
    className: { type: String, default: '' },
  },
  setup(props, { slots }) {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') props.onClose()
    }
    onMounted(() => document.addEventListener('keydown', onKey))
    onBeforeUnmount(() => document.removeEventListener('keydown', onKey))

    return () =>
      h(Teleport, { to: 'body' }, [
        h('div', { class: 'modal-layer open', 'aria-hidden': 'false' }, [
          h('div', { class: 'modal-backdrop', onClick: props.onClose }),
          h(
            'div',
            {
              class: `modal ${props.className}`.trim(),
              style: props.width ? { width: props.width } : undefined,
              role: 'dialog',
              'aria-modal': 'true',
            },
            slots.default ? slots.default() : [],
          ),
        ]),
      ])
  },
})

export const ModalHead = defineComponent({
  name: 'ModalHead',
  props: {
    kicker: { type: String, required: true },
    title: { type: String, required: true },
    sub: { default: undefined },
    onClose: { type: Function as PropType<() => void>, required: true },
  },
  setup(props, { slots }) {
    return () => {
      const sub = slots.sub ? slots.sub() : props.sub
      return h('div', { class: 'modal-head' }, [
        h('div', null, [
          h('div', { class: 'modal-kicker' }, props.kicker),
          h('h3', { class: 'modal-title' }, props.title),
          sub ? h('p', { class: 'modal-sub' }, sub) : null,
        ]),
        h('button', { class: 'modal-close', 'aria-label': '关闭', onClick: props.onClose }, [
          h(Icon, { name: 'i-close' }),
        ]),
      ])
    }
  },
})

export const ModalFoot = defineComponent({
  name: 'ModalFoot',
  props: {
    note: { default: undefined },
  },
  setup(props, { slots }) {
    return () => {
      const note = slots.note ? slots.note() : props.note
      return h('div', { class: 'modal-foot' }, [
        note ? h('span', { class: 'spacer' }, note) : null,
        slots.default ? slots.default() : null,
      ])
    }
  },
})
</script>