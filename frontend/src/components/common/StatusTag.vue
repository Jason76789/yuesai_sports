<template>
  <el-tag :type="tagType" effect="light" size="default" disable-transitions>
    {{ text }}
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'
import { statusText } from '@/utils/format'

const props = defineProps({
  /** 状态字符串（全大写枚举） */
  value: { type: String, default: '' },
})

const TYPE_MAP = {
  DRAFT: 'info',
  REGISTRATION: 'success',
  CLOSED: 'warning',
  RUNNING: 'primary',
  FINISHED: 'info',
  PENDING_LEADER: 'warning',
  PENDING_ADMIN: 'primary',
  APPROVED: 'success',
  REJECTED: 'danger',
  WITHDRAWN: 'info',
  PUBLISHED: 'success',
  NOT_REQUIRED: 'info',
  NORMAL: 'success',
  DNS: 'info',
  FOUL: 'danger',
  NONE: 'info',
  APPROVE: 'success',
  REJECT: 'danger',
}

const tagType = computed(() => TYPE_MAP[props.value] || 'info')
const text = computed(() => statusText(props.value))
</script>
