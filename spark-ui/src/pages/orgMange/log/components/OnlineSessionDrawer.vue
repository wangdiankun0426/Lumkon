<template>
  <el-drawer v-model="drawerVisible" direction="ltr" title="在线会话" size="64%">
    <el-table v-loading="loading" :data="records" height="calc(100vh - 150px)">
      <el-table-column label="用户" min-width="160">
        <template #default="scope">{{ scope.row.userName || `用户 ${scope.row.userId}` }}</template>
      </el-table-column>
      <el-table-column label="客户端" width="130">
        <template #default="scope">{{ platformName(scope.row.loginPlatform) }}</template>
      </el-table-column>
      <el-table-column label="登录时间" width="180">
        <template #default="scope">{{ formatDate(scope.row.loginTime) }}</template>
      </el-table-column>
      <el-table-column label="会话" min-width="140">
        <template #default="scope">{{ maskSession(scope.row.sessionId) }}</template>
      </el-table-column>
      <el-table-column fixed="right" label="操作" width="110" align="center">
        <template #default="scope">
          <el-button v-hasPermi="['log:login:forceLogout']" text type="danger" @click="forceLogout(scope.row)">强制退出</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      v-model:current-page="query.pageNo"
      v-model:page-size="query.pageSize"
      :total="total"
      :page-sizes="[30, 50, 100]"
      layout="total, sizes, prev, pager, next"
      @current-change="loadSessions"
      @size-change="changeSize"
    />
  </el-drawer>
</template>

<script setup>
import {computed, reactive, ref, watch} from 'vue'
import {ElMessage, ElMessageBox} from 'element-plus'
import {pageOnlineSessionListAPI} from '@/api/manage/audit/auditEvent.js'
import {forceLogoutAPI} from '@/api/manage/auth/login.js'
import {formatDate} from '@/utils/dateUtil.js'

const props = defineProps({
  modelValue: {type: Boolean, default: false}
})
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const records = ref([])
const total = ref(0)
const query = reactive({pageNo: 1, pageSize: 30})
const drawerVisible = computed({
  get: () => props.modelValue,
  set: value => emit('update:modelValue', value)
})

watch(drawerVisible, visible => {
  if (!visible) return
  query.pageNo = 1
  loadSessions()
})

/**
 * 查询当前租户在线会话
 */
async function loadSessions() {
  loading.value = true
  const res = await pageOnlineSessionListAPI(query)
  if (res.code === 200) {
    records.value = res.data.rows
    total.value = res.data.total
  }
  loading.value = false
}

/**
 * 修改每页数量并回到第一页
 */
function changeSize() {
  query.pageNo = 1
  loadSessions()
}

/**
 * 转换登录平台展示名称
 * @param platform 平台编码
 * @returns {string} 平台名称
 */
function platformName(platform) {
  const names = {1: 'PC浏览器', 2: '移动端H5', 3: 'PC客户端', 4: '企业微信PC', 5: '企业微信移动端', 6: '微信小程序'}
  return names[platform] || '未知客户端'
}

/**
 * 隐藏会话凭证主体
 * @param sessionId 会话标识
 * @returns {string} 脱敏会话
 */
function maskSession(sessionId) {
  if (!sessionId) return '未记录'
  return `****${sessionId.slice(-6)}`
}

/**
 * 强制退出指定在线会话
 * @param row 在线会话
 */
function forceLogout(row) {
  ElMessageBox.confirm('是否确定强制退出该用户的当前会话？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    const res = await forceLogoutAPI({sessionId: row.sessionId})
    if (res.code !== 200) return
    ElMessage.success('会话已退出')
    loadSessions()
  }).catch(() => {})
}
</script>
