<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Gauge, Layers, MousePointerClick, Sparkles } from 'lucide-vue-next'
import GraphCanvas from '../components/GraphCanvas.vue'
import StateView from '../components/StateView.vue'
import { graphApi, planApi } from '../api'
import { useCourseStore } from '../stores/course'
import { useToastStore } from '../stores/toast'
import type { GraphData, GraphNode } from '../types'

const courseStore = useCourseStore()
const toast = useToastStore()
const router = useRouter()

const data = ref<GraphData | null>(null)
const status = ref<'loading' | 'ready' | 'error'>('loading')
const selected = ref<GraphNode | null>(null)
const generating = ref(false)

const prerequisites = computed(() => {
  if (!data.value || !selected.value) return []
  const ids = data.value.edges
    .filter((edge) => edge.target === selected.value!.id && edge.type === 'prerequisite')
    .map((edge) => edge.source)
  return data.value.nodes.filter((node) => ids.includes(node.id))
})

const nextPoints = computed(() => {
  if (!data.value || !selected.value) return []
  const ids = data.value.edges
    .filter((edge) => edge.source === selected.value!.id && edge.type === 'prerequisite')
    .map((edge) => edge.target)
  return data.value.nodes.filter((node) => ids.includes(node.id))
})

const legend = [
  { label: '薄弱 <40', color: 'bg-[#E5484D]' },
  { label: '待补 40-54', color: 'bg-[#F5A623]' },
  { label: '稳固 55-74', color: 'bg-[#6C8CFF]' },
  { label: '掌握 ≥75', color: 'bg-[#16A97A]' }
]

function load() {
  if (!courseStore.currentId) return
  status.value = 'loading'
  selected.value = null
  graphApi
    .load(courseStore.currentId)
    .then((result) => {
      data.value = result
      status.value = 'ready'
      if (result.nodes.length) selected.value = result.nodes[0]
    })
    .catch((error: Error) => {
      console.error('图谱加载失败', error)
      status.value = 'error'
    })
}

onMounted(async () => {
  await courseStore.load()
  load()
})

watch(() => courseStore.currentId, load)

function generateForPoint() {
  if (!selected.value || !data.value) return
  generating.value = true
  const goal = `系统攻克「${data.value.course.name}」，重点补强 ${selected.value.name} 及其前置知识`
  planApi
    .generate({
      courseId: data.value.course.id,
      goal,
      weeklyHours: courseStore.currentCourse() ? 6 : 6,
      deadline: null
    })
    .then((plan) => {
      toast.push('success', plan.usedAi ? 'AI 已生成新的学习路径' : '已按掌握度生成学习路径')
      router.push({ name: 'plan' })
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      generating.value = false
    })
}
</script>

<template>
  <div class="space-y-4">
    <section class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div class="flex flex-wrap items-center gap-2">
        <span
          v-for="item in legend"
          :key="item.label"
          class="flex items-center gap-1.5 rounded-pill border border-surface-line bg-white px-2.5 py-1 text-[11px] text-ink-soft"
        >
          <span class="h-2 w-2 rounded-full" :class="item.color" />
          {{ item.label }}
        </span>
      </div>
      <p class="flex items-center gap-1.5 text-[11px] text-ink-faint">
        <MousePointerClick class="h-3.5 w-3.5" />
        拖拽节点探索结构，点击查看知识点详情
      </p>
    </section>

    <StateView v-if="status === 'loading'" variant="loading" :rows="3" />
    <StateView
      v-else-if="status === 'error'"
      variant="error"
      title="图谱没能加载"
      description="请确认后端与数据库已启动，再重新载入这张知识网络。"
      action-text="重新加载"
      @action="load"
    />

    <section v-else-if="data" class="grid gap-4 xl:grid-cols-[1fr_336px]">
      <article class="card relative overflow-hidden">
        <div class="flex flex-wrap items-center justify-between gap-2 border-b border-surface-line/70 px-5 py-3.5">
          <div>
            <h2 class="text-sm font-semibold text-ink">{{ data.course.name }}</h2>
            <p class="mt-0.5 text-[11px] text-ink-faint">
              {{ data.stats.total }} 个知识点 · 平均掌握度 {{ data.stats.avgMastery }}%
            </p>
          </div>
          <div class="flex items-center gap-2 text-[11px]">
            <span class="chip bg-mint/10 text-mint">稳固 {{ data.stats.strongCount }}</span>
            <span class="chip bg-rose/10 text-rose">薄弱 {{ data.stats.weakCount }}</span>
          </div>
        </div>
        <div class="h-[520px] w-full bg-[radial-gradient(circle_at_28%_18%,rgba(58,91,217,0.08),transparent_55%)]">
          <GraphCanvas :graph="data" :selected-id="selected?.id" @select="selected = $event" />
        </div>
      </article>

      <aside class="space-y-4">
        <article v-if="selected" class="card animate-fadeUp p-5">
          <div class="flex items-start justify-between gap-3">
            <div>
              <p class="eyebrow">{{ selected.code }}</p>
              <h3 class="mt-1 text-lg font-semibold leading-snug text-ink">{{ selected.name }}</h3>
              <p class="mt-1 text-[11px] text-ink-faint">
                {{ selected.chapter }} · 难度 {{ selected.difficulty }}/5 · 约 {{ selected.estMinutes }} 分钟
              </p>
            </div>
            <div class="flex h-14 w-14 shrink-0 flex-col items-center justify-center rounded-2xl bg-primary-wash">
              <span class="text-base font-semibold text-primary">{{ selected.mastery }}</span>
              <span class="text-[9px] text-primary/70">掌握度</span>
            </div>
          </div>

          <p class="mt-3 text-xs leading-relaxed text-ink-soft">{{ selected.summary }}</p>

          <div class="mt-4 space-y-3">
            <div>
              <p class="flex items-center gap-1.5 text-[11px] font-medium text-ink-soft">
                <Layers class="h-3.5 w-3.5" /> 前置知识
              </p>
              <div v-if="prerequisites.length" class="mt-1.5 flex flex-wrap gap-1.5">
                <button
                  v-for="node in prerequisites"
                  :key="node.id"
                  type="button"
                  class="rounded-pill bg-surface-muted px-2.5 py-1 text-[11px] text-ink-soft transition hover:bg-primary-wash hover:text-primary"
                  @click="selected = node"
                >
                  {{ node.name }}
                </button>
              </div>
              <p v-else class="mt-1.5 text-[11px] text-ink-faint">这是入门知识点，没有前置依赖。</p>
            </div>

            <div>
              <p class="flex items-center gap-1.5 text-[11px] font-medium text-ink-soft">
                <ArrowRight class="h-3.5 w-3.5" /> 学完可以进入
              </p>
              <div v-if="nextPoints.length" class="mt-1.5 flex flex-wrap gap-1.5">
                <button
                  v-for="node in nextPoints"
                  :key="node.id"
                  type="button"
                  class="rounded-pill bg-surface-muted px-2.5 py-1 text-[11px] text-ink-soft transition hover:bg-primary-wash hover:text-primary"
                  @click="selected = node"
                >
                  {{ node.name }}
                </button>
              </div>
              <p v-else class="mt-1.5 text-[11px] text-ink-faint">这是本课程的末端知识点。</p>
            </div>
          </div>

          <div class="mt-5 flex gap-2">
            <button class="btn-primary flex-1 !px-3" type="button" :disabled="generating" @click="generateForPoint">
              <Sparkles class="h-4 w-4" />
              {{ generating ? '生成中…' : '围绕它生成路径' }}
            </button>
            <button class="btn-ghost" type="button" @click="router.push({ name: 'diagnose' })">
              <Gauge class="h-4 w-4" />
              诊断
            </button>
          </div>
        </article>

        <article class="card p-5">
          <h3 class="text-sm font-semibold text-ink">怎么读这张图</h3>
          <ul class="mt-3 space-y-2.5 text-[11px] leading-relaxed text-ink-soft">
            <li class="flex gap-2">
              <span class="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-primary" />
              实线箭头表示前置关系，先学箭头起点，再学终点。
            </li>
            <li class="flex gap-2">
              <span class="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-primary-soft" />
              虚线表示知识关联，可以交叉复习，不强制先后。
            </li>
            <li class="flex gap-2">
              <span class="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-amber" />
              节点越大代表难度越高，颜色越暖代表掌握度越低。
            </li>
            <li class="flex gap-2">
              <span class="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-mint" />
              完成任务与错题诊断都会实时改变这里的颜色。
            </li>
          </ul>
        </article>
      </aside>
    </section>
  </div>
</template>
