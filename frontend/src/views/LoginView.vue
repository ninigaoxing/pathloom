<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowRight, BookOpen, Compass, Sparkles, TrendingUp } from 'lucide-vue-next'
import { useAuthStore } from '../stores/auth'
import { useToastStore } from '../stores/toast'

const auth = useAuthStore()
const toast = useToastStore()
const router = useRouter()
const route = useRoute()

const mode = ref<'login' | 'register'>('login')
const errorText = ref('')
const form = reactive({ username: '', password: '', nickname: '' })

const nodes = [
  { x: 16, y: 24, r: 5, label: '线性表' },
  { x: 38, y: 14, r: 4, label: '树' },
  { x: 62, y: 22, r: 6, label: '图' },
  { x: 82, y: 36, r: 4, label: 'DP' },
  { x: 30, y: 46, r: 5, label: '栈' },
  { x: 52, y: 42, r: 4, label: '' },
  { x: 72, y: 58, r: 5, label: '排序' },
  { x: 20, y: 68, r: 4, label: '' },
  { x: 44, y: 74, r: 5, label: '查找' },
  { x: 66, y: 84, r: 4, label: '' },
  { x: 86, y: 72, r: 4, label: '' }
]

const edges: Array<[number, number]> = [
  [0, 1], [1, 2], [2, 3], [0, 4], [4, 5], [5, 6], [5, 2],
  [4, 7], [7, 8], [8, 6], [6, 10], [8, 9], [9, 10], [0, 5]
]

const title = computed(() => (mode.value === 'login' ? '回到你的学习路径' : '建立你的学习档案'))
const submitText = computed(() => (mode.value === 'login' ? '进入知径' : '注册并开始'))

function submit() {
  errorText.value = ''
  if (!form.username || !form.password) {
    errorText.value = '请填写用户名和密码'
    return
  }
  if (mode.value === 'register' && form.password.length < 6) {
    errorText.value = '密码至少 6 位'
    return
  }
  const action =
    mode.value === 'login'
      ? auth.login(form.username.trim(), form.password)
      : auth.register(form.username.trim(), form.password, form.nickname.trim() || form.username.trim())
  action
    .then(() => {
      toast.push('success', mode.value === 'login' ? '欢迎回来' : '账号创建成功')
      const redirect = (route.query.redirect as string) || '/dashboard'
      router.push(redirect)
    })
    .catch((error: Error) => {
      errorText.value = error.message
    })
}

function useDemo() {
  mode.value = 'login'
  form.username = 'demo'
  form.password = '123456'
  submit()
}
</script>

<template>
  <div class="grid min-h-screen lg:grid-cols-[1.15fr_1fr]">
    <!-- 左侧：产品主张 + 知识网络 -->
    <section class="relative hidden overflow-hidden bg-navy px-12 py-14 text-white lg:flex lg:flex-col">
      <div class="pointer-events-none absolute inset-0 opacity-90">
        <div class="absolute -left-24 top-10 h-72 w-72 rounded-full bg-primary/40 blur-[110px]" />
        <div class="absolute bottom-0 right-0 h-80 w-80 rounded-full bg-mint/20 blur-[120px]" />
      </div>

      <svg class="absolute inset-0 h-full w-full" viewBox="0 0 100 100" preserveAspectRatio="none" aria-hidden="true">
        <line
          v-for="(edge, i) in edges"
          :key="i"
          :x1="nodes[edge[0]].x"
          :y1="nodes[edge[0]].y"
          :x2="nodes[edge[1]].x"
          :y2="nodes[edge[1]].y"
          stroke="rgba(148,170,255,0.28)"
          stroke-width="0.22"
        />
        <circle
          v-for="(node, i) in nodes"
          :key="'n' + i"
          :cx="node.x"
          :cy="node.y"
          :r="node.r * 0.22"
          fill="rgba(160,190,255,0.85)"
          class="animate-breathe"
          :style="{ animationDelay: `${i * 0.28}s` }"
        />
      </svg>

      <div class="relative z-10 flex items-center gap-3">
        <div class="flex h-11 w-11 items-center justify-center rounded-2xl bg-white/[0.12] text-lg font-semibold ring-1 ring-white/25">
          径
        </div>
        <div>
          <p class="text-sm font-semibold tracking-[0.2em]">PATHLOOM</p>
          <p class="text-xs text-white/60">知径 · 学习路径与知识图谱</p>
        </div>
      </div>

      <div class="relative z-10 mt-auto max-w-lg">
        <p class="eyebrow !text-primary-soft">AI Learning Companion</p>
        <h1 class="mt-4 text-[42px] font-semibold leading-[1.15] tracking-tight">
          看清你会什么，<br />
          再决定下一步学什么。
        </h1>
        <p class="mt-5 text-sm leading-relaxed text-white/70">
          把一门课拆成一张可探索的知识网络，用掌握度标记真实位置，
          再让 AI 把目标铺成一周一周能执行的路径。
        </p>

        <div class="mt-9 grid grid-cols-3 gap-3">
          <div class="rounded-2xl bg-white/[0.08] p-3.5 ring-1 ring-white/10">
            <Compass class="h-4 w-4 text-primary-soft" />
            <p class="mt-2 text-lg font-semibold">66</p>
            <p class="text-[11px] text-white/60">预置知识点</p>
          </div>
          <div class="rounded-2xl bg-white/[0.08] p-3.5 ring-1 ring-white/10">
            <TrendingUp class="h-4 w-4 text-mint" />
            <p class="mt-2 text-lg font-semibold">5 维</p>
            <p class="text-[11px] text-white/60">掌握度雷达</p>
          </div>
          <div class="rounded-2xl bg-white/[0.08] p-3.5 ring-1 ring-white/10">
            <Sparkles class="h-4 w-4 text-amber" />
            <p class="mt-2 text-lg font-semibold">AI</p>
            <p class="text-[11px] text-white/60">路径与归因</p>
          </div>
        </div>
      </div>
    </section>

    <!-- 右侧：表单 -->
    <section class="flex items-center justify-center px-5 py-10 sm:px-10">
      <div class="w-full max-w-[420px] animate-fadeUp">
        <div class="mb-8 flex items-center gap-3 lg:hidden">
          <div class="flex h-10 w-10 items-center justify-center rounded-2xl bg-primary text-white">径</div>
          <div>
            <p class="text-sm font-semibold">知径 Pathloom</p>
            <p class="text-[11px] text-ink-faint">会什么 · 缺什么 · 下一步</p>
          </div>
        </div>

        <div class="mb-6 flex items-center gap-1 rounded-pill bg-white p-1 shadow-soft ring-1 ring-surface-line">
          <button
            v-for="item in [{ key: 'login', label: '登录' }, { key: 'register', label: '注册' }]"
            :key="item.key"
            type="button"
            class="flex-1 rounded-pill px-4 py-2 text-sm transition-all duration-200"
            :class="mode === item.key ? 'bg-primary text-white shadow-soft' : 'text-ink-soft hover:text-ink'"
            @click="mode = item.key as 'login' | 'register'; errorText = ''"
          >
            {{ item.label }}
          </button>
        </div>

        <h2 class="text-2xl font-semibold tracking-tight text-ink">{{ title }}</h2>
        <p class="mt-2 text-sm text-ink-soft">用一张图谱承载一学期的进度，随时知道该往哪走。</p>

        <form class="mt-7 space-y-4" @submit.prevent="submit">
          <label class="block">
            <span class="mb-1.5 block text-xs font-medium text-ink-soft">用户名</span>
            <input
              v-model="form.username"
              class="field"
              type="text"
              autocomplete="username"
              placeholder="例如 demo 或你的学号"
            />
          </label>

          <label v-if="mode === 'register'" class="block">
            <span class="mb-1.5 block text-xs font-medium text-ink-soft">昵称</span>
            <input v-model="form.nickname" class="field" type="text" placeholder="想被怎么称呼" />
          </label>

          <label class="block">
            <span class="mb-1.5 block text-xs font-medium text-ink-soft">密码</span>
            <input
              v-model="form.password"
              class="field"
              type="password"
              :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
              placeholder="至少 6 位"
            />
          </label>

          <p v-if="errorText" class="flex items-start gap-2 rounded-2xl bg-rose/[0.08] px-3 py-2 text-xs text-rose">
            {{ errorText }}
          </p>

          <button class="btn-primary w-full !py-3" type="submit" :disabled="auth.loading">
            {{ auth.loading ? '正在验证…' : submitText }}
            <ArrowRight class="h-4 w-4" />
          </button>
        </form>

        <button
          type="button"
          class="mt-3 flex w-full items-center justify-center gap-2 rounded-pill border border-dashed border-surface-line px-4 py-2.5 text-xs text-ink-soft transition hover:border-primary-soft hover:text-primary"
          @click="useDemo"
        >
          <BookOpen class="h-3.5 w-3.5" />
          使用演示账号 demo / 123456 直接体验
        </button>

        <p class="mt-8 text-center text-[11px] text-ink-faint">
          课程大作业作品 · 对标蓝桥杯视觉艺术设计赛 交互设计（UI）非命题
        </p>
      </div>
    </section>
  </div>
</template>
