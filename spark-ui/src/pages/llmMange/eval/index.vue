<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="eval-header">
      <div class="eval-header-left">
        <div class="eval-header-title">检索评估</div>
        <div class="eval-header-subtitle">维护评测集并批量评估知识库检索效果，量化命中率与 MRR</div>
      </div>
      <div class="eval-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索评测集名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['kb:eval:create']"
            type="primary"
            @click="handleOpenCreateForm"
        >
          <el-icon><Plus /></el-icon>新增评测集
        </el-button>
      </div>
    </div>
    <!-- 评测集卡片网格 -->
    <div
        class="eval-grid"
        v-if="evalSetList.length"
    >
      <info-card
          v-for="item in evalSetList"
          :key="item.id"
          :icon="DataAnalysis"
          :title="item.name"
          :description="cardDescription(item)"
          :tag="cardTag(item)"
          :actions="cardActions(item)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的评测集' : '暂无评测集'"
        :image-size="120"
    />
    <!-- 分页 -->
    <div>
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
    </div>
    <!-- 新增 / 修改 评测集表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="40%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
        destroy-on-close
    >
      <el-form
          :model="form"
          label-width="auto"
          :rules="formRules"
          ref="formRef"
      >
        <el-form-item label="名称" prop="name">
          <el-input
              v-model="form.name"
              placeholder="请输入名称"
              maxlength="128"
              show-word-limit
          />
        </el-form-item>
        <el-form-item label="知识库" prop="kbId">
          <el-select
              v-model="form.kbId"
              placeholder="请选择知识库"
              clearable
              filterable
              style="width: 100%"
          >
            <el-option
                v-for="kb in kbOptions"
                :key="kb.id"
                :label="kb.name"
                :value="kb.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
              v-model="form.description"
              type="textarea"
              :rows="5"
              placeholder="请输入描述"
              maxlength="512"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '名称为必填项，用于在评测集列表中标识；',
            '知识库决定评估时检索的目标库，可先创建后绑定；',
            '创建后在题目管理中维护问题与期望文档，全部题目绑定期望文档后才能发起评估；',
            '评估按知识库当时的召回配置执行并快照留存，调整配置后再次运行即可对比效果。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button type="primary" @click="handleSubmitForm">保存</el-button>
          <el-button @click="handleCloseForm">取消</el-button>
        </div>
      </template>
    </el-drawer>
    <eval-items-drawer ref="itemsDrawerRef" @saved="loadEvalSetList" />
    <eval-runs-drawer ref="runsDrawerRef" />
  </div>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, DataAnalysis } from '@element-plus/icons-vue'
import {
  pageEvalSetListAPI,
  createEvalSetAPI,
  updateEvalSetAPI,
  deleteEvalSetAPI,
  runEvalAPI
} from '@/api/kb/eval.js'
import { pageKnowledgeListAPI } from '@/api/kb/knowledge.js'
import FormTip from '@/components/FormTip/index.vue'
import InfoCard from '@/components/InfoCard/index.vue'
import EvalItemsDrawer from './EvalItemsDrawer.vue'
import EvalRunsDrawer from './EvalRunsDrawer.vue'

const evalSetList = ref([])
const total = ref(0)
const pageSizes = [15, 30, 50]
const keyword = ref('')
const query = ref({
  pageNo: 1,
  pageSize: 15,
})

let searchTimer = null

const itemsDrawerRef = ref(null)
const runsDrawerRef = ref(null)

// 新增 / 修改 表单
const formVisible = ref(false)
const formTitle = ref('')
const formRef = ref(null)

/**
 * 获取表单默认值
 * @returns {{id: undefined, name: string, kbId: undefined, description: string}}
 */
function getDefaultFormData() {
  return {
    id: undefined,
    name: '',
    kbId: undefined,
    description: '',
  }
}
const form = ref(getDefaultFormData())

const formRules = {
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { max: 128, message: '名称不能超过 128 个字符', trigger: 'blur' },
  ],
  description: [
    { max: 512, message: '描述不能超过 512 个字符', trigger: 'blur' },
  ],
}

// 知识库选项
const kbOptions = ref([])

/**
 * 加载知识库选项列表
 */
function loadKbOptions() {
  pageKnowledgeListAPI({ page: false }).then(res => {
    if (res.code === 200 && res.data) {
      kbOptions.value = res.data.rows || []
    }
  })
}

onMounted(() => {
  loadEvalSetList()
  loadKbOptions()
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
    loadEvalSetList()
  }, 300)
})

/**
 * 分页查询评测集列表
 */
function loadEvalSetList() {
  const params = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }
  if (keyword.value) {
    params.name = keyword.value
  }
  pageEvalSetListAPI(params).then(res => {
    if (res.code === 200 && res.data) {
      evalSetList.value = res.data.rows || []
      total.value = res.data.total || 0
    }
  })
}

/**
 * 卡片描述，题数前置便于扫读
 * @param item 评测集行数据
 * @returns {string}
 */
function cardDescription(item) {
  const desc = item.description || '暂无描述'
  return `共 ${item.itemCount || 0} 题 · ${desc}`
}

/**
 * 卡片标签展示知识库绑定状态
 * @param item 评测集行数据
 * @returns {Object}
 */
function cardTag(item) {
  if (!item.kbId) {
    return { text: '未绑定', type: 'warning', title: '未绑定知识库' }
  }
  const kbName = item.kbName || '已绑定'
  return { text: kbName, type: 'info', title: '知识库：' + kbName }
}

/**
 * 卡片底部工具栏按钮
 * @param item 评测集行数据
 * @returns {Array}
 */
function cardActions(item) {
  return [
    { key: 'items', label: '题目', icon: 'Document', perms: ['kb:eval:update'], onClick: () => handleOpenItems(item) },
    { key: 'run', label: '运行', icon: 'VideoPlay', perms: ['kb:eval:run'], onClick: () => handleRun(item) },
    { key: 'runs', label: '运行记录', icon: 'Tickets', perms: ['kb:eval:query'], onClick: () => handleOpenRuns(item) },
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['kb:eval:update'], onClick: () => handleOpenUpdateForm(item) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['kb:eval:delete'], onClick: () => handleDelete(item) }
  ]
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size
 */
function handleSizeChange(size) {
  query.value.pageSize = size
  query.value.pageNo = 1
  loadEvalSetList()
}

/**
 * 切换页码重新查询
 * @param pageNo
 */
function handleCurrentChange(pageNo) {
  query.value.pageNo = pageNo
  loadEvalSetList()
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm() {
  Object.assign(form.value, getDefaultFormData())
  formTitle.value = '新增评测集'
  formVisible.value = true
}

/**
 * 打开修改表单
 * @param item
 */
function handleOpenUpdateForm(item) {
  Object.assign(form.value, getDefaultFormData(), {
    id: item.id,
    name: item.name,
    kbId: item.kbId,
    description: item.description,
  })
  formTitle.value = '修改评测集'
  formVisible.value = true
}

/**
 * 关闭表单
 */
function handleCloseForm() {
  Object.assign(form.value, getDefaultFormData())
  formTitle.value = ''
  formVisible.value = false
}

/**
 * 提交表单（新增 / 修改）
 */
function handleSubmitForm() {
  formRef.value.validate(valid => {
    if (!valid) return
    const data = { ...form.value }
    if (!data.id) {
      createEvalSetAPI(data).then(res => {
        if (res.code !== 200) return
        ElMessage.success('创建成功')
        handleCloseForm()
        loadEvalSetList()
      })
    } else {
      updateEvalSetAPI(data).then(res => {
        if (res.code !== 200) return
        ElMessage.success('修改成功')
        handleCloseForm()
        loadEvalSetList()
      })
    }
  })
}

/**
 * 删除评测集
 * @param item
 */
function handleDelete(item) {
  ElMessageBox.confirm('删除评测集会同时删除其题目，是否确定删除?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteEvalSetAPI({ id: item.id }).then(res => {
      if (res.code !== 200) return
      ElMessage.success('删除成功')
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (evalSetList.value.length === 1 && query.value.pageNo > 1) {
        query.value.pageNo -= 1
      }
      loadEvalSetList()
    })
  }).catch(() => {})
}

/**
 * 打开题目管理抽屉
 * @param item
 */
function handleOpenItems(item) {
  itemsDrawerRef.value.open(item)
}

/**
 * 发起评估并打开运行记录抽屉观察进度
 * @param item
 */
function handleRun(item) {
  runEvalAPI({ setId: item.id }).then(res => {
    if (res.code !== 200) return
    ElMessage.success('评估已发起')
    runsDrawerRef.value.open(item)
  })
}

/**
 * 打开运行记录抽屉
 * @param item
 */
function handleOpenRuns(item) {
  runsDrawerRef.value.open(item)
}
</script>

<style scoped lang="scss">
.eval-header {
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

.eval-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.eval-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.eval-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.eval-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.eval-grid {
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
}
</style>