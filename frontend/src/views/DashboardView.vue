<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Check, Sparkles, Target, TrendingUp } from 'lucide-vue-next'
import MetricCard from '../components/MetricCard.vue'
import RadarPanel from '../components/RadarPanel.vue'
import WeekBars from '../components/WeekBars.vue'
import StateView from '../components/StateView.vue'
import { dashboardApi, planApi } from '../api'
import { useCourseStore } from '../stores/course'
import { useToastStore } from '../stores/toast'
import type { DashboardData } from '../types'

const courseStore = useCourseStore()
const toast = useToastStore()
const router = useRouter()

const data = ref<DashboardData | null>(null)
const status = ref<'loading' | 'ready' | 'error'>('loading')
const toggling = ref<number | null>(null)

const today = new Intl.DateTimeFormat('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'long'
}).format(new Date())

const progress = computed(() => data.value?.planProgress ?? 0)
const circumference = 2 * Math.PI * 34

function load() {
  status.value = 'loading'
  dashboardApi
    .load(courseStore.currentId || undefined)
    .then((result) => {
      data.value = result
      status.value = 'ready'
    })
    .catch((error: Error) => {
      console.error('看板加载失败', error)
      status.value = 'error'
    })
}

onMounted(async () => {
  await courseStore.load()
  load()
})

watch(
  () => courseStore.currentId,
  (id) => {
    if (id) load()
  }
)

function toggleTask(id: number) {
  toggling.value = id
  planApi
    .toggle(id)
    .then(() => {
      toast.push('success', '掌握度已同步更新')
      load()
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      toggling.value = null
    })
}
</script>

<template>
  <div class="space-y-5">
    <!-- 头部问候 -->
    <section class="relative overflow-hidden rounded-card border border-white/70 bg-white/75 p-6 shadow-soft backdrop-blur-xl sm:p-7">
      <div class="pointer-events-none absolute -right-16 -top-24 h-64 w-64 rounded-full bg-primary/[0.12] blur-3xl" />
      <div class="relative flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <p class="eyebrow">{{ today }}</p>
          <h2 class="mt-2 text-2xl font-semibold tracking-tight text-ink">
            {{ data?.greeting ?? '你好' }}
          </h2>
          <p class="mt-2 max-w-xl text-sm leading-relaxed text-ink-soft">
            当前聚焦 <span class="font-medium text-primary">{{ data?.courseName || '课程' }}</span>，
            {{
              data?.hasPlan
                ? '路径已经铺好，今天只需完成下一小块。'
                : '还没有学习路径，先生成一份，再开始按周推进。'
            }}
          </p>
        </div>

        <div class="flex items-center gap-4">
          <div class="relative h-[92px] w-[92px] shrink-0">
            <svg viewBox="0 0 80 80" class="h-full w-full -rotate-90">
              <circle cx="40" cy="40" r="34" fill="none" stroke="rgba(58,91,217,0.12)" stroke-width="7" />
              <circle
                cx="40"
                cy="40"
                r="34"
                fill="none"
                stroke="url(#grad)"
                stroke-width="7"
                stroke-linecap="round"
                :stroke-dasharray="circumference"
                :stroke-dashoffset="circumference * (1 - progress / 100)"
                class="transition-all duration-700"
              />
              <defs>
                <linearGradient id="grad" x1="0" y1="0" x2="1" y2="1">
                  <stop offset="0%" stop-color="#6C8CFF" />
                  <stop offset="100%" stop-color="#233C9E" />
                </linearGradient>
              </defs>
            </svg>
            <div class="absolute inset-0 flex flex-col items-center justify-center">
              <span class="text-base font-semibold text-ink">{{ progress }}%</span>
              <span class="text-[10px] text-ink-faint">路径进度</span>
            </div>
          </div>
          <button class="btn-primary" type="button" @click="router.push({ name: 'plan' })">
            <Sparkles class="h-4 w-4" />
            {{ data?.hasPlan ? '查看路径' : '生成学习路径' }}
          </button>
        </div>
      </div>
    </section>

    <StateView
      v-if="status === 'loading'"
      variant="loading"
      :rows="4"
    />
    <StateView
      v-else-if="status === 'error'"
      variant="error"
      title="看板数据没能加载出来"
      description="后端服务可能未启动或数据库连接异常，确认服务后重试。"
      action-text="重新加载"
      @action="load"
    />

    <template v-else-if="data">
      <!-- 指标卡 -->
      <section class="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard
          v-for="(metric, index) in data.metrics"
          :key="metric.key"
          :metric="metric"
          :index="index"
        />
      </section>

      <!-- 雷达 + 周节奏 -->
      <section class="grid gap-4 lg:grid-cols-[1.05fr_1fr]">
        <article class="card p-5">
          <header class="flex items-center justify-between">
            <div>
              <h3 class="text-sm font-semibold text-ink">章节掌握度</h3>
              <p class="mt-1 text-[11px] text-ink-faint">按章节聚合，缺口越大越靠外</p>
            </div>
            <span class="chip bg-primary-wash text-primary">
              <TrendingUp class="h-3 w-3" /> 均值 {{ data.avgMastery }}%
            </span>
          </header>
          <RadarPanel :items="data.radar" />
        </article>

        <article class="card p-5">
          <header class="flex items-center justify-between">
            <div>
              <h3 class="text-sm font-semibold text-ink">这周的学习节奏</h3>
              <p class="mt-1 text-[11px] text-ink-faint">已完成任务的时长按天归集</p>
            </div>
            <span class="chip bg-mint/10 text-mint">
              <Check class="h-3 w-3" /> {{ data.streakDays }} 天连击
            </span>
          </header>
          <div class="mt-5">
            <WeekBars :days="data.week" />
          </div>
        </article>
      </section>

      <!-- 薄弱点 + 今日任务 -->
      <section class="grid gap-4 lg:grid-cols-[1fr_1fr]">
        <article class="card p-5">
          <header class="flex items-center justify-between">
            <h3 class="text-sm font-semibold text-ink">最该补的 5 个点</h3>
            <button
              type="button"
              class="text-[11px] text-primary transition hover:text-primary-deep"
              @click="router.push({ name: 'graph' })"
            >
              在图谱中查看 →
            </button>
          </header>
          <ul v-if="data.weakPoints.length" class="mt-4 space-y-2.5">
            <li
              v-for="point in data.weakPoints"
              :key="point.kpId"
              class="group flex items-center gap-3 rounded-2xl border border-transparent px-2 py-2 transition hover:border-surface-line hover:bg-surface-muted/60"
            >
              <div class="relative h-9 w-9 shrink-0">
                <svg viewBox="0 0 36 36" class="h-full w-full -rotate-90">
                  <circle cx="18" cy="18" r="15" fill="none" stroke="rgba(90,97,120,0.12)" stroke-width="4" />
                  <circle
                    cx="18"
                    cy="18"
                    r="15"
                    fill="none"
                    :stroke="point.mastery < 35 ? '#E5484D' : '#F5A623'"
                    stroke-width="4"
                    stroke-linecap="round"
                    :stroke-dasharray="2 * Math.PI * 15"
                    :stroke-dashoffset="2 * Math.PI * 15 * (1 - point.mastery / 100)"
                  />
                </svg>
                <span class="absolute inset-0 flex items-center justify-center text-[9px] font-semibold text-ink">
                  {{ point.mastery }}
                </span>
              </div>
              <div class="min-w-0 flex-1">
                <p class="truncate text-sm text-ink">{{ point.name }}</p>
                <p class="text-[11px] text-ink-faint">{{ point.chapter }} · 难度 {{ point.difficulty }}/5</p>
              </div>
              <button
                type="button"
                class="rounded-pill border border-surface-line px-3 py-1 text-[11px] text-ink-soft opacity-0 transition group-hover:opacity-100 hover:border-primary-soft hover:text-primary"
                @click="router.push({ name: 'plan' })"
              >
                加入路径
              </button>
            </li>
          </ul>
          <StateView
            v-else
            variant="empty"
            title="当前没有明显薄弱点"
            description="掌握度都在 50 以上，可以尝试把难度提上去，或换一门课拓展。"
          />
        </article>

        <article class="card flex flex-col p-5">
          <header class="flex items-center justify-between">
            <h3 class="text-sm font-semibold text-ink">今天先做这几件</h3>
            <span class="chip bg-primary-wash text-primary">
              <Target class="h-3 w-3" /> {{ data.todayTasks.length }} 个待办
            </span>
          </header>

          <ul v-if="data.todayTasks.length" class="mt-4 space-y-2.5">
            <li
              v-for="task in data.todayTasks"
              :key="task.id"
              class="flex items-start gap-3 rounded-2xl border border-surface-line bg-white px-3.5 py-3 transition hover:shadow-soft"
            >
              <button
                type="button"
                class="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full border border-surface-line text-transparent transition hover:border-mint hover:text-mint"
                :disabled="toggling === task.id"
                aria-label="完成任务"
                @click="toggleTask(task.id)"
              >
                <Check class="h-3 w-3" />
              </button>
              <div class="min-w-0 flex-1">
                <p class="text-sm text-ink">{{ task.title }}</p>
                <p class="mt-0.5 text-[11px] text-ink-faint">预计 {{ task.estMinutes }} 分钟</p>
              </div>
              <ArrowRight class="mt-1 h-4 w-4 shrink-0 text-ink-faint" />
            </li>
          </ul>

          <div v-else class="mt-4 flex flex-1 flex-col items-start justify-center gap-3 rounded-2xl bg-surface-muted/70 p-6">
            <p class="text-sm font-medium text-ink">
              {{ data.hasPlan ? '今天的任务都完成了' : '还没有生成学习路径' }}
            </p>
            <p class="text-xs leading-relaxed text-ink-soft">
              {{
                data.hasPlan
                  ? '可以去图谱里看看掌握度变化，或者用错题诊断补一个缺口。'
                  : '告诉知径你的目标与截止时间，AI 会把知识点排成每周可执行的任务。'
              }}
            </p>
            <button
              class="btn-ghost"
              type="button"
              @click="router.push({ name: data.hasPlan ? 'graph' : 'plan' })"
            >
              {{ data.hasPlan ? '回到知识图谱' : '生成学习路径' }}
            </button>
          </div>
        </article>
      </section>
    </template>
  </div>
</template>
