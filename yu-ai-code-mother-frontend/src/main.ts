import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'

import Antd from 'ant-design-vue'
import 'ant-design-vue/dist/reset.css'

// 导入 highlight.js 样式
import 'highlight.js/styles/github.css'

// 导入响应式样式
import '@/assets/styles/responsive.css'

import '@/access'
import { useThemeStore } from './stores/theme'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(Antd)

app.mount('#app')

const themeStore = useThemeStore()
themeStore.init()
