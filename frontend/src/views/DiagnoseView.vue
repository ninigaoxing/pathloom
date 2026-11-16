<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowRight, Brain, History, Lightbulb, Loader2, Sparkles, Target } from 'lucide-vue-next'
import StateView from '../components/StateView.vue'
import { diagnoseApi } from '../api'
import { useCourseStore } from '../stores/course'
import { useToastStore } from '../stores/toast'
import type { DiagnoseResult } from '../types'

const courseStore = useCourseStore()
const toast = useToastStore()

const form = ref({ stem: '', myAnswer: '', correctAnswer: '' })
const result = ref<DiagnoseResult | null>(null)
const history = ref<DiagnoseResult[]>([])
const submitting = ref(false)
const historyLoading = ref(true)

const samples = [
  {
    stem: '0-1 背包问题中，将二维状态压缩为一维时，内层循环为什么要倒序遍历容量？',
    myAnswer: '正序更方便，结果一样。',
    correctAnswer: '倒序保证每件物品只被使用一次。'
  },
  {
    stem: 'TCP 三次握手中，第三次握手的主要作用是什么？',
    myAnswer: '确认客户端的发送能力。',
    correctAnswer: '让服务端确认客户端已收到自己的初始序号，同时避免历史连接请求造成误建。'
  }
]

function loadHistory() {
  historyLoading.value = true
  diagnoseApi
    .history(courseStore.currentId || undefined)
    .then((rows) => {
      history.value = rows
    })
    .catch((error: Error) => console.error('加载诊断历史失败', error))
    .finally(() => {
      historyLoading.value = false
    })
}

onMounted(async () => {
  await courseStore.load()
  loadHistory()
})

function submit() {
  if (!form.value.stem.trim()) {
    toast.push('error', '请先粘贴题干')
    return
  }
  submitting.value = true
  diagnoseApi
    .submit({
      courseId: courseStore.currentId,
      stem: form.value.stem.trim(),
      myAnswer: form.value.myAnswer.trim(),
      correctAnswer: form.value.correctAnswer.trim()
    })
    .then((data) => {
      result.value = data
      toast.push('success', data.usedAi ? 'AI 已完成归因' : '已用规则引擎完成归因')
      loadHistory()
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      submitting.value = false
    })
}

function useSample(index: number) {
  form.value = { ...samples[index] }
}

function openHistory(item: DiagnoseResult) {
  result.value = item
}
</script>

<template>
  <div class="grid gap-4 xl:grid-cols-[420px_1fr]">
    <section class="space-y-4">
      <article class="card p-5">
        <div class="flex items-center gap-2">
          <span class="flex h-8 w-8 items-center justify-center rounded-xl bg-rose/10 text-rose">
            <Brain class="h-4 w-4" />
          </span>
          <div>
            <h2 class="text-sm font-semibold text-ink">把错题交给知径</h2>
            <p class="text-[11px] text-ink-faint">定位知识点，还原错因，给出下一步</p>
          </div>
        </div>

        <label class="mt-5 block">
          <span class="mb-1.5 block text-xs font-medium text-ink-soft">题干</span>
          <textarea
            v-model="form.stem"
            class="field min-h-[104px] resize-none leading-relaxed"
            maxlength="1000"
            placeholder="粘贴题目原文，或用自己的话描述卡住的地方"
          />
        </label>

        <div class="mt-3 grid gap-3 sm:grid-cols-2">
          <label class="block">
            <span class="mb-1.5 block text-xs font-medium text-ink-soft">我的答案</span>
            <textarea
              v-model="form.myAnswer"
              class="field min-h-[76px] resize-none text-xs leading-relaxed"
              maxlength="500"
              placeholder="当时是怎么想的"
            />
          </label>
          <label class="block">
            <span class="mb-1.5 block text-xs font-medium text-ink-soft">正确答案</span>
            <textarea
              v-model="form.correctAnswer"
              class="field min-h-[76px] resize-none text-xs leading-relaxed"
              maxlength="500"
              placeholder="参考答案要点"
            />
          </label>
        </div>

        <div class="mt-3 flex flex-wrap gap-1.5">
          <button
            v-for="(sample, index) in samples"
            :key="index"
            type="button"
            class="rounded-pill border border-surface-line px-2.5 py-1 text-[10px] text-ink-soft transition hover:border-primary-soft hover:text-primary"
            @click="useSample(index)"
          >
            示例 {{ index + 1 }}
          </button>
          <span class="self-center text-[10px] text-ink-faint">点击填入示例题目</span>
        </div>

        <button class="btn-primary mt-5 w-full !py-3" type="button" :disabled="submitting" @click="submit">
          <Loader2 v-if="submitting" class="h-4 w-4 animate-spin" />
          <Sparkles v-else class="h-4 w-4" />
          {{ submitting ? '正在定位知识点…' : '开始诊断' }}
        </button>
      </article>

      <article class="card p-5">
        <div class="flex items-center justify-between">
          <h3 class="flex items-center gap-1.5 text-sm font-semibold text-ink">
            <History class="h-4 w-4 text-ink-faint" /> 最近诊断
          </h3>
          <span class="text-[11px] text-ink-faint">{{ history.length }} 条</span>
        </div>
        <div v-if="historyLoading" class="mt-3 space-y-2">
          <div v-for="i in 3" :key="i" class="skeleton h-12 w-full" />
        </div>
        <ul v-else-if="history.length" class="mt-3 space-y-2">
          <li v-for="item in history" :key="item.id">
            <button
              type="button"
              class="w-full rounded-2xl border border-transparent px-3 py-2.5 text-left transition hover:border-surface-line hover:bg-surface-muted/60"
              @click="openHistory(item)"
            >
              <div class="flex items-center gap-2">
                <span class="chip bg-primary-wash text-primary">{{ item.kpName || '未定位' }}</span>
                <span class="ml-auto text-[10px] text-ink-faint">{{ item.createdAt?.slice(5, 16) }}</span>
              </div>
              <p class="mt-1.5 line-clamp-1 text-xs text-ink-soft">{{ item.cause }}</p>
            </button>
          </li>
        </ul>
        <p v-else class="mt-3 rounded-2xl bg-surface-muted/60 px-3 py-4 text-center text-[11px] text-ink-faint">
          还没有诊断记录，先提交一道错题试试。
        </p>
      </article>
    </section>

    <section class="min-w-0">
      <article v-if="!result" class="card flex h-full min-h-[420px] flex-col items-center justify-center gap-4 p-8 text-center">
        <div class="flex h-14 w-14 items-center justify-center rounded-3xl bg-primary-wash text-primary">
          <Target class="h-6 w-6" />
        </div>
        <div>
          <p class="text-base font-medium text-ink">诊断结果会出现在这里</p>
          <p class="mx-auto mt-2 max-w-sm text-xs leading-relaxed text-ink-soft">
            知径会把题目归因到具体知识点，给出错因、改进建议与练习方向，
            同时更新该知识点的掌握度，让图谱立刻反映真实状态。
          </p>
        </div>
      </article>

      <article v-else class="card animate-fadeUp overflow-hidden">
        <header class="relative border-b border-surface-line/70 p-5">
          <div class="pointer-events-none absolute -right-10 -top-16 h-40 w-40 rounded-full bg-primary/10 blur-3xl" />
          <div class="relative flex flex-wrap items-start justify-between gap-3">
            <div>
              <p class="eyebrow">归因结果</p>
              <h2 class="mt-1.5 flex items-center gap-2 text-xl font-semibold text-ink">
                {{ result.kpName || '暂未定位到知识点' }}
                <span
                  class="chip"
                  :class="result.usedAi ? 'bg-primary-wash text-primary' : 'bg-mint/10 text-mint'"
                >
                  {{ result.usedAi ? 'AI 归因' : '规则归因' }}
                </span>
              </h2>
              <p v-if="result.chapter" class="mt-1 text-[11px] text-ink-faint">
                所属章节 · {{ result.chapter }}
              </p>
            </div>
            <div class="text-right">
              <p class="text-[11px] text-ink-faint">掌握度变化</p>
              <p class="mt-1 text-sm font-semibold" :class="result.delta < 0 ? 'text-rose' : 'text-mint'">
                {{ result.delta > 0 ? '+' : '' }}{{ result.delta }}
              </p>
            </div>
          </div>

          <div v-if="result.masteryBefore !== null && result.masteryBefore !== undefined" class="relative mt-4 space-y-2">
            <div class="flex items-center gap-2 text-[11px] text-ink-faint">
              <span class="w-12">诊断前</span>
              <div class="h-2 flex-1 overflow-hidden rounded-pill bg-surface-line">
                <div class="h-full rounded-pill bg-ink-faint/40" :style="{ width: `${result.masteryBefore}%` }" />
              </div>
              <span class="w-8 text-right">{{ result.masteryBefore }}</span>
            </div>
            <div class="flex items-center gap-2 text-[11px] text-ink-faint">
              <span class="w-12">诊断后</span>
              <div class="h-2 flex-1 overflow-hidden rounded-pill bg-surface-line">
                <div
                  class="h-full rounded-pill bg-gradient-to-r from-amber to-rose transition-all duration-700"
                  :style="{ width: `${result.masteryAfter}%` }"
                />
              </div>
              <span class="w-8 text-right text-ink">{{ result.masteryAfter }}</span>
            </div>
          </div>
        </header>

        <div class="grid gap-4 p-5 sm:grid-cols-3">
          <section class="rounded-2xl bg-surface-muted/70 p-4">
            <p class="flex items-center gap-1.5 text-[11px] font-medium text-rose">
              <span class="h-1.5 w-1.5 rounded-full bg-rose" /> 错因
            </p>
            <p class="mt-2 text-xs leading-relaxed text-ink-soft">{{ result.cause }}</p>
          </section>
          <section class="rounded-2xl bg-surface-muted/70 p-4">
            <p class="flex items-center gap-1.5 text-[11px] font-medium text-primary">
              <Lightbulb class="h-3 w-3" /> 建议
            </p>
            <p class="mt-2 text-xs leading-relaxed text-ink-soft">{{ result.suggestion }}</p>
          </section>
          <section class="rounded-2xl bg-surface-muted/70 p-4">
            <p class="flex items-center gap-1.5 text-[11px] font-medium text-mint">
              <ArrowRight class="h-3 w-3" /> 练习
            </p>
            <p class="mt-2 text-xs leading-relaxed text-ink-soft">{{ result.practice }}</p>
          </section>
        </div>

        <footer class="flex flex-wrap items-center justify-between gap-2 border-t border-surface-line/70 px-5 py-3 text-[11px] text-ink-faint">
          <span>这条诊断已写入错题本，并同步更新知识图谱着色</span>
          <RouterLink class="font-medium text-primary hover:text-primary-deep" :to="{ name: 'graph' }">
            去图谱查看 →
          </RouterLink>
        </footer>
      </article>
    </section>
  </div>
</template>
