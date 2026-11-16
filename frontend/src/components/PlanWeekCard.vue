<script setup lang="ts">
import { ArrowDown, ArrowUp, Check, Clock3 } from 'lucide-vue-next'
import type { PlanWeek, PlanTask } from '../types'

const props = defineProps<{ week: PlanWeek; index: number; busyId: number | null }>()
const emit = defineEmits<{
  (e: 'toggle', id: number): void
  (e: 'adjust', id: number, minutes: number): void
  (e: 'move', id: number, direction: 'up' | 'down'): void
}>()

const minuteOptions = [30, 45, 60, 90, 120]

function onChangeMinutes(task: PlanTask, event: Event) {
  const value = Number((event.target as HTMLSelectElement).value)
  if (value && value !== task.estMinutes) {
    emit('adjust', task.id, value)
  }
}

const done = () => props.week.doneCount === props.week.totalCount && props.week.totalCount > 0
</script>

<template>
  <article class="relative pl-9 animate-fadeUp" :style="{ animationDelay: `${index * 90}ms` }">
    <span
      class="absolute left-0 top-1.5 flex h-6 w-6 items-center justify-center rounded-full border-2 text-[10px] font-semibold"
      :class="done() ? 'border-mint bg-mint text-white' : 'border-primary/30 bg-white text-primary'"
    >
      <Check v-if="done()" class="h-3 w-3" />
      <template v-else>{{ week.weekIndex }}</template>
    </span>

    <div class="card p-4">
      <header class="flex flex-wrap items-center justify-between gap-2">
        <div class="min-w-0">
          <p class="text-[11px] text-ink-faint">第 {{ week.weekIndex }} 周</p>
          <h3 class="truncate text-sm font-semibold text-ink">{{ week.theme }}</h3>
        </div>
        <div class="flex items-center gap-2 text-[11px] text-ink-faint">
          <span class="chip bg-surface-muted text-ink-soft">
            <Clock3 class="h-3 w-3" /> {{ week.minutes }} 分钟
          </span>
          <span class="chip" :class="done() ? 'bg-mint/10 text-mint' : 'bg-primary-wash text-primary'">
            {{ week.doneCount }}/{{ week.totalCount }}
          </span>
        </div>
      </header>

      <ul class="mt-3 space-y-1.5">
        <li
          v-for="(task, taskIndex) in week.tasks"
          :key="task.id"
          class="group flex items-start gap-3 rounded-xl px-2 py-2 transition hover:bg-surface-muted/70"
        >
          <button
            type="button"
            class="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full border transition"
            :class="
              task.status === 'done'
                ? 'border-mint bg-mint text-white'
                : 'border-surface-line text-transparent hover:border-primary hover:text-primary'
            "
            :disabled="busyId === task.id"
            :aria-label="task.status === 'done' ? '取消完成' : '标记完成'"
            @click="emit('toggle', task.id)"
          >
            <Check class="h-3 w-3" />
          </button>

          <div class="min-w-0 flex-1">
            <p
              class="text-sm leading-snug transition"
              :class="task.status === 'done' ? 'text-ink-faint line-through' : 'text-ink'"
            >
              {{ task.title }}
            </p>
            <p v-if="task.detail" class="mt-0.5 line-clamp-2 text-[11px] leading-relaxed text-ink-faint">
              {{ task.detail }}
            </p>
            <button
              v-if="task.kpName"
              type="button"
              class="mt-1 rounded-pill bg-primary-wash/70 px-2 py-0.5 text-[10px] text-primary transition hover:bg-primary-wash"
            >
              # {{ task.kpName }}
            </button>
          </div>

          <div class="flex shrink-0 items-center gap-1 opacity-0 transition group-hover:opacity-100 focus-within:opacity-100">
            <button
              type="button"
              class="rounded-lg p-1 text-ink-faint transition hover:bg-white hover:text-primary disabled:opacity-30"
              :disabled="taskIndex === 0"
              aria-label="上移"
              @click="emit('move', task.id, 'up')"
            >
              <ArrowUp class="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              class="rounded-lg p-1 text-ink-faint transition hover:bg-white hover:text-primary disabled:opacity-30"
              :disabled="taskIndex === week.tasks.length - 1"
              aria-label="下移"
              @click="emit('move', task.id, 'down')"
            >
              <ArrowDown class="h-3.5 w-3.5" />
            </button>
            <select
              class="cursor-pointer rounded-lg border border-surface-line bg-white px-1.5 py-0.5 text-[10px] text-ink-soft focus:outline-none"
              :value="task.estMinutes"
              aria-label="调整时长"
              @change="onChangeMinutes(task, $event)"
            >
              <option v-for="minute in minuteOptions" :key="minute" :value="minute">{{ minute }}′</option>
            </select>
          </div>
        </li>
      </ul>
    </div>
  </article>
</template>
