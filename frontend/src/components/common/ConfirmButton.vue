<template>
  <el-button
    :type="buttonType"
    :disabled="disabled"
    :loading="loading"
    @click="onClick"
  >
    <slot>{{ buttonText }}</slot>
  </el-button>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'

/**
 * 二次确认按钮封装：用于开始比赛 / 发布 / 撤销发布等关键操作。
 * 用法：传入 async action 函数；确认后执行并在执行期间显示 loading。
 * 也保留 confirm 事件供父组件监听。
 */
const props = defineProps({
  buttonText: { type: String, default: '确定' },
  buttonType: { type: String, default: 'primary' },
  /** 弹窗标题 */
  title: { type: String, default: '操作确认' },
  /** 弹窗正文 */
  message: { type: String, default: '确定执行该操作吗？' },
  disabled: { type: Boolean, default: false },
  /** 确认后执行的异步函数 */
  action: { type: Function, default: null },
})

const emit = defineEmits(['confirm'])
const loading = ref(false)

async function onClick() {
  try {
    await ElMessageBox.confirm(props.message, props.title, {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
  } catch (e) {
    return // 用户取消
  }
  loading.value = true
  try {
    emit('confirm')
    if (typeof props.action === 'function') {
      await props.action()
    }
  } catch (e) {
    ElMessage.error(e?.message || '操作失败，请重试')
  } finally {
    loading.value = false
  }
}
</script>
