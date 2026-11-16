<script setup lang="ts">
import { computed } from 'vue'
import type { DayItem } from '../types'

const props = defineProps<{ days: DayItem[] }>()

const max = computed(() => Math.max(60, ...props.days.map((day) => day.minutes)))
const total = computed(() => props.days.reduce((sum, day) => sum + day.minutes, 0))
</script>

<template>
  <div>
    <div class="flex items-end justify-between gap-2 sm:gap-3">
      <div v-for="day in days" :key="day.date" class="flex flex-1 flex-col items-center gap-2">
        <span class="text-[10px] font-medium text-ink-faint">
          {{ day.minutes > 0 ? day.minutes : '–' }}
        </span>
        <div class="flex h-[104px] w-full items-end">
          <div
            class="w-full rounded-t-lg transition-all duration-500"
            :class="day.today ? 'bg-gradient-to-t from-primary to-primary-soft' : 'bg-primary/[0.18]'"
            :style="{
              height: `${Math.max(day.minutes === 0 ? 4 : 10, (day.minutes / max) * 100)}%`
            }"
            :title="`${day.date} ${day.minutes} 分钟`"
          />
        </div>
        <span class="text-[10px]" :class="day.today ? 'font-semibold text-primary' : 'text-ink-faint'">
          {{ day.label }}
        </span>
      </div>
    </div>
    <p class="mt-4 text-[11px] text-ink-faint">
      近 7 天累计 <span class="font-semibold text-ink">{{ total }}</span> 分钟，
      {{ total >= 180 ? '节奏稳定，保持这个强度。' : '把任务拆小一点，更容易连起来。' }}
    </p>
  </div>
</template>
