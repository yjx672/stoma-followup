import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Vant from 'vant'
import 'vant/lib/index.css'

import App from './App.vue'
import router from './router'
import './styles/aging-friendly.css'

createApp(App)
  .use(createPinia())
  .use(Vant)
  .use(router)
  .mount('#app')