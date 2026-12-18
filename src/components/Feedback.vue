<script lang="ts">
import { defineComponent, h, ref, onMounted, onBeforeUnmount } from 'vue'
import { useAppStore } from '@/store/useAppStore'

/** 全局轻提示：沿用设计稿底部深绿胶囊样式 */
export const Toast = defineComponent({
  name: 'Toast',
  setup() {
    const store = useAppStore()
    return () =>
      h(
        'div',
        {
          class: `toast ${store.toast.visible ? 'show' : ''} ${store.toast.error ? 'error' : ''}`,
          role: 'status',
          'aria-live': 'polite',
        },
        store.toast.message,
      )
  },
})

/** 数字滚动：工作台 KPI 首次进入时递增到目标值 */
export const CountUp = defineComponent({
  name: 'CountUp',
  props: {
    value: { type: Number, required: true },
    decimals: { type: Number, default: 0 },
    duration: { type: Number, default: 720 },
  },
  setup(props) {
    const display = ref(props.value)
    let done = false
    let raf = 0

    onMounted(() => {
      if (done) return
      done = true
      const start = performance.now()
      const tick = (now: number) => {
        const p = Math.min(1, (now - start) / props.duration)
        const eased = 1 - Math.pow(1 - p, 3)
        display.value = props.value * eased
        if (p < 1) raf = requestAnimationFrame(tick)
      }
      raf = requestAnimationFrame(tick)
    })

    onBeforeUnmount(() => cancelAnimationFrame(raf))

    return () =>
      display.value.toLocaleString('zh-CN', {
        minimumFractionDigits: props.decimals,
        maximumFractionDigits: props.decimals,
      })
  },
})

export default Toast
</script>