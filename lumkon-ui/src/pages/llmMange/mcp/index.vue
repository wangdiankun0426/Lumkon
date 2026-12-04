<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="mcp-header">
      <div class="mcp-header-left">
        <div class="mcp-header-title">
          MCP服务
        </div>
        <div class="mcp-header-subtitle">管理供智能体接入调用的 MCP 服务器，统一维护传输与连通参数</div>
      </div>
      <div class="mcp-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索服务名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['llm:mcp:create']"
            type="primary"
            @click="handleOpenCreate"
        >
          <el-icon><Plus /></el-icon>新增MCP服务
        </el-button>
      </div>
    </div>

    <!-- MCP 卡片网格 -->
    <div
        class="mcp-grid info-card-grid"
        v-if="mcpList.length"
    >
      <info-card
          v-for="item in mcpList"
          :key="item.id"
          :icon="Mcp"
          :title="item.name"
          :description="item.description"
          :tag="healthTag(item)"
          :disabled="item.status !== 1"
          :actions="cardActions(item)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的服务' : '暂无 MCP 服务'"
        :image-size="120"
    />
    <!-- 分页 -->
    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
    />

    <!-- 新增 / 修改 MCP 服务表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="40%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
    >
      <el-form
          ref="formRef"
          :model="mcpForm"
          :rules="formRules"
          label-width="100px"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="mcpForm.name"
              placeholder="请输入名称"
              maxlength="50"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="传输类型"
            prop="transport"
        >
          <el-select
              v-model="mcpForm.transport"
              style="width: 100%"
          >
            <el-option
                label="HTTP"
                :value="2"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="独立密钥"
            prop="secretKey"
            :required="!mcpForm.id"
        >
          <el-input
              v-model="mcpForm.secretKey"
              type="password"
              :placeholder="mcpForm.id ? '留空表示不更换独立密钥' : '请输入独立密钥'"
              maxlength="256"
              autocomplete="new-password"
              show-password
          />
        </el-form-item>
        <el-form-item
            label="URL"
            prop="url"
        >
          <el-input
              v-model="mcpForm.url"
              placeholder="如：http://127.0.0.1:8080/mcp"
              maxlength="200"
          />
        </el-form-item>
        <el-form-item
            label="超时(秒)"
            prop="timeout"
        >
          <el-input-number
              v-model="mcpForm.timeout"
              :min="1"
              :max="600"
              :step="1"
          />
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="mcpForm.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item label="描述">
          <el-input
              v-model="mcpForm.description"
              type="textarea"
              :rows="3"
              placeholder="请输入描述"
              maxlength="200"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '名称为必填项，建议使用能体现服务用途的标识，便于后续识别；',
            '传输类型仅支持 HTTP；',
            '新增需填写独立密钥，编辑留空表示不更换，独立密钥不会回显；',
            '超时时间取值范围 1-600 秒，建议根据目标服务响应速度合理设置；',
            '状态默认启用，禁用后该 MCP 服务器不会被业务调用；',
            '健康状态由定时探活与手动测试更新，异常时悬浮卡片标签可查看错误详情。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmit"
          >保存</el-button>
          <el-button @click="handleCloseForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 可用工具弹窗 -->
    <el-dialog
        v-model="toolsDialogVisible"
        :title="'可用工具 - ' + currentToolsName"
        width="1000px"
        append-to-body
    >
      <el-table
          :data="toolList"
          v-loading="toolsLoading"
          size="small"
          max-height="420"
      >
        <el-table-column
            label="工具方法名"
            width="200"
        >
          <template #default="scope">
            <span class="tool-name">{{ scope.row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column
            label="描述"
            min-width="240"
            show-overflow-tooltip
        >
          <template #default="scope">
            {{ scope.row.description || '暂无描述' }}
          </template>
        </el-table-column>
        <template #empty>暂无可用工具</template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { formatDate } from '@/utils/dateUtil'
import {
  pageMcpListAPI,
  detailMcpAPI,
  createMcpAPI,
  updateMcpAPI,
  deleteMcpAPI,
  testMcpAPI,
  listMcpToolsAPI,
  type McpQuery,
  type McpRow,
  type McpSaveParams,
  type McpToolRow
} from '@/api/llm/mcp'
import { isOk } from '@/types/api'
import { Search, Plus } from '@element-plus/icons-vue'
import InfoCard from '@/components/InfoCard/index.vue'
import FormTip from '@/components/FormTip/index.vue'
import Mcp from "@/assets/icons/mcp.vue";

interface McpForm {
  /**
   * 服务器id，修改时有值
   */
  id?: number;

  /**
   * 名称
   */
  name: string;

  /**
   * 独立密钥明文，编辑留空表示不更换
   */
  secretKey: string;

  /**
   * 传输类型，2 HTTP
   */
  transport: number;

  /**
   * 服务URL
   */
  url: string;

  /**
   * 连接超时秒
   */
  timeout: number;

  /**
   * 描述
   */
  description: string;

  /**
   * 状态，1启用 -1停用
   */
  status: number;
}

interface CardAction {
  /**
   * 动作键
   */
  key: string;

  /**
   * 动作名称
   */
  label: string;

  /**
   * 图标名
   */
  icon: string;

  /**
   * 是否加载中
   */
  loading?: boolean;

  /**
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

interface HealthTag {
  /**
   * 标签类型，对齐 InfoCard 标签契约
   */
  type: 'primary' | 'success' | 'info' | 'warning' | 'danger';

  /**
   * 标签文本
   */
  text: string;

  /**
   * 悬浮提示
   */
  title: string;
}

const mcpList = ref<McpRow[]>([])
const total = ref<number>(0)
const pageSizes = [15, 30, 50]
const keyword = ref<string>('')
// 分页查询条件
const query = ref<McpQuery>({
  pageNo: 1,
  pageSize: 15,
})

// 表单
const formVisible = ref<boolean>(false)
const formTitle = ref<string>('')
const formRef = ref<FormInstance | null>(null)
const mcpForm = ref<McpForm>(createEmptyForm())
const formRules: FormRules<McpForm> = {
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  secretKey: [{ validator: validateSecretKey, trigger: 'blur' }],
  url: [{ required: true, message: '请输入 URL', trigger: 'blur' }],
  timeout: [{ required: true, message: '请输入超时时间', trigger: 'blur' }]
}

// 测试中状态映射，按 id 维度控制 loading
const testingMap = reactive<Record<string, boolean>>({})

// 可用工具弹窗
const toolsDialogVisible = ref<boolean>(false)
const toolsLoading = ref<boolean>(false)
const toolList = ref<McpToolRow[]>([])
const currentToolsName = ref<string>('')
// 工具拉取中状态映射，按 id 维度控制 loading
const toolsLoadingMap = reactive<Record<string, boolean>>({})

let searchTimer: ReturnType<typeof setTimeout> | null = null

onMounted(() => {
  handleGetList()
})

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
})

/**
 * 名称搜索防抖，300ms 后回到第一页并重新查询
 */
watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1
    handleGetList()
  }, 300)
})

/**
 * 构造空表单对象
 */
function createEmptyForm(): McpForm {
  return {
    id: undefined,
    name: '',
    secretKey: '',
    transport: 2,
    url: '',
    timeout: 30,
    description: '',
    status: 1
  }
}

/**
 * 卡片健康标签，异常红色正常绿色，悬浮展示错误与最近探活时间
 * @param item 列表项
 */
function healthTag(item: McpRow): HealthTag {
  const abnormal = item.healthStatus === 2
  const checkTime = item.lastCheckDt ? formatDate(item.lastCheckDt) : '尚未探活'
  const lines = [`传输：${item.transportName || '未知'}`, `最近探活：${checkTime}`]
  if (abnormal) {
    lines.unshift(item.lastError || '探活失败')
  }
  return {
    type: abnormal ? 'danger' : 'success',
    text: abnormal ? '异常' : '正常',
    title: lines.join('\n')
  }
}

/**
 * 校验独立密钥，新增必填，编辑允许留空
 * @param rule 校验规则
 * @param value 字段值
 * @param callback 校验回调
 */
function validateSecretKey(rule: unknown, value: unknown, callback: (error?: string | Error) => void): void {
  const text = value == null ? '' : String(value)
  if (!mcpForm.value.id && !text.trim()) {
    callback(new Error('请输入独立密钥'))
    return
  }
  callback()
}

/**
 * 分页查询 MCP 服务列表，携带名称关键字
 */
function handleGetList(): void {
  const params: McpQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }
  if (keyword.value) {
    params.name = keyword.value
  }
  pageMcpListAPI(params).then(res => {
    if (!isOk(res)) return
    mcpList.value = res.data.rows || []
    total.value = res.data.total || 0
  })
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size 每页条数
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size
  query.value.pageNo = 1
  handleGetList()
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  handleGetList()
}

/**
 * 卡片底部工具栏按钮
 * @param item MCP 服务行数据
 */
function cardActions(item: McpRow): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['llm:mcp:update'], onClick: () => handleOpenUpdate(item) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['llm:mcp:delete'], onClick: () => handleDelete(item) },
    { key: 'tools', label: '工具', icon: 'Menu', loading: item.id ? !!toolsLoadingMap[item.id] : false, perms: ['llm:mcp:listTools'], onClick: () => handleViewTools(item)},
    { key: 'test', label: '测试', icon: 'Tools', loading: item.id ? !!testingMap[item.id] : false, perms: ['llm:mcp:test'], onClick: () => handleTest(item)},
  ]
}

/**
 * 打开新建表单
 */
function handleOpenCreate(): void {
  mcpForm.value = createEmptyForm()
  formTitle.value = '新增 MCP 服务'
  formVisible.value = true
}

/**
 * 打开修改表单，先拉取详情
 * @param item MCP 服务行数据
 */
function handleOpenUpdate(item: McpRow): void {
  detailMcpAPI({ id: item.id }).then(res => {
    if (!isOk(res) || !res.data) return
    const data = res.data
    mcpForm.value = {
      id: data.id,
      name: data.name ?? '',
      secretKey: '',
      transport: data.transport ?? 2,
      url: data.url || '',
      timeout: data.timeout ?? 30,
      description: data.description || '',
      status: data.status ?? 1
    }
    formTitle.value = '修改 MCP 服务'
    formVisible.value = true
  })
}

/**
 * 测试连通性
 * @param item MCP 服务行数据
 */
function handleTest(item: McpRow): void {
  const id = item.id
  if (!id || testingMap[id]) return
  testingMap[id] = true
  testMcpAPI({ id }).then(res => {
    // 需区分 2202 业务码，保留内联判断不用 isOk
    if (res && res.code === 200) {
      ElMessage.success('连接成功')
    } else if (res && res.code === 2202) {
      ElMessage.error('连接失败')
    }
  }).finally(() => {
    testingMap[id] = false
    // 测试结果已写入健康列，刷新列表展示最新健康状态
    handleGetList()
  })
}

/**
 * 实时拉取 MCP 服务可用工具并弹窗展示
 * @param item MCP 服务行数据
 */
function handleViewTools(item: McpRow): void {
  const id = item.id
  if (!id || toolsLoadingMap[id]) return
  toolsLoadingMap[id] = true
  currentToolsName.value = item.name ?? ''
  toolList.value = []
  toolsDialogVisible.value = true
  toolsLoading.value = true
  listMcpToolsAPI({ id }).then(res => {
    if (isOk(res)) {
      toolList.value = res.data || []
    } else {
      toolsDialogVisible.value = false
    }
  }).finally(() => {
    toolsLoading.value = false
    toolsLoadingMap[id] = false
  })
}

/**
 * 删除二次确认
 * @param item MCP 服务行数据
 */
function handleDelete(item: McpRow): void {
  ElMessageBox.confirm('是否确定删除此 MCP 服务?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    deleteMcpAPI({ id: item.id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('删除成功')
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (mcpList.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1
      }
      handleGetList()
    })
  }).catch(() => {})
}

/**
 * 关闭表单并重置
 */
function handleCloseForm(): void {
  mcpForm.value = createEmptyForm()
  if (formRef.value) {
    formRef.value.clearValidate()
  }
  formVisible.value = false
}

/**
 * 提交表单
 */
function handleSubmit(): void {
  formRef.value?.validate(valid => {
    if (!valid) return
    const data = buildSubmitData()
    const api = data.id ? updateMcpAPI : createMcpAPI
    api(data).then(res => {
      // 需区分 2202 名称重复码，保留内联判断不用 isOk
      if (res && res.code === 200) {
        ElMessage.success(data.id ? '修改成功' : '创建成功')
        handleCloseForm()
        handleGetList()
      } else if (res && res.code === 2202) {
        ElMessage.error('名称已存在')
      }
    })
  })
}

/**
 * 组装提交数据
 */
function buildSubmitData(): McpSaveParams {
  const form = mcpForm.value
  const data: McpSaveParams = {
    name: form.name,
    transport: form.transport,
    secretKey: form.secretKey,
    url: form.url,
    timeout: form.timeout,
    description: form.description,
    status: form.status
  }
  if (form.id) {
    data.id = form.id
    if (!form.secretKey || !form.secretKey.trim()) {
      data.secretKey = undefined
    }
  }
  return data
}
</script>

<style scoped lang="scss">
.mcp-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.mcp-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.mcp-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.mcp-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.mcp-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.mcp-grid {
  height: calc(100vh - #{$nav-height} - 175px);
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.empty-grid {
  height: calc(100vh - #{$nav-height} - 175px);
}

.drawer-footer {
  padding: 0 $spacing-md;
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

.tool-name {
  font-family: 'Courier New', Consolas, monospace;
  font-size: 12px;
  color: $color-primary;
  word-break: break-all;
}
</style>
