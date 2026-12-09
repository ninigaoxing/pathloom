import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import MetricCard from './MetricCard.vue'
import type { Metric } from '../types'

const metric: Metric = {
  key: 'mastery',
  label: '平均掌握度',
  value: '56',
  unit: '%',
  hint: '仍有提升空间'
}

describe('MetricCard', () => {
  it('渲染指标名称、数值、单位与提示', () => {
    const wrapper = mount(MetricCard, { props: { metric, index: 0 } })

    expect(wrapper.text()).toContain('平均掌握度')
    expect(wrapper.text()).toContain('56')
    expect(wrapper.text()).toContain('%')
    expect(wrapper.text()).toContain('仍有提升空间')
  })
})
