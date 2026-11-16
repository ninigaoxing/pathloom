<script setup lang="ts">
import { computed } from 'vue'
import VChart from 'vue-echarts'
import type { GraphData, GraphNode } from '../types'

const props = defineProps<{
  graph: GraphData
  selectedId?: number | null
}>()

const emit = defineEmits<{ (e: 'select', node: GraphNode): void }>()

const palette = ['#3A5BD9', '#16A97A', '#6C8CFF', '#F5A623', '#7C5CD6', '#2FA8C4', '#E5484D']

function colorOf(mastery: number) {
  if (mastery < 40) return '#E5484D'
  if (mastery < 55) return '#F5A623'
  if (mastery < 75) return '#6C8CFF'
  return '#16A97A'
}

const chapters = computed(() => Array.from(new Set(props.graph.nodes.map((n) => n.chapter))))

const option = computed(() => ({
  backgroundColor: 'transparent',
  tooltip: {
    backgroundColor: 'rgba(14,19,48,0.92)',
    borderWidth: 0,
    textStyle: { color: '#fff', fontSize: 12 },
    formatter: (params: any) => {
      if (params.dataType !== 'node') return ''
      const node = props.graph.nodes.find((n) => n.id === Number(params.data.id))
      if (!node) return ''
      return `<b>${node.name}</b><br/>${node.chapter} · 难度 ${node.difficulty}/5<br/>掌握度 ${node.mastery}%`
    }
  },
  series: [
    {
      type: 'graph',
      layout: 'force',
      roam: true,
      draggable: true,
      cursor: 'pointer',
      focusNodeAdjacency: true,
      force: { repulsion: 240, edgeLength: [64, 132], gravity: 0.12, friction: 0.2 },
      symbol: 'circle',
      label: {
        show: true,
        position: 'bottom',
        distance: 5,
        fontSize: 10,
        color: '#5A6178',
        formatter: (params: any) => (params.data.name as string).slice(0, 7)
      },
      labelLayout: { hideOverlap: true },
      lineStyle: { color: 'rgba(90,97,120,0.24)', width: 1, curveness: 0.08 },
      emphasis: {
        focus: 'adjacency',
        scale: 1.12,
        lineStyle: { width: 2.4, color: 'rgba(58,91,217,0.65)' },
        label: { fontSize: 11, fontWeight: 'bold', color: '#12172B' }
      },
      categories: chapters.value.map((name, i) => ({ name, itemStyle: { color: palette[i % palette.length] } })),
      data: props.graph.nodes.map((node) => {
        const selected = props.selectedId === node.id
        return {
          id: String(node.id),
          name: node.name,
          value: node.mastery,
          symbolSize: 13 + node.difficulty * 4 + (selected ? 4 : 0),
          category: chapters.value.indexOf(node.chapter),
          itemStyle: {
            color: colorOf(node.mastery),
            borderColor: selected ? '#233C9E' : '#ffffff',
            borderWidth: selected ? 3 : 2,
            shadowBlur: selected ? 18 : 8,
            shadowColor: selected ? 'rgba(58,91,217,0.45)' : 'rgba(35,60,158,0.16)'
          }
        }
      }),
      links: props.graph.edges.map((edge) => ({
        source: String(edge.source),
        target: String(edge.target),
        lineStyle: {
          type: edge.type === 'related' ? 'dashed' : 'solid',
          opacity: edge.type === 'related' ? 0.45 : 0.8
        }
      }))
    }
  ]
}))

function onClick(params: any) {
  if (params.dataType !== 'node') return
  const node = props.graph.nodes.find((n) => n.id === Number(params.data.id))
  if (node) emit('select', node)
}
</script>

<template>
  <VChart class="h-full w-full" :option="option" autoresize @click="onClick" />
</template>
