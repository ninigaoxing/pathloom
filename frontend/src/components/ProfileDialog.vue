<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Check, Clock, GraduationCap, Target, X } from 'lucide-vue-next'
import { useAuthStore } from '../stores/auth'
import { useCourseStore } from '../stores/course'
import { useToastStore } from '../stores/toast'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ (e: 'update:modelValue', value: boolean): void }>()

const auth = useAuthStore()
const courseStore = useCourseStore()
const toast = useToastStore()

const step = ref(0)
const saving = ref(false)
const form = ref({ nickname: '', major: '', targetCourse: '', weeklyHours: 8, preference: '图示优先' })

const steps = [
  { title: '你是谁', hint: '让路径更贴近你的专业与节奏', icon: GraduationCap },
  { title: '想拿下哪门课', hint: '选择本学期最想突破的一门', icon: Target },
  { title: '每周能投入多少', hint: '计划会按这个时长切片', icon: Clock }
]

const preferences = ['图示优先', '阅读优先', '练习优先', '视频优先']
const open = computed(() => props.modelValue)

watch(
  () => props.modelValue,
  (value) => {
    if (value) {
      step.value = 0
      courseStore.load()
      form.value = {
        nickname: auth.user?.nickname ?? '',
        major: auth.user?.major ?? '',
        targetCourse: auth.user?.targetCourse ?? '',
        weeklyHours: auth.user?.weeklyHours ?? 8,
        preference: auth.user?.preference ?? '图示优先'
      }
    }
  },
  { immediate: true }
)

function close() {
  emit('update:modelValue', false)
}

function next() {
  if (step.value < 2) {
    step.value += 1
    return
  }
  saving.value = true
  auth
    .updateProfile({ ...form.value, onboarded: true })
    .then(() => {
      toast.push('success', '学习档案已保存')
      close()
    })
    .catch((error: Error) => toast.push('error', error.message))
    .finally(() => {
      saving.value = false
    })
}

function pickCourse(name: string) {
  form.value.targetCourse = name
  const matched = courseStore.courses.find((item) => item.name === name)
  if (matched) {
    courseStore.setCurrent(matched.id)
  }
}
</script>

<template>
  <transition name="fade">
    <div v-if="open" class="fixed inset-0 z-50 flex items-center justify-center px-4">
      <div class="absolute inset-0 bg-navy/[0.45] backdrop-blur-sm" @click="close" />
      <div class="relative w-full max-w-[560px] animate-fadeUp rounded-[26px] border border-white/60 bg-white p-7 shadow-lift">
        <button
          type="button"
          class="absolute right-4 top-4 rounded-full p-1.5 text-ink-faint transition hover:bg-surface-muted hover:text-ink"
          aria-label="关闭"
          @click="close"
        >
          <X class="h-4 w-4" />
        </button>

        <p class="eyebrow">Learning Profile</p>
        <h2 class="mt-1.5 text-xl font-semibold text-ink">三步建立学习档案</h2>
        <p class="mt-1 text-xs text-ink-soft">{{ steps[step].hint }}</p>

        <div class="mt-5 flex items-center gap-2">
          <div
            v-for="(item, i) in steps"
            :key="i"
            class="flex flex-1 items-center gap-2 rounded-2xl border px-3 py-2 transition"
            :class="i === step ? 'border-primary/30 bg-primary-wash' : 'border-surface-line bg-white'"
          >
            <component
              :is="item.icon"
              class="h-4 w-4"
              :class="i <= step ? 'text-primary' : 'text-ink-faint'"
            />
            <span class="text-[11px]" :class="i === step ? 'text-primary-deep font-medium' : 'text-ink-faint'">
              {{ item.title }}
            </span>
            <Check v-if="i < step" class="ml-auto h-3.5 w-3.5 text-mint" />
          </div>
        </div>

        <div class="mt-6 min-h-[168px]">
          <div v-if="step === 0" class="space-y-4">
            <label class="block">
              <span class="mb-1.5 block text-xs font-medium text-ink-soft">昵称</span>
              <input v-model="form.nickname" class="field" type="text" placeholder="林知远" />
            </label>
            <label class="block">
              <span class="mb-1.5 block text-xs font-medium text-ink-soft">专业</span>
              <input v-model="form.major" class="field" type="text" placeholder="软件工程 / 计算机科学与技术" />
            </label>
          </div>

          <div v-else-if="step === 1" class="grid gap-2.5 sm:grid-cols-2">
            <button
              v-for="course in courseStore.courses"
              :key="course.id"
              type="button"
              class="rounded-2xl border p-3.5 text-left transition hover:-translate-y-0.5 hover:shadow-soft"
              :class="
                form.targetCourse === course.name
                  ? 'border-primary/40 bg-primary-wash'
                  : 'border-surface-line bg-white'
              "
              @click="pickCourse(course.name)"
            >
              <p class="text-sm font-medium text-ink">{{ course.name }}</p>
              <p class="mt-1 line-clamp-2 text-[11px] leading-relaxed text-ink-soft">
                {{ course.description }}
              </p>
            </button>
          </div>

          <div v-else class="space-y-5">
            <div>
              <div class="mb-2 flex items-center justify-between">
                <span class="text-xs font-medium text-ink-soft">每周可投入时长</span>
                <span class="text-sm font-semibold text-primary">{{ form.weeklyHours }} 小时</span>
              </div>
              <input
                v-model.number="form.weeklyHours"
                type="range"
                min="1"
                max="20"
                class="w-full accent-[#3A5BD9]"
              />
            </div>
            <div>
              <span class="mb-2 block text-xs font-medium text-ink-soft">学习偏好</span>
              <div class="flex flex-wrap gap-2">
                <button
                  v-for="item in preferences"
                  :key="item"
                  type="button"
                  class="rounded-pill border px-3 py-1.5 text-xs transition"
                  :class="
                    form.preference === item
                      ? 'border-primary bg-primary text-white'
                      : 'border-surface-line text-ink-soft hover:border-primary-soft'
                  "
                  @click="form.preference = item"
                >
                  {{ item }}
                </button>
              </div>
            </div>
          </div>
        </div>

        <div class="mt-6 flex items-center justify-between">
          <button v-if="step > 0" type="button" class="btn-ghost" @click="step -= 1">上一步</button>
          <span v-else class="text-[11px] text-ink-faint">档案随时可在左下角修改</span>
          <button type="button" class="btn-primary" :disabled="saving" @click="next">
            {{ step === 2 ? (saving ? '保存中…' : '保存档案') : '下一步' }}
          </button>
        </div>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
