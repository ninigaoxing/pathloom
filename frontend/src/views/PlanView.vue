<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { CalendarDays, Check, Loader2, Route as RouteIcon, Sparkles, Timer, Wand2 } from 'lucide-vue-next'
import PlanWeekCard from '../components/PlanWeekCard.vue'
import StateView from '../components/StateView.vue'
import { planApi } from '../api'
import { useCourseStore } from '../stores/course'
import { useToastStore } from '../stores/toast'
import type { StudyPlan } from '../types'

const courseStore = useCourseStore()
const toast = useToastStore()

const plan = ref<StudyPlan | null>(null)
const status = ref<'loading' | 'ready' | 'error'>('loading')
const generating = ref(false)
const busyId = ref<number | null>(null)
const stepIndex = ref(0)
let timer: number | undefined

const form = ref({ goal: '', deadline: '', weeklyHours: 6 })

const presets = [
  '期末前拿下图算法与动态规划',
  '两周内补齐数据结构基础，能独立做题',
  '把薄弱章节重新过一遍，掌握度上 70'
]

const steps = ['解析你的目标与时间预算', '匹配课程知识点与前置关系', '按周排布任务与时长']

const deadlineMin = new Date(Date.now() + 86400000).toISOString().slice(0, 10)

const summary = computed(() => (plan.value ? plan.value.summary || '路径已生成' : ''))

function load() {
  status.value = 'loading'
  planApi
    .active()
    .then((result) => {
      plan.value = result
      status.value = 'ready'
    })
    .catch((error: Error) => {
      console.error('加载路径失败', error)
      status.value = 'error'
    })
}

onMounted(async () => {
  await courseStore.load()
  load()
})

watch(
  () => courseStore.currentId,
  () => load()
)

function startTicker() {
  stepIndex.value = 0
  window.clearInterval(timer)
  timer = window.setInterval(() => {
    if (stepIndex.value < steps.length - 1) stepIndex.value += 1
  }, 1100)
}

function generate() {
  if (!form.value.goal.trim()) {
    toast.push('error', '先写一句可衡量的学习目标')
    return
  }
  generating.value = true
  startTicker()
  planApi
    .generate({
      courseId: courseStore.currentId,
      goal: form.value.goal.trim(),
      deadline: form.value.deadline || null,
      weeklyHours: form.value.weeklyHours
    })
    .then((result) => {
      plan.value = result
      status.value = 'ready'
      toast.push('success', result.usedAi ? 'AI 已生成学习路径' : '已按掌握度生成路径（规则引擎）')
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      window.clearInterval(timer)
      generating.value = false
    })
}

function toggle(id: number) {
  busyId.value = id
  planApi
    .toggle(id)
    .then((result) => {
      plan.value = result
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      busyId.value = null
    })
}

function adjust(id: number, minutes: number) {
  planApi
    .adjust(id, { estMinutes: minutes })
    .then((result) => {
      plan.value = result
      toast.push('success', '任务时长已调整')
    })
    .catch((error: Error) => toast.push('error', error.message))
}

function move(id: number, direction: 'up' | 'down') {
  planApi
    .move(id, direction)
    .then((result) => {
      plan.value = result
    })
    .catch((error: Error) => toast.push('error', error.message))
}

function usePreset(text: string) {
  form.value.goal = text
}
</script>

<template>
  <div class="grid gap-4 xl:grid-cols-[360px_1fr]">
    <!-- 目标设置 -->
    <section class="space-y-4">
      <article class="card p-5">
        <div class="flex items-center gap-2">
          <span class="flex h-8 w-8 items-center justify-center rounded-xl bg-primary-wash text-primary">
            <Wand2 class="h-4 w-4" />
          </span>
          <div>
            <h2 class="text-sm font-semibold text-ink">告诉知径你的目标</h2>
            <p class="text-[11px] text-ink-faint">目标越具体，路径越可执行</p>
          </div>
        </div>

        <label class="mt-5 block">
          <span class="mb-1.5 block text-xs font-medium text-ink-soft">课程</span>
          <select
            class="field cursor-pointer"
            :value="courseStore.currentId"
            @change="courseStore.setCurrent(Number(($event.target as HTMLSelectElement).value))"
          >
            <option v-for="course in courseStore.courses" :key="course.id" :value="course.id">
              {{ course.name }}
            </option>
          </select>
        </label>

        <label class="mt-4 block">
          <span class="mb-1.5 block text-xs font-medium text-ink-soft">学习目标</span>
          <textarea
            v-model="form.goal"
            class="field min-h-[92px] resize-none leading-relaxed"
            maxlength="200"
            placeholder="例如：三周内掌握图算法与动态规划，能独立完成中等难度综合题"
          />
        </label>
        <div class="mt-2 flex flex-wrap gap-1.5">
          <button
            v-for="preset in presets"
            :key="preset"
            type="button"
            class="rounded-pill border border-surface-line px-2.5 py-1 text-[10px] text-ink-soft transition hover:border-primary-soft hover:text-primary"
            @click="usePreset(preset)"
          >
            {{ preset.slice(0, 12) }}…
          </button>
        </div>

        <div class="mt-4 grid grid-cols-2 gap-3">
          <label class="block">
            <span class="mb-1.5 flex items-center gap-1 text-xs font-medium text-ink-soft">
              <CalendarDays class="h-3.5 w-3.5" /> 截止日期
            </span>
            <input v-model="form.deadline" class="field" type="date" :min="deadlineMin" />
          </label>
          <div>
            <span class="mb-1.5 flex items-center justify-between text-xs font-medium text-ink-soft">
              <span class="flex items-center gap-1"><Timer class="h-3.5 w-3.5" /> 每周</span>
              <span class="text-primary">{{ form.weeklyHours }}h</span>
            </span>
            <input v-model.number="form.weeklyHours" type="range" min="1" max="20" class="w-full accent-[#3A5BD9]" />
          </div>
        </div>

        <button class="btn-primary mt-5 w-full !py-3" type="button" :disabled="generating" @click="generate">
          <Loader2 v-if="generating" class="h-4 w-4 animate-spin" />
          <Sparkles v-else class="h-4 w-4" />
          {{ generating ? '正在规划…' : plan ? '重新生成路径' : '生成学习路径' }}
        </button>

        <div v-if="generating" class="mt-4 space-y-2">
          <div
            v-for="(step, i) in steps"
            :key="step"
            class="flex items-center gap-2 rounded-xl px-2.5 py-1.5 text-[11px] transition"
            :class="i <= stepIndex ? 'bg-primary-wash/70 text-primary-deep' : 'text-ink-faint'"
          >
            <Loader2 v-if="i === stepIndex" class="h-3 w-3 animate-spin" />
            <Check v-else-if="i < stepIndex" class="h-3 w-3 text-mint" />
            <span v-else class="h-3 w-3 rounded-full border border-current opacity-40" />
            {{ step }}
          </div>
          <p class="pt-1 text-[10px] text-ink-faint">
            模型不可用时会自动切换到规则引擎，路径照常生成。
          </p>
        </div>
      </article>

      <article v-if="plan" class="card p-5">
        <p class="eyebrow">当前目标</p>
        <p class="mt-1.5 text-sm leading-relaxed text-ink">{{ plan.goal }}</p>
        <div class="mt-3 flex flex-wrap gap-1.5 text-[11px]">
          <span class="chip bg-surface-muted text-ink-soft">{{ plan.courseName }}</span>
          <span class="chip bg-surface-muted text-ink-soft">{{ plan.totalWeeks }} 周</span>
          <span class="chip bg-surface-muted text-ink-soft">每周 {{ plan.weeklyHours }}h</span>
          <span
            class="chip"
            :class="plan.usedAi ? 'bg-primary-wash text-primary' : 'bg-mint/10 text-mint'"
          >
            {{ plan.usedAi ? 'AI 生成' : '规则引擎' }}
          </span>
        </div>
        <div class="mt-4">
          <div class="mb-1.5 flex items-center justify-between text-[11px] text-ink-faint">
            <span>整体进度</span>
            <span class="font-semibold text-ink">{{ plan.progress }}%</span>
          </div>
          <div class="h-2 w-full overflow-hidden rounded-pill bg-surface-line">
            <div
              class="h-full rounded-pill bg-gradient-to-r from-primary-soft to-primary-deep transition-all duration-700"
              :style="{ width: `${plan.progress}%` }"
            />
          </div>
        </div>
      </article>
    </section>

    <!-- 周计划 -->
    <section class="min-w-0">
      <StateView v-if="status === 'loading'" variant="loading" :rows="4" />
      <StateView
        v-else-if="status === 'error'"
        variant="error"
        title="路径加载失败"
        description="后端服务可能没有启动，确认后重试一次。"
        action-text="重新加载"
        @action="load"
      />

      <StateView
        v-else-if="!plan"
        variant="empty"
        title="还没有学习路径"
        description="在左侧写下目标与截止时间，知径会把课程知识点拆成每周能完成的小任务。"
      />

      <div v-else class="space-y-3">
        <header class="flex flex-wrap items-center justify-between gap-2 rounded-card border border-white/70 bg-white/70 px-5 py-3.5 shadow-soft backdrop-blur">
          <div class="flex items-center gap-3">
            <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-primary-wash text-primary">
              <RouteIcon class="h-4 w-4" />
            </span>
            <div>
              <h2 class="text-sm font-semibold text-ink">逐周推进</h2>
              <p class="text-[11px] text-ink-faint">{{ summary }}</p>
            </div>
          </div>
          <span class="text-[11px] text-ink-faint">共 {{ plan.weeks.length }} 周 · 勾选即回写掌握度</span>
        </header>

        <div class="relative space-y-3">
          <span class="absolute bottom-4 left-[11px] top-4 w-px bg-surface-line" aria-hidden="true" />
          <PlanWeekCard
            v-for="(week, index) in plan.weeks"
            :key="week.weekIndex"
            :week="week"
            :index="index"
            :busy-id="busyId"
            @toggle="toggle"
            @adjust="adjust"
            @move="move"
          />
        </div>
      </div>
    </section>
  </div>
</template>
