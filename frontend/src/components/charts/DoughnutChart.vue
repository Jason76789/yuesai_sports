<template>
  <div ref="chartRef" class="doughnut-chart" :style="{ height: height }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

/**
 * ECharts 环形图封装：props.data = [{ name, value }]，props.title 为中心标题。
 */
const props = defineProps({
  data: { type: Array, default: () => [] },
  title: { type: String, default: '状态分布' },
  height: { type: String, default: '300px' },
})

const chartRef = ref(null)
let chart = null
let resizeObserver = null

const CHART_COLORS = ['#0D4A54', '#F06D22', '#4A90A4', '#7FB3C0', '#A8D0DA', '#E4EDF1']

function buildOption() {
  return {
    color: CHART_COLORS,
    textStyle: { fontFamily: 'inherit' },
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 10, itemHeight: 10 },
    series: [
      {
        name: props.title,
        type: 'pie',
        radius: ['45%', '70%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 4 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        labelLine: { show: false },
        data: props.data,
      },
    ],
    graphic: [
      {
        type: 'text',
        left: 'center',
        top: '39%',
        style: { text: props.title, fill: '#8492A6', fontSize: 12 },
      },
    ],
  }
}

function render() {
  if (!chart) return
  chart.setOption(buildOption(), true)
}

function handleResize() {
  chart?.resize()
}

onMounted(() => {
  chart = echarts.init(chartRef.value)
  render()
  if (typeof ResizeObserver !== 'undefined') {
    resizeObserver = new ResizeObserver(handleResize)
    resizeObserver.observe(chartRef.value)
  } else {
    window.addEventListener('resize', handleResize)
  }
})

watch(
  () => [props.data, props.title],
  () => nextTick(render),
  { deep: true }
)

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
  } else {
    window.removeEventListener('resize', handleResize)
  }
  chart?.dispose()
  chart = null
})
</script>

<style scoped>
.doughnut-chart {
  width: 100%;
}
</style>
