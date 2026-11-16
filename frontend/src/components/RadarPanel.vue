<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import type { RadarItem } from '../types'

const props = defineProps<{ items: RadarItem[] }>()

const ready = computed(() => props.items.length >= 3)

const option = computed(() => ({
  tooltip: { trigger: 'item' },
  radar: {
    center: ['50%', '54%'],
    radius: '68%',
    indicator: props.items.map((item) => ({ name: item.name, max: 100 })),
    axisName: { color: '#5A6178', fontSize: 11 },
    splitLine: { lineStyle: { color: 'rgba(58, 91, 217, 0.12)' } },
    axisLine: { lineStyle: { color: 'rgba(58, 91, 217, 0.18)' } },
    splitArea: {
      areaStyle: {
        color: ['rgba(246, 247, 251, 0.75)', 'rgba(255, 255, 255, 0.95)']
      }
    }
  },
  series: [
    {
      type: 'radar',
      symbolSize: 5,
      data: [
        {
          value: props.items.map((item) => item.mastery),
          name: '掌握度',
          lineStyle: { color: '#3A5BD9', width: 2 },
          itemStyle: { color: '#3A5BD9' },
          areaStyle: {
            color: {
              type: 'radial',
              x: 0.5,
              y: 0.5,
              r: 0.8,
              colorStops: [
                { offset: 0, color: 'rgba(108, 140, 255, 0.34)' },
                { offset: 1, color: 'rgba(58, 91, 217, 0.08)' }
              ]
            }
          }
        }
      ]
    }
  ]
}))
</script>

<template>
  <div class="h-[268px] w-full">
    <VChart v-if="ready" class="h-full w-full" :option="option" autoresize />
    <div v-else class="flex h-full flex-col items-center justify-center gap-2 text-center">
      <p class="text-xs text-ink-faint">章节维度不足 3 个，暂无雷达</p>
      <p class="text-[11px] text-ink-faint">先在图谱中标记知识点，再回来查看结构分布</p>
    </div>
  </div>
</template>
