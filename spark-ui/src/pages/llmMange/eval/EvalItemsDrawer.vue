<template>
  <el-drawer
      v-model="visible"
      :title="drawerTitle"
      direction="ltr"
      size="55%"
      :close-on-click-modal="false"
      destroy-on-close
  >
    <div class="items-toolbar">
      <el-button type="primary" size="small" @click="handleAddRow">
        <el-icon><Plus /></el-icon>添加题目
      </el-button>
    </div>
    <div v-loading="loading">
      <div
          v-for="(row, idx) in editRows"
          :key="idx"
          class="item-row"
      >
        <span class="item-index">{{ idx + 1 }}</span>
        <el-input
            v-model="row.question"
            class="item-question"
            placeholder="请输入评估问题"
            maxlength="512"
        />
        <el-select
            v-model="row.expectDocIdList"
            class="item-docs"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            :disabled="!kbId"
            placeholder="选择期望文档"
        >
          <el-option
              v-for="doc in docOptions"
              :key="doc.id"
              :label="doc.name"
              :value="doc.id"
          />
        </el-select>
        <el-button
            link
            type="danger"
            @click="handleRemoveRow(idx)"
        >
          <el-icon><Delete /></el-icon>
        </el-button>
      </div>
      <el-empty
          v-if="!editRows.length"
          description="暂无题目，点击上方按钮添加"
          :image-size="100"
      />
    </div>
    <form-tip
        :tips="[
          '每道题填写一个评估问题，并勾选该问题应召回的期望文档；',
          '任一期望文档进入检索排名即记为命中，排名越靠前得分越高；',
          '保存为全量替换，删除行后保存即删除对应题目；',
          '全部题目绑定期望文档后才能发起评估。'
        ]"
        :warn-tips="kbId ? [] : ['当前评测集未绑定知识库，请先在评测集修改中绑定后再选择期望文档。']"
    />
    <template #footer>
      <div class="drawer-footer">
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
        <el-button @click="visible = false">取消</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete } from '@element-plus/icons-vue'
import { queryEvalSetDetailAPI, saveEvalItemsAPI } from '@/api/kb/eval.js'
import { pageDocumentListAPI } from '@/api/dms/document.js'
import FormTip from '@/components/FormTip/index.vue'

const emit = defineEmits(['saved'])

const visible = ref(false)
const loading = ref(false)
const saving = ref(false)
const setId = ref(null)
const setName = ref('')
const kbId = ref(null)
const editRows = ref([])
const docOptions = ref([])

const drawerTitle = computed(() => `题目管理 - ${setName.value}`)

/**
 * 打开题目管理抽屉并加载题目与文档选项
 * @param setRow 评测集行数据
 */
function open(setRow) {
  setId.value = setRow.id
  setName.value = setRow.name
  kbId.value = setRow.kbId
  editRows.value = []
  docOptions.value = []
  visible.value = true
  loadItems()
  if (kbId.value) {
    loadDocOptions()
  }
}

/**
 * 加载评测集题目并转为可编辑行
 */
function loadItems() {
  loading.value = true
  queryEvalSetDetailAPI({ id: setId.value }).then(res => {
    if (res.code !== 200 || !res.data) return
    const items = res.data.items || []
    editRows.value = items.map(item => ({
      question: item.question,
      expectDocIdList: splitDocIds(item.expectDocIds),
    }))
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 加载知识库下的文档选项
 */
function loadDocOptions() {
  pageDocumentListAPI({ page: false, prtId: kbId.value }).then(res => {
    if (res.code === 200 && res.data) {
      docOptions.value = res.data.rows || []
    }
  })
}

/**
 * 期望文档id串转数字数组
 * @param docIds 逗号分隔的文档id串
 * @returns {number[]}
 */
function splitDocIds(docIds) {
  if (!docIds) return []
  return docIds.split(',').filter(id => id).map(id => Number(id))
}

function handleAddRow() {
  editRows.value.push({ question: '', expectDocIdList: [] })
}

/**
 * 删除题目行
 * @param idx 行下标
 */
function handleRemoveRow(idx) {
  editRows.value.splice(idx, 1)
}

/**
 * 全量保存题目
 */
function handleSave() {
  const blankRow = editRows.value.find(row => !row.question || !row.question.trim())
  if (blankRow) {
    ElMessage.warning('请填写每道题的评估问题')
    return
  }
  const items = editRows.value.map(row => ({
    question: row.question.trim(),
    expectDocIds: row.expectDocIdList.join(','),
  }))
  saving.value = true
  saveEvalItemsAPI({ setId: setId.value, items }).then(res => {
    if (res.code !== 200) return
    ElMessage.success('保存成功')
    visible.value = false
    emit('saved')
  }).finally(() => {
    saving.value = false
  })
}

defineExpose({ open })
</script>

<style scoped lang="scss">
.items-toolbar {
  margin-bottom: $spacing-md;
}

.item-row {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  margin-bottom: $spacing-sm;
}

.item-index {
  width: 24px;
  text-align: center;
  font-size: 13px;
  color: $color-text-secondary;
}

.item-question {
  flex: 1;
}

.item-docs {
  width: 320px;
}

.drawer-footer {
  padding: 0 $spacing-md;
}
</style>