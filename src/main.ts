import { createPinia } from 'pinia'
import { createApp } from 'vue'
import Antd from 'ant-design-vue'
import './index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)

// Pinia 先于 router 安装：路由守卫里会读取登录态
app.use(createPinia())
app.use(router)
app.use(Antd)

app.mount('#root')