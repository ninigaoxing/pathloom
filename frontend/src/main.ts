import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { GraphChart, RadarChart, LineChart, BarChart } from 'echarts/charts'
import {
  TooltipComponent,
  LegendComponent,
  GridComponent,
  TitleComponent,
  MarkLineComponent
} from 'echarts/components'
import App from './App.vue'
import router from './router'
import './index.css'

use([
  CanvasRenderer,
  GraphChart,
  RadarChart,
  LineChart,
  BarChart,
  TooltipComponent,
  LegendComponent,
  GridComponent,
  TitleComponent,
  MarkLineComponent
])

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
