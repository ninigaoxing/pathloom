<script setup lang="ts">
import { CheckCircle2, AlertCircle, Info } from 'lucide-vue-next'
import { useToastStore } from '../stores/toast'

const toast = useToastStore()

const iconOf = (kind: string) => {
  if (kind === 'success') return CheckCircle2
  if (kind === 'error') return AlertCircle
  return Info
}

const toneOf = (kind: string) => {
  if (kind === 'success') return 'text-mint border-mint/25 bg-white'
  if (kind === 'error') return 'text-rose border-rose/25 bg-white'
  return 'text-primary border-primary/20 bg-white'
}
</script>

<template>
  <div
    class="pointer-events-none fixed inset-x-0 top-5 z-[60] flex flex-col items-center gap-2 px-4"
    role="status"
    aria-live="polite"
  >
    <transition-group name="toast">
      <div
        v-for="item in toast.items"
        :key="item.id"
        class="pointer-events-auto flex items-center gap-2.5 rounded-pill border px-4 py-2.5 text-sm shadow-lift"
        :class="toneOf(item.kind)"
      >
        <component :is="iconOf(item.kind)" class="h-4 w-4 shrink-0" />
        <span class="text-ink">{{ item.text }}</span>
      </div>
    </transition-group>
  </div>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 0.24s cubic-bezier(0.22, 1, 0.36, 1);
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(-8px) scale(0.98);
}
</style>
