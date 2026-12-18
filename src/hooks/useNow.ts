import { onUnmounted, ref } from 'vue'
import { demoNow } from '@/lib/format'

/** 演示时钟：每秒推进一次，页面刷新时间统一来源于此 */
export function useNow(interval = 1000) {
  const now = ref(demoNow())

  const timer = window.setInterval(() => {
    now.value = demoNow()
  }, interval)

  onUnmounted(() => {
    window.clearInterval(timer)
  })

  return now
}
