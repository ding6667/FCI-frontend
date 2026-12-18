<script setup lang="ts">
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import dayjs from 'dayjs'
import 'dayjs/locale/zh-cn'
import { onBeforeUnmount, onMounted, watch } from 'vue'
import { IS_API_MODE } from '@/api/env'
import { UNAUTHORIZED_EVENT } from '@/api/http'
import { Toast } from '@/components/Feedback.vue'
import IconSprite from '@/components/IconSprite.vue'
import { useAppStore } from '@/store/useAppStore'

dayjs.locale('zh-cn')

/** Ant Design 主题令牌与门店台设计稿对齐，后续表单/日期/上传等组件可直接沿用 */
const theme = {
  token: {
    colorPrimary: '#2F6B49',
    colorSuccess: '#2F6B49',
    colorWarning: '#D69B22',
    colorError: '#C23A28',
    colorInfo: '#2F6B49',
    colorTextBase: '#1B2A20',
    colorBgBase: '#FFFFFF',
    colorBgContainer: '#FFFFFF',
    colorBorder: '#CBD0CA',
    borderRadius: 8,
    fontFamily: '"PingFang SC","Microsoft YaHei","Hiragino Sans GB",sans-serif',
    fontSize: 13,
    controlHeight: 40,
    wireframe: false,
  },
  components: {
    Table: { headerBg: '#F5F7F4', borderColor: '#E3E6E1' },
    Modal: { borderRadiusLG: 13 },
    Tooltip: { colorBgSpotlight: '#102E22' },
  },
}

const appStore = useAppStore()

// 任一请求 401 且刷新失败 → 清空登录态并跳回 S1；已登出时忽略，避免重复触发
const onUnauthorized = () => {
  if (appStore.loggedIn) appStore.signOut()
}

// 登录后（真实模式）拉取只读业务数据；失败仅提示并保留演示数据
const loadBizData = async () => {
  if (!IS_API_MODE || !appStore.loggedIn) return
  const { ok, failed } = await appStore.refreshBizData()
  if (!ok) appStore.showToast(`${failed.join('、')}数据加载失败，已回退演示数据`, true)
}

// 登录态从 sessionStorage 恢复或登录成功时触发；mock 模式 loadBizData 内部直接跳过
watch(
  () => appStore.loggedIn,
  (loggedIn) => {
    if (loggedIn) void loadBizData()
  },
  { immediate: true },
)

onMounted(() => {
  document.documentElement.lang = 'zh-CN'

  // 刷新页面后用 sessionStorage 里的令牌恢复身份（employee-api.md §1.3）
  void appStore.restoreSession()

  window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
})

onBeforeUnmount(() => {
  window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized)
})
</script>

<template>
  <a-config-provider :locale="zhCN" :theme="theme">
    <RouterView />
    <Toast />
    <IconSprite />
    <div v-if="appStore.bizLoading" class="biz-loading">正在加载门店数据…</div>
  </a-config-provider>
</template>

<style scoped>
.biz-loading {
  position: fixed;
  inset: 0;
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(255, 255, 255, 0.72);
  color: #2f6b49;
  font-size: 14px;
  letter-spacing: 0.5px;
}
</style>