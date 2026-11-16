import { defineStore } from 'pinia'
import { ref } from 'vue'

export type ToastKind = 'success' | 'error' | 'info'

export interface ToastItem {
  id: number
  kind: ToastKind
  text: string
}

export const useToastStore = defineStore('toast', () => {
  const items = ref<ToastItem[]>([])
  let seed = 0

  function push(kind: ToastKind, text: string) {
    const id = ++seed
    items.value = [...items.value, { id, kind, text }]
    window.setTimeout(() => remove(id), 3200)
  }

  function remove(id: number) {
    items.value = items.value.filter((item) => item.id !== id)
  }

  return { items, push, remove }
})
