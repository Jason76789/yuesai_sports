<template>
  <div ref="chartRef" class="bar-chart" :style="{ height: height }" v-loading="loading"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

/**
 * ECharts 柱状图封装。
 * props.option 为完整 ECharts 配置；未设置 series 时显示空态。
 */
const props = defineProps({
  option: { type: Object, default: () => ({}) },
  height: { type: String, default: '300px' },
  loading: { type: Boolean, default: false },
})

const chartRef = ref(null)
let chart = null
let resizeObserver = null

const CHART_COLORS = ['#0D4A54', '#F06D22', '#4A90A4', '#7FB3C0', '#A8D0DA', '#E4EDF1']

function buildOption() {
  const base = {
    color: CHART_COLORS,
    textStyle: { fontFamily: 'inherit' },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
  }
  return { ...base, ...props.option }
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
  () => props.option,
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
.bar-chart {
  width: 100%;
}
</style>
