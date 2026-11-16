<script setup lang="ts">
import { computed } from 'vue'
import { Activity, Clock3, Flame, Gauge } from 'lucide-vue-next'
import type { Metric } from '../types'

const props = defineProps<{ metric: Metric; index: number }>()

const icon = computed(() => {
  const map: Record<string, any> = {
    mastery: Gauge,
    minutes: Clock3,
    streak: Flame,
    weak: Activity
  }
  return map[props.metric.key] ?? Gauge
})

const tone = computed(() => {
  const map: Record<string, string> = {
    mastery: 'from-primary/[0.12] to-primary/0 text-primary',
    minutes: 'from-mint/[0.12] to-mint/0 text-mint',
    streak: 'from-amber/[0.14] to-amber/0 text-amber',
    weak: 'from-rose/[0.12] to-rose/0 text-rose'
  }
  return map[props.metric.key] ?? 'from-primary/[0.12] to-primary/0 text-primary'
})
</script>

<template>
  <article
    class="card card-hover relative overflow-hidden p-5 animate-fadeUp"
    :style="{ animationDelay: `${index * 70}ms` }"
  >
    <div class="absolute inset-x-0 top-0 h-16 bg-gradient-to-b opacity-70" :class="tone" />
    <div class="relative flex items-start justify-between">
      <div>
        <p class="text-xs text-ink-soft">{{ metric.label }}</p>
        <p class="mt-2 flex items-baseline gap-1">
          <span class="text-[26px] font-semibold leading-none tracking-tight text-ink">
            {{ metric.value }}
          </span>
          <span class="text-xs text-ink-faint">{{ metric.unit }}</span>
        </p>
      </div>
      <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-white/80 ring-1 ring-surface-line">
        <component :is="icon" class="h-4 w-4" :class="tone.split(' ').pop()" />
      </span>
    </div>
    <p class="relative mt-3 text-[11px] text-ink-faint">{{ metric.hint }}</p>
  </article>
</template>
