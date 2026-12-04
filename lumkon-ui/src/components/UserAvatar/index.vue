<template>
  <el-avatar
      :shape="shape"
      :size="size"
      :src="avatarUrl"
  >
    <slot>
      <el-icon><UserFilled /></el-icon>
    </slot>
  </el-avatar>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { UserFilled } from '@element-plus/icons-vue'

defineOptions({ name: 'userAvatar' })

interface Props {
  /**
   * 用户 ID
   */
  userId?: number | string | null

  /**
   * 头像尺寸，数字为 px，字符串取 el-avatar 的 EP size 字面量联合
   */
  size?: number | '' | 'small' | 'default' | 'large'

  /**
   * 形状：circle / square
   */
  shape?: 'circle' | 'square'
}

const props = withDefaults(defineProps<Props>(), {
  userId: undefined,
  size: 40,
  shape: 'circle'
})

// 头像时间戳，刷新时更新以避免浏览器缓存
const timestamp = ref<number>(Date.now())

const baseUrl = process.env.BASE_HTTP_API

const avatarUrl = computed<string | undefined>(() => {
  if (props.userId === undefined || props.userId === null || props.userId === '') {
    return undefined
  }
  return baseUrl + '/sys/user/avatar?id=' + props.userId + '&time=' + timestamp.value
})

/**
 * 刷新头像（清除浏览器缓存重新加载）
 */
function refresh(): void {
  timestamp.value = Date.now()
}

defineExpose({ refresh })
</script>
