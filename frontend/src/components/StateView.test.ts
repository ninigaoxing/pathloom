import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StateView from './StateView.vue'

describe('StateView', () => {
  it('loading 态渲染骨架屏与提示', () => {
    const wrapper = mount(StateView, { props: { variant: 'loading', rows: 2 } })

    expect(wrapper.findAll('.skeleton')).toHaveLength(2)
    expect(wrapper.text()).toContain('正在整理你的学习数据')
  })

  it('error 态展示标题、描述并触发 action 事件', async () => {
    const wrapper = mount(StateView, {
      props: {
        variant: 'error',
        title: '加载失败',
        description: '请检查网络后重试',
        actionText: '重新加载'
      }
    })

    expect(wrapper.text()).toContain('加载失败')
    expect(wrapper.text()).toContain('请检查网络后重试')

    await wrapper.get('button').trigger('click')

    expect(wrapper.emitted('action')).toHaveLength(1)
  })
})
