<script setup lang="ts">
import { AlertCircle, Inbox, RefreshCw } from 'lucide-vue-next'

withDefaults(
  defineProps<{
    variant?: 'loading' | 'empty' | 'error'
    title?: string
    description?: string
    actionText?: string
    rows?: number
  }>(),
  {
    variant: 'loading',
    title: '暂时没有内容',
    description: '换个筛选条件或先完成一次操作，这里就会有数据了。',
    actionText: '',
    rows: 3
  }
)

const emit = defineEmits<{ (e: 'action'): void }>()
</script>

<template>
  <div v-if="variant === 'loading'" class="space-y-3" aria-busy="true" aria-label="加载中">
    <div v-for="i in rows" :key="i" class="skeleton h-16 w-full" />
    <div class="flex items-center gap-2 text-xs text-ink-faint">
      <RefreshCw class="h-3.5 w-3.5 animate-spin" />
      <span>正在整理你的学习数据…</span>
    </div>
  </div>

  <div
    v-else
    class="flex flex-col items-center justify-center gap-3 rounded-card border border-dashed border-surface-line bg-white/60 px-6 py-12 text-center"
  >
    <div
      class="flex h-12 w-12 items-center justify-center rounded-2xl"
      :class="variant === 'error' ? 'bg-rose/10 text-rose' : 'bg-primary-wash text-primary'"
    >
      <AlertCircle v-if="variant === 'error'" class="h-6 w-6" />
      <Inbox v-else class="h-6 w-6" />
    </div>
    <p class="text-sm font-medium text-ink">{{ title }}</p>
    <p class="max-w-md text-xs leading-relaxed text-ink-soft">{{ description }}</p>
    <button v-if="actionText" class="btn-ghost mt-1" type="button" @click="emit('action')">
      {{ actionText }}
    </button>
  </div>
</template>
