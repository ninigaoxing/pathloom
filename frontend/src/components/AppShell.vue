<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Activity,
  ChevronLeft,
  ChevronRight,
  LayoutDashboard,
  LogOut,
  Menu,
  Palette,
  Route as RouteIcon,
  Share2,
  X
} from 'lucide-vue-next'
import { useAuthStore } from '../stores/auth'
import { useCourseStore } from '../stores/course'
import ProfileDialog from './ProfileDialog.vue'

const auth = useAuthStore()
const courseStore = useCourseStore()
const route = useRoute()
const router = useRouter()

const collapsed = ref(false)
const mobileOpen = ref(false)
const profileOpen = ref(false)

const navItems = [
  { name: 'dashboard', label: '学习看板', icon: LayoutDashboard, hint: '总览' },
  { name: 'graph', label: '知识图谱', icon: Share2, hint: '看清结构' },
  { name: 'plan', label: '学习路径', icon: RouteIcon, hint: 'AI 规划' },
  { name: 'diagnose', label: '错题诊断', icon: Activity, hint: '归因' },
  { name: 'design', label: '设计规范', icon: Palette, hint: '规范' }
]

const title = computed(() => (route.meta.title as string) ?? '学习看板')
const kicker = computed(() => (route.meta.kicker as string) ?? 'Overview')

onMounted(() => {
  auth.fetchMe().then((profile) => {
    if (profile && !profile.onboarded) {
      profileOpen.value = true
    }
  })
  courseStore.load()
})

function go(name: string) {
  mobileOpen.value = false
  router.push({ name })
}

function onCourseChange(event: Event) {
  const value = Number((event.target as HTMLSelectElement).value)
  courseStore.setCurrent(value)
}

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="min-h-screen">
    <!-- 桌面侧边栏 -->
    <aside
      class="fixed left-0 top-0 z-40 hidden h-screen flex-col border-r border-white/60 bg-white/70 backdrop-blur-xl transition-[width] duration-300 lg:flex"
      :class="collapsed ? 'w-[84px]' : 'w-[248px]'"
    >
      <div class="flex items-center gap-3 px-5 py-6">
        <div
          class="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-primary to-primary-deep text-white shadow-lift"
        >
          <span class="text-sm font-semibold">径</span>
        </div>
        <div v-if="!collapsed" class="leading-tight">
          <p class="text-sm font-semibold tracking-wide text-ink">知径 Pathloom</p>
          <p class="text-[11px] text-ink-faint">会什么 · 缺什么 · 下一步</p>
        </div>
      </div>

      <nav class="mt-2 flex-1 space-y-1.5 px-3" aria-label="主导航">
        <button
          v-for="item in navItems"
          :key="item.name"
          type="button"
          class="group relative flex w-full items-center gap-3 rounded-2xl px-3 py-2.5 text-sm transition-all duration-200"
          :class="
            route.name === item.name
              ? 'bg-primary-wash text-primary-deep font-medium'
              : 'text-ink-soft hover:bg-surface-muted hover:text-ink'
          "
          @click="go(item.name)"
        >
          <span
            v-if="route.name === item.name"
            class="absolute left-0 top-1/2 h-5 w-1 -translate-y-1/2 rounded-r-full bg-primary"
          />
          <component :is="item.icon" class="h-[18px] w-[18px] shrink-0" />
          <span v-if="!collapsed" class="truncate">{{ item.label }}</span>
          <span
            v-if="!collapsed && route.name === item.name"
            class="ml-auto text-[10px] text-primary/60"
            >{{ item.hint }}</span
          >
        </button>
      </nav>

      <div class="border-t border-surface-line/70 p-3">
        <button
          type="button"
          class="flex w-full items-center gap-3 rounded-2xl px-3 py-2 text-left transition hover:bg-surface-muted"
          @click="profileOpen = true"
        >
          <div
            class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-primary-soft to-primary text-xs font-semibold text-white"
          >
            {{ auth.displayName.slice(0, 1) }}
          </div>
          <div v-if="!collapsed" class="min-w-0">
            <p class="truncate text-sm font-medium text-ink">{{ auth.displayName }}</p>
            <p class="truncate text-[11px] text-ink-faint">
              {{ auth.user?.major || '完善学习档案' }}
            </p>
          </div>
        </button>
        <div class="mt-1 flex items-center gap-1">
          <button
            type="button"
            class="flex flex-1 items-center justify-center gap-1.5 rounded-xl px-2 py-2 text-xs text-ink-faint transition hover:bg-surface-muted hover:text-ink"
            @click="collapsed = !collapsed"
          >
            <component :is="collapsed ? ChevronRight : ChevronLeft" class="h-4 w-4" />
            <span v-if="!collapsed">收起</span>
          </button>
          <button
            type="button"
            class="flex items-center justify-center gap-1.5 rounded-xl px-2 py-2 text-xs text-ink-faint transition hover:bg-rose/10 hover:text-rose"
            :class="collapsed ? 'w-full' : ''"
            title="退出登录"
            @click="logout"
          >
            <LogOut class="h-4 w-4" />
            <span v-if="!collapsed">退出</span>
          </button>
        </div>
      </div>
    </aside>

    <!-- 移动端抽屉 -->
    <div v-if="mobileOpen" class="fixed inset-0 z-40 lg:hidden">
      <div class="absolute inset-0 bg-navy/40 backdrop-blur-sm" @click="mobileOpen = false" />
      <div class="absolute left-0 top-0 h-full w-[260px] bg-white p-4 shadow-lift">
        <div class="mb-4 flex items-center justify-between">
          <p class="text-sm font-semibold">知径 Pathloom</p>
          <button type="button" class="rounded-lg p-1.5 hover:bg-surface-muted" @click="mobileOpen = false">
            <X class="h-4 w-4" />
          </button>
        </div>
        <button
          v-for="item in navItems"
          :key="item.name"
          type="button"
          class="mb-1 flex w-full items-center gap-3 rounded-2xl px-3 py-2.5 text-sm"
          :class="route.name === item.name ? 'bg-primary-wash text-primary-deep' : 'text-ink-soft'"
          @click="go(item.name)"
        >
          <component :is="item.icon" class="h-[18px] w-[18px]" />
          {{ item.label }}
        </button>
      </div>
    </div>

    <div class="transition-[padding] duration-300" :class="collapsed ? 'lg:pl-[84px]' : 'lg:pl-[248px]'">
      <header class="sticky top-0 z-30 border-b border-white/60 bg-white/70 backdrop-blur-xl">
        <div class="mx-auto flex h-16 max-w-[1280px] items-center gap-4 px-4 sm:px-6 lg:px-8">
          <button
            type="button"
            class="rounded-xl p-2 text-ink-soft hover:bg-surface-muted lg:hidden"
            aria-label="打开导航"
            @click="mobileOpen = true"
          >
            <Menu class="h-5 w-5" />
          </button>
          <div class="min-w-0">
            <p class="eyebrow">{{ kicker }}</p>
            <h1 class="truncate text-lg font-semibold leading-tight text-ink">{{ title }}</h1>
          </div>
          <div class="ml-auto flex items-center gap-2">
            <label class="hidden items-center gap-2 rounded-pill border border-surface-line bg-white px-3 py-1.5 text-xs text-ink-soft sm:flex">
              <span class="text-ink-faint">当前课程</span>
              <select
                class="cursor-pointer bg-transparent text-xs font-medium text-ink focus:outline-none"
                :value="courseStore.currentId"
                @change="onCourseChange"
              >
                <option v-for="course in courseStore.courses" :key="course.id" :value="course.id">
                  {{ course.name }}
                </option>
              </select>
            </label>
            <button
              type="button"
              class="flex h-9 w-9 items-center justify-center rounded-full bg-gradient-to-br from-primary-soft to-primary text-xs font-semibold text-white shadow-soft"
              @click="profileOpen = true"
            >
              {{ auth.displayName.slice(0, 1) }}
            </button>
          </div>
        </div>
      </header>

      <main class="mx-auto max-w-[1280px] px-4 pb-16 pt-6 sm:px-6 lg:px-8">
        <RouterView v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </RouterView>
      </main>
    </div>

    <ProfileDialog v-model="profileOpen" />
  </div>
</template>
