<script setup lang="ts">
import { Check, Eye, Info, Keyboard, Layers, MousePointerClick, Sparkles } from 'lucide-vue-next'

const palette = [
  { name: '主色 Indigo', value: '#3A5BD9', text: '#FFFFFF', usage: '主按钮 / 关键链接 / 主数据' },
  { name: '主色深', value: '#233C9E', text: '#FFFFFF', usage: '按压态 / 渐变收尾' },
  { name: '主色浅', value: '#6C8CFF', text: '#FFFFFF', usage: '图表 / 次级强调 / 聚焦光晕' },
  { name: '纸面灰蓝', value: '#F6F7FB', text: '#12172B', usage: '页面底色 / 卡片外留白' },
  { name: '墨色', value: '#12172B', text: '#FFFFFF', usage: '标题 / 主要正文' },
  { name: '次要文字', value: '#5A6178', text: '#FFFFFF', usage: '说明文案 / 辅助信息' },
  { name: '掌握绿', value: '#16A97A', text: '#FFFFFF', usage: '完成 / 掌握达标反馈' },
  { name: '提示橙', value: '#F5A623', text: '#12172B', usage: '待补知识点 / 风险提醒' },
  { name: '警示红', value: '#E5484D', text: '#FFFFFF', usage: '薄弱环节 / 错误状态' }
]

const typeScale = [
  { name: 'Page Title', size: '28 / 600', sample: '看清你会什么', cls: 'text-[28px] font-semibold' },
  { name: 'Section', size: '18 / 500', sample: '章节掌握度分布', cls: 'text-[18px] font-medium' },
  { name: 'Body', size: '14 / 400', sample: '把一门课拆成一张可探索的知识网络', cls: 'text-sm' },
  { name: 'Caption', size: '12 / 400', sample: '近 7 天累计 180 分钟', cls: 'text-xs text-ink-soft' }
]

const spacing = [4, 8, 12, 16, 24, 32, 48]

const principles = [
  {
    title: '一条数据主线',
    desc: '掌握度是唯一事实来源。图谱着色、雷达图、薄弱点、打卡回写都指向同一份数据，用户不会看到互相打架的结论。',
    icon: Layers
  },
  {
    title: '克制的强调',
    desc: '90% 的界面保持低饱和，只在「下一步该做什么」的位置使用主色与动效，让注意力有明确落点。',
    icon: Eye
  },
  {
    title: 'AI 可解释',
    desc: 'AI 生成的结果一定带来源标识与降级路径，失败时说明原因并给出重试，而不是安静地转圈。',
    icon: Sparkles
  }
]

const interactions = [
  '卡片 hover 上浮 2px 并加深阴影，按压时缩放 0.98，给出即时的物理反馈。',
  '页面切换 220ms 淡入上移；图谱节点聚焦时呈现呼吸光晕，提示当前焦点。',
  '所有异步区域具备加载骨架、空状态引导、错误原因与重试入口，禁止静默失败。',
  'AI 长任务展示阶段文案（解析目标 → 匹配知识点 → 排布周次），而不是无意义的转圈。',
  'Tab 顺序与视觉顺序一致，焦点环使用 2px 主色描边，图表提供文字化摘要。',
  '文字对比度均不低于 4.5:1，正文不使用纯灰，避免长时间阅读疲劳。'
]
</script>

<template>
  <div class="space-y-4">
    <section class="card relative overflow-hidden p-6">
      <div class="pointer-events-none absolute -right-20 -top-24 h-60 w-60 rounded-full bg-primary/10 blur-3xl" />
      <p class="eyebrow">Design System v1.0</p>
      <h2 class="mt-2 text-2xl font-semibold tracking-tight text-ink">轻盈学术感 · 数据叙事</h2>
      <p class="mt-2 max-w-2xl text-sm leading-relaxed text-ink-soft">
        以浅灰蓝纸面为底，靛蓝承载行动，薄荷绿回应进展，暖橙只用于提醒。
        卡片使用低饱和描边与柔和大圆角，数据区用细网格与渐变面积强化层次，
        整体克制干净、有书卷感，动效只服务于「现在该做什么」。
      </p>
    </section>

    <section class="grid gap-3 md:grid-cols-3">
      <article v-for="item in principles" :key="item.title" class="card card-hover p-5">
        <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-primary-wash text-primary">
          <component :is="item.icon" class="h-4 w-4" />
        </span>
        <h3 class="mt-3 text-sm font-semibold text-ink">{{ item.title }}</h3>
        <p class="mt-1.5 text-xs leading-relaxed text-ink-soft">{{ item.desc }}</p>
      </article>
    </section>

    <section class="card p-5">
      <h3 class="text-sm font-semibold text-ink">色彩系统</h3>
      <p class="mt-1 text-[11px] text-ink-faint">主色承担行动，功能色只表达状态，不参与装饰</p>
      <div class="mt-4 grid gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
        <div
          v-for="color in palette"
          :key="color.value"
          class="overflow-hidden rounded-2xl border border-surface-line"
        >
          <div
            class="flex h-16 items-end justify-between px-3 pb-2 text-[10px] font-medium"
            :style="{ backgroundColor: color.value, color: color.text }"
          >
            <span>{{ color.value }}</span>
            <span class="opacity-80">{{ color.name }}</span>
          </div>
          <p class="px-3 py-2 text-[11px] leading-relaxed text-ink-soft">{{ color.usage }}</p>
        </div>
      </div>
    </section>

    <section class="grid gap-4 lg:grid-cols-[1.1fr_1fr]">
      <article class="card p-5">
        <h3 class="text-sm font-semibold text-ink">字阶与排版</h3>
        <p class="mt-1 text-[11px] text-ink-faint">思源黑体 / Noto Sans SC，行高 1.6 起</p>
        <ul class="mt-4 space-y-3">
          <li v-for="type in typeScale" :key="type.name" class="flex items-baseline justify-between gap-4 border-b border-dashed border-surface-line pb-2 last:border-0">
            <span :class="type.cls" class="truncate text-ink">{{ type.sample }}</span>
            <span class="shrink-0 text-[10px] text-ink-faint">{{ type.name }} · {{ type.size }}</span>
          </li>
        </ul>
      </article>

      <article class="card p-5">
        <h3 class="text-sm font-semibold text-ink">间距 / 圆角 / 阴影</h3>
        <div class="mt-4 space-y-4">
          <div>
            <p class="text-[11px] font-medium text-ink-soft">间距 4 的倍数</p>
            <div class="mt-2 flex items-end gap-1.5">
              <div
                v-for="space in spacing"
                :key="space"
                class="rounded-md bg-primary/25"
                :style="{ width: `${space}px`, height: `${space}px` }"
                :title="`${space}px`"
              />
            </div>
          </div>
          <div class="grid grid-cols-3 gap-2">
            <div class="rounded-xl border border-surface-line p-3 text-[10px] text-ink-faint">
              <div class="mb-2 h-8 rounded-lg bg-surface-muted" />radius 12
            </div>
            <div class="rounded-2xl border border-surface-line p-3 text-[10px] text-ink-faint">
              <div class="mb-2 h-8 rounded-xl bg-surface-muted" />radius 16
            </div>
            <div class="rounded-card border border-surface-line p-3 text-[10px] text-ink-faint">
              <div class="mb-2 h-8 rounded-lg bg-surface-muted" />radius 20
            </div>
          </div>
          <div class="grid grid-cols-2 gap-2 text-[10px] text-ink-faint">
            <div class="rounded-xl bg-white p-3 shadow-soft">shadow-soft</div>
            <div class="rounded-xl bg-white p-3 shadow-lift">shadow-lift</div>
          </div>
        </div>
      </article>
    </section>

    <section class="grid gap-4 lg:grid-cols-[1fr_1fr]">
      <article class="card p-5">
        <h3 class="text-sm font-semibold text-ink">组件与状态</h3>
        <div class="mt-4 space-y-4">
          <div class="flex flex-wrap items-center gap-2">
            <button type="button" class="btn-primary">主操作</button>
            <button type="button" class="btn-primary" disabled>不可用</button>
            <button type="button" class="btn-ghost">次要操作</button>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <span class="chip bg-primary-wash text-primary">待学习</span>
            <span class="chip bg-mint/10 text-mint">
              <Check class="h-3 w-3" /> 已掌握
            </span>
            <span class="chip bg-amber/[0.12] text-amber">待补</span>
            <span class="chip bg-rose/10 text-rose">薄弱</span>
          </div>
          <label class="block">
            <span class="mb-1.5 block text-[11px] text-ink-soft">输入框 / 焦点态</span>
            <input class="field" placeholder="把目标写具体一点，例如：三周拿下图算法" />
          </label>
          <div class="rounded-2xl border border-dashed border-surface-line p-4">
            <p class="text-sm font-medium text-ink">空状态示例</p>
            <p class="mt-1 text-[11px] text-ink-soft">配合引导动作出现，而不是只留一片空白。</p>
            <button type="button" class="btn-ghost mt-2">去看看 →</button>
          </div>
        </div>
      </article>

      <article class="card p-5">
        <h3 class="flex items-center gap-1.5 text-sm font-semibold text-ink">
          <MousePointerClick class="h-4 w-4 text-ink-faint" /> 交互与无障碍约定
        </h3>
        <ul class="mt-3 space-y-2.5">
          <li v-for="item in interactions" :key="item" class="flex gap-2 text-[11px] leading-relaxed text-ink-soft">
            <span class="mt-1.5 h-1 w-1 shrink-0 rounded-full bg-primary" />
            {{ item }}
          </li>
        </ul>
        <div class="mt-4 flex items-start gap-2 rounded-2xl bg-primary-wash/70 px-3 py-2.5">
          <Keyboard class="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" />
          <p class="text-[11px] leading-relaxed text-primary-deep">
            键盘可达是硬性要求：Tab 顺序遵循视觉流，图表旁提供文字化摘要，色觉障碍用户仍能通过数值与形状读取状态。
          </p>
        </div>
        <div class="mt-3 flex items-start gap-2 rounded-2xl bg-surface-muted px-3 py-2.5">
          <Info class="mt-0.5 h-3.5 w-3.5 shrink-0 text-ink-faint" />
          <p class="text-[11px] leading-relaxed text-ink-soft">
            色彩语义固定：绿=进展、橙=待补、红=薄弱，同一含义在全文不换色，保证跨页面的记忆一致性。
          </p>
        </div>
      </article>
    </section>
  </div>
</template>
