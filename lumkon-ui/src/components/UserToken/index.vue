<template>
  <!-- 访问令牌弹窗：供 Word 插件等本地客户端换取登录态，入口在导航栏 -->
  <el-dialog
      v-model="visible"
      title="访问令牌"
      width="1100"
      :before-close="closeDialog"
  >
    <div class="user-token-panel">
      <div class="ut-toolbar">
        <span class="ut-hint">令牌用于 Word 插件登录，明文仅在创建时展示一次，请立即复制保存</span>
        <el-button
            type="primary"
            @click="openCreateDrawer"
        >
          <el-icon><Plus /></el-icon>生成令牌
        </el-button>
      </div>

      <el-table
          v-loading="loading"
          :data="tokenList"
          height="372"
          class="ut-table"
      >
        <el-table-column
            prop="name"
            label="名称"
            min-width="140"
            align="left"
        >
          <template #header>
            <div class="header-filter">
              <span>名称</span>
              <el-input
                  v-if="searchFlag.name"
                  ref="nameInputRef"
                  v-model="keyword"
                  class="header-search"
                  size="small"
                  clearable
                  placeholder="检索名称"
                  @clear="commitSearch"
                  @keyup.enter="commitSearch"
                  @blur="handleFilterBlur"
                  @keyup.esc="searchFlag.name = false"
              />
              <el-button
                  v-else
                  type="info"
                  link
                  :icon="Search"
                  @click.stop="openFilter"
              />
            </div>
          </template>
          <template #default="scope">
            <span class="ut-name">{{ scope.row.name || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column
            prop="tokenPrefix"
            label="令牌前缀"
            min-width="130"
            align="left"
        >
          <template #default="scope">
            <span class="ut-prefix">{{ scope.row.tokenPrefix || '-' }}…</span>
          </template>
        </el-table-column>
        <el-table-column
            label="状态"
            width="90"
            align="center"
        >
          <template #default="scope">
            <el-tag
                :type="isExpired(scope.row) ? 'info' : 'success'"
                effect="light"
                size="small"
            >{{ isExpired(scope.row) ? '已过期' : '有效' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column
            label="最近使用"
            width="160"
            align="center"
        >
          <template #default="scope">
            {{ scope.row.lastUsedDt || '未使用' }}
          </template>
        </el-table-column>
        <el-table-column
            label="创建时间"
            width="160"
            align="center"
        >
          <template #default="scope">
            {{ scope.row.createdDt || '-' }}
          </template>
        </el-table-column>
        <el-table-column
            label="操作"
            width="90"
            align="center"
        >
          <template #default="scope">
            <el-button
                type="danger"
                text
                @click="handleRevoke(scope.row)"
            >
              <el-icon><Delete /></el-icon>
              <span class="ut-op">吊销</span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="ut-pagination">
        <el-pagination
            v-model:current-page="pageNo"
            size="small"
            background
            layout="total, prev, pager, next"
            :page-size="pageSize"
            :total="total"
            @current-change="getList"
        />
      </div>
    </div>

    <!-- 生成令牌 -->
    <el-drawer
        v-model="createVisible"
        title="生成访问令牌"
        direction="ltr"
        size="420px"
        append-to-body
        :close-on-click-modal="false"
    >
      <el-form
          ref="createFormRef"
          :model="createForm"
          :rules="createRules"
          label-width="80px"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="createForm.name"
              placeholder="例如：办公电脑 Word 插件"
              maxlength="50"
              show-word-limit
          />
        </el-form-item>
        <el-form-item label="有效期">
          <el-select
              v-model="createForm.expireDays"
              style="width: 100%"
          >
            <el-option
                v-for="item in expireOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
            type="primary"
            :loading="creating"
            @click="submitCreate"
        >生成</el-button>
        <el-button @click="createVisible = false">取消</el-button>
      </template>
    </el-drawer>

    <!-- 明文令牌只展示一次 -->
    <el-dialog
        v-model="plainVisible"
        title="令牌已生成"
        width="520"
        append-to-body
        :close-on-click-modal="false"
    >
      <div class="ut-plain-tip">请立即复制并妥善保存，关闭后无法再次查看明文</div>
      <div class="ut-plain-box">{{ plainToken }}</div>
      <template #footer>
        <el-button
            type="primary"
            @click="copyText(plainToken)"
        >复制令牌</el-button>
        <el-button @click="plainVisible = false">我已保存</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { Delete, Plus, Search } from '@element-plus/icons-vue'
import {
  createUserTokenAPI,
  pageUserTokenAPI,
  revokeUserTokenAPI
} from '@/api/manage/auth/userToken'
import type { UserTokenCreateParams, UserTokenRow } from '@/api/manage/auth/userToken'
import { isOk } from '@/types/api'

interface Props {
  /**
   * 弹窗显隐
   */
  modelValue?: boolean
}

// 有效期选项，后端最长 365 天
interface ExpireOption {
  /**
   * 天数
   */
  value: number

  /**
   * 展示文案
   */
  label: string
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: false
})

const emit = defineEmits<{
  /**
   * 同步弹窗显隐
   */
  'update:modelValue': [value: boolean]
}>()

// 弹窗显隐双向绑定
const visible = computed<boolean>({
  get: () => props.modelValue,
  set: val => emit('update:modelValue', val)
})

const tokenList = ref<UserTokenRow[]>([])
const loading = ref<boolean>(false)
const pageNo = ref<number>(1)
const pageSize = 10
const total = ref<number>(0)

// 表头内嵌检索：默认收起为放大镜，点击后展开输入框
const keyword = ref<string>('')
const searchFlag = ref<{ name: boolean }>({ name: false })
const nameInputRef = ref<{ focus: () => void } | null>(null)

// 生成令牌
const createVisible = ref<boolean>(false)
const creating = ref<boolean>(false)
const createFormRef = ref<FormInstance | null>(null)
const createForm = ref<UserTokenCreateParams>({ name: '', expireDays: 90 })
const createRules: FormRules<UserTokenCreateParams> = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }]
}

const expireOptions: ExpireOption[] = [
  { value: 30, label: '30 天' },
  { value: 90, label: '90 天（推荐）' },
  { value: 180, label: '180 天' },
  { value: 365, label: '365 天' }
]

// 明文令牌弹窗
const plainVisible = ref<boolean>(false)
const plainToken = ref<string>('')

// 弹窗打开时重置检索并加载列表，避免沿用上次的筛选条件
watch(() => props.modelValue, val => {
  if (val) {
    keyword.value = ''
    searchFlag.value.name = false
    pageNo.value = 1
    getList()
  }
})

/**
 * 查询我的令牌列表
 */
function getList(): void {
  loading.value = true
  pageUserTokenAPI({
    name: keyword.value || undefined,
    pageNo: pageNo.value,
    pageSize
  }).then(res => {
    if (isOk(res)) {
      tokenList.value = res.data?.rows || []
      total.value = res.data?.total || 0
    }
    loading.value = false
  })
}

/**
 * 判断令牌是否已过期
 * @param row 令牌行
 * @returns 是否过期
 */
function isExpired(row: UserTokenRow): boolean {
  if (!row.expiresDt) {
    return false
  }
  return new Date(row.expiresDt.replace(/-/g, '/')).getTime() < Date.now()
}

/**
 * 展开表头检索框
 */
function openFilter(): void {
  searchFlag.value.name = true
  nextTick(() => nameInputRef.value?.focus())
}

/**
 * 提交表头检索
 */
function commitSearch(): void {
  pageNo.value = 1
  searchFlag.value.name = false
  getList()
}

/**
 * 检索框失焦时收起；有输入值则视为提交
 */
function handleFilterBlur(): void {
  if (keyword.value) {
    commitSearch()
    return
  }
  searchFlag.value.name = false
}

/**
 * 打开生成令牌抽屉
 */
function openCreateDrawer(): void {
  createForm.value = { name: '', expireDays: 90 }
  createVisible.value = true
}

/**
 * 提交生成令牌
 */
function submitCreate(): void {
  createFormRef.value?.validate(valid => {
    if (!valid) {
      return
    }
    creating.value = true
    createUserTokenAPI(createForm.value).then(res => {
      creating.value = false
      if (!isOk(res)) {
        return
      }
      createVisible.value = false
      plainToken.value = res.data || ''
      plainVisible.value = true
      pageNo.value = 1
      getList()
    }).catch(() => {
      creating.value = false
    })
  })
}

/**
 * 吊销令牌
 * @param row 令牌行
 */
function handleRevoke(row: UserTokenRow): void {
  ElMessageBox.confirm('吊销后使用该令牌的客户端将立即无法登录，是否继续?', '提示', {
    confirmButtonText: '确定吊销',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    revokeUserTokenAPI({ id: row.id }).then(res => {
      if (!isOk(res)) {
        return
      }
      ElMessage.success('已吊销')
      getList()
    })
  }).catch(() => {})
}

/**
 * 复制文本到剪贴板
 * @param text 待复制文本
 */
function copyText(text: string): void {
  if (!text) {
    return
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(() => {
      ElMessage.success('已复制')
    }).catch(() => {
      ElMessage.warning('复制失败 请手动复制')
    })
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = text
  textarea.style.position = 'fixed'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  try {
    document.execCommand('copy')
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败 请手动复制')
  }
  document.body.removeChild(textarea)
}

/**
 * 关闭弹窗
 */
function closeDialog(): void {
  visible.value = false
}
</script>

<style scoped lang="scss">
.user-token-panel {
  display: flex;
  flex-direction: column;
}

.ut-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-md;
  margin-bottom: $spacing-sm;
}

.ut-hint {
  font-size: 12px;
  color: $color-text-secondary;
}

.header-filter {
  display: flex;
  align-items: center;
  gap: 6px;

  span {
    font-weight: 600;
  }
}

.header-search {
  width: 110px;
}

.ut-name {
  font-weight: 600;
  color: $color-text-primary;
}

.ut-prefix {
  font-family: monospace;
  font-size: 12.5px;
  color: $color-text-secondary;
}

.ut-op {
  font-size: 12px;
  font-weight: 500;
}

.ut-pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: $spacing-sm;
}

.ut-plain-tip {
  margin-bottom: $spacing-sm;
  font-size: 12.5px;
  color: $ds-warn-tx;
}

.ut-plain-box {
  padding: $spacing-md;
  background-color: $bg-page;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  font-family: monospace;
  font-size: 13px;
  line-height: 1.6;
  word-break: break-all;
  user-select: all;
}
</style>
