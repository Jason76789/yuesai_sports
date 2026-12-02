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

function chartColors() {
 const css = getComputedStyle(document.documentElement)
 return ['primary', 'accent', 'primary-light', 'chart-4', 'chart-5', 'chart-6'].map(name => css.getPropertyValue(`--color-${name}`).trim())
}

function buildOption() {
  const base = {
    color: chartColors(),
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
