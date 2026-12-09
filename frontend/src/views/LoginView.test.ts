import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'

const routerMock = vi.hoisted(() => ({ push: vi.fn() }))

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerMock.push }),
  useRoute: () => ({ query: {} })
}))

import LoginView from './LoginView.vue'
import { useAuthStore } from '../stores/auth'

describe('LoginView', () => {
  let pinia: ReturnType<typeof createPinia>

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    routerMock.push.mockReset()
    localStorage.clear()
  })

  it('空表单提交时提示填写用户名和密码', async () => {
    const wrapper = mount(LoginView, { global: { plugins: [pinia] } })

    await wrapper.get('form').trigger('submit')

    expect(wrapper.text()).toContain('请填写用户名和密码')
  })

  it('点击演示账号会以 demo/123456 登录并跳转看板', async () => {
    const auth = useAuthStore()
    const login = vi.spyOn(auth, 'login').mockResolvedValue({
      id: 1,
      username: 'demo',
      nickname: '林知远',
      weeklyHours: 6,
      preference: '图示优先',
      onboarded: true
    })

    const wrapper = mount(LoginView, { global: { plugins: [pinia] } })
    const demoButton = wrapper
      .findAll('button')
      .find((button) => button.text().includes('使用演示账号'))
    expect(demoButton).toBeTruthy()

    await demoButton!.trigger('click')
    await flushPromises()

    expect(login).toHaveBeenCalledWith('demo', '123456')
    expect(routerMock.push).toHaveBeenCalledWith('/dashboard')
  })
})
