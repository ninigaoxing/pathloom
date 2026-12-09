import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useToastStore } from './toast'

describe('toast store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('push 追加消息并在 3.2 秒后自动移除', () => {
    const store = useToastStore()
    store.push('success', '欢迎回来')

    expect(store.items).toHaveLength(1)
    expect(store.items[0]).toMatchObject({ kind: 'success', text: '欢迎回来' })

    vi.advanceTimersByTime(3199)
    expect(store.items).toHaveLength(1)
    vi.advanceTimersByTime(1)
    expect(store.items).toHaveLength(0)
  })

  it('remove 只移除指定 id，不影响其它消息', () => {
    const store = useToastStore()
    store.push('info', 'A')
    store.push('error', 'B')

    store.remove(store.items[0].id)

    expect(store.items).toHaveLength(1)
    expect(store.items[0].text).toBe('B')
  })
})
