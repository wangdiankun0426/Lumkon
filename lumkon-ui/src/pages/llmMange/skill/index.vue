<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="skill-header">
      <div class="skill-header-left">
        <div class="skill-header-title">
          技能库
        </div>
        <div class="skill-header-subtitle">管理沉淀的技能，智能体命中技能时将按其指令执行</div>
      </div>
      <div class="skill-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索技能名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['llm:skill:create']"
            type="primary"
            @click="handleOpenCreateForm"
        ><el-icon><Plus /></el-icon>新增技能
        </el-button>
      </div>
    </div>

    <!-- 技能卡片网格 -->
    <div
        class="skill-grid info-card-grid"
        v-if="skills.length"
    >
      <info-card
          v-for="skill in skills"
          :key="skill.id"
          :icon="Skill"
          :title="skill.name"
          :description="skill.description"
          :disabled="skill.status !== 1"
          :actions="cardActions(skill)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的技能' : '暂无技能'"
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

    <!-- 新增 / 修改 技能表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="70%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="form"
          label-width="auto"
          :rules="formRules"
          ref="formRef"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="form.name"
              placeholder="请输入技能名称，如：SQL编写规范"
              maxlength="100"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="描述"
            prop="description"
        >
          <el-input
              v-model="form.description"
              placeholder="请输入一句话描述，用于装配目录供模型判断是否命中该技能"
              type="textarea"
              :rows="3"
              maxlength="255"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="技能文件"
            prop="content"
        >
          <div class="skill-file-layout">
            <div class="skill-file-panel">
              <div
                  class="skill-file-item"
                  :class="{ active: activeFile === MAIN_FILE }"
                  @click="handleSwitchFile(MAIN_FILE)"
              >
                <span class="skill-file-name">SKILL.md</span>
                <span class="skill-file-tag">主文件</span>
              </div>
              <div
                  v-for="file in form.files"
                  :key="file.filePath"
                  class="skill-file-item"
                  :class="{ active: activeFile === file.filePath }"
                  @click="handleSwitchFile(file.filePath)"
              >
                <span
                    class="skill-file-name"
                    :title="file.description"
                >{{ file.filePath }}</span>
                <el-icon
                    class="skill-file-delete"
                    @click.stop="handleRemoveFile(file.filePath)"
                ><Close /></el-icon>
              </div>
              <div
                  class="skill-file-add"
                  @click="handleOpenFileDialog"
              >
                <el-icon><Plus /></el-icon>添加文件
              </div>
            </div>
            <v-md-editor
                v-model="editorContent"
                class="skill-file-editor"
                height="500px"
            />
          </div>
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '名称为必填项且全局唯一，是模型调用读取技能时的定位依据；',
            '描述建议写清该技能的适用场景与触发条件，将注入智能体装配目录用于命中判断；',
            'SKILL.md 为主文件，只写精简的执行骨架与何时读取哪个子文件的指引，细节内容拆到子文件中；',
            '子文件可放 references/ 参考文档、scripts/ 脚本等，其用途描述会注入资源清单，模型按需读取全文；',
            '脚本类文件仅作为模型的参考资源，不会在服务端真正执行；',
            '停用的技能不会被智能体装配目录收录。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitForm"
          >保存</el-button>
          <el-button @click="handleCloseForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 添加技能文件抽屉 -->
    <el-drawer
        v-model="fileDialogVisible"
        title="添加技能文件"
        direction="ltr"
        size="480px"
        append-to-body
        :close-on-click-modal="false"
    >
      <el-form
          :model="fileForm"
          label-width="auto"
          :rules="fileFormRules"
          ref="fileFormRef"
      >
        <el-form-item
            label="文件路径"
            prop="filePath"
        >
          <el-input
              v-model="fileForm.filePath"
              placeholder="如 references/api.md、scripts/query.sql"
              maxlength="255"
          />
        </el-form-item>
        <el-form-item
            label="用途描述"
            prop="description"
        >
          <el-input
              v-model="fileForm.description"
              placeholder="说明该文件的用途，供模型判断何时读取"
              type="textarea"
              :rows="2"
              maxlength="255"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
            type="primary"
            @click="handleConfirmAddFile"
        >确定</el-button>
        <el-button @click="fileDialogVisible = false">取消</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageSkillListAPI,
  querySkillDetailAPI,
  createSkillAPI,
  updateSkillAPI,
  deleteSkillAPI,
  type SkillQuery,
  type SkillRow,
  type SkillSaveParams
} from '@/api/llm/skill'
import { isOk } from '@/types/api'
import { Search, Plus, Close } from '@element-plus/icons-vue'
import Skill from "@/assets/icons/skill.vue";
import InfoCard from '@/components/InfoCard/index.vue'
import FormTip from '@/components/FormTip/index.vue'

interface SkillFileEdit {
  /**
   * 文件虚拟路径
   */
  filePath: string;

  /**
   * 文件用途描述
   */
  description?: string;

  /**
   * 文件内容
   */
  content?: string;

  /**
   * 排序
   */
  sort?: number;
}

interface SkillForm {
  /**
   * 技能id，修改时有值
   */
  id?: number;

  /**
   * 名称
   */
  name?: string;

  /**
   * 一句话描述
   */
  description?: string;

  /**
   * 主文件内容
   */
  content?: string;

  /**
   * 状态，1启用 -1停用
   */
  status: number;

  /**
   * 技能文件列表
   */
  files: SkillFileEdit[];
}

interface FileForm {
  /**
   * 文件路径
   */
  filePath?: string;

  /**
   * 用途描述
   */
  description?: string;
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
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

const skills = ref<SkillRow[]>([])
const total = ref<number>(0)
const pageSizes = [15, 30, 50]
const keyword = ref<string>('')
// 分页查询条件
const query = ref<SkillQuery>({
  pageNo: 1,
  pageSize: 15,
})

// 新增 / 修改 表单
const formVisible = ref<boolean>(false)
const formTitle = ref<string>('')
const formRef = ref<FormInstance | null>(null)
const form = ref<SkillForm>({
  id: undefined,
  name: undefined,
  description: undefined,
  content: undefined,
  status: 1,
  files: [],
})
const formRules: FormRules<SkillForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入技能名称' }],
  description: [{ required: true, trigger: 'blur', message: '请输入技能描述' }],
  content: [{ required: true, trigger: 'blur', message: '请输入主文件内容' }],
}

// 主文件在文件列表面板中的固定标识
const MAIN_FILE = 'SKILL.md'
const activeFile = ref<string>(MAIN_FILE)
// 编辑器内容需随当前选中文件读写，v-model 无法直接绑到动态目标
const editorContent = computed<string>({
  get() {
    if (activeFile.value === MAIN_FILE) {
      return form.value.content ?? ''
    }
    const file = form.value.files.find(f => f.filePath === activeFile.value)
    return file ? (file.content ?? '') : ''
  },
  set(val: string) {
    if (activeFile.value === MAIN_FILE) {
      form.value.content = val
      return
    }
    const file = form.value.files.find(f => f.filePath === activeFile.value)
    if (file) {
      file.content = val
    }
  }
})

// 添加技能文件弹窗
const fileDialogVisible = ref<boolean>(false)
const fileFormRef = ref<FormInstance | null>(null)
const fileForm = ref<FileForm>({
  filePath: undefined,
  description: undefined,
})
const fileFormRules: FormRules<FileForm> = {
  filePath: [{ required: true, trigger: 'blur', message: '请输入文件路径' }],
  description: [{ required: true, trigger: 'blur', message: '请输入用途描述' }],
}

let searchTimer: ReturnType<typeof setTimeout> | null = null

onMounted(() => {
  loadSkills()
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
    loadSkills()
  }, 300)
})

/**
 * 分页查询技能列表，携带名称关键字
 */
function loadSkills(): void {
  const params: SkillQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }
  if (keyword.value) {
    params.name = keyword.value
  }
  pageSkillListAPI(params).then(res => {
    if (!isOk(res) || !res.data.rows) return
    skills.value = res.data.rows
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
  loadSkills()
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadSkills()
}

/**
 * 卡片底部工具栏按钮
 * @param skill 技能行数据
 */
function cardActions(skill: SkillRow): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['llm:skill:update'], onClick: () => handleOpenUpdateForm(skill) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['llm:skill:delete'], onClick: () => handleDelete(skill) }
  ]
}

/**
 * 重置表单为默认值
 */
function resetForm() {
  form.value.id = undefined
  form.value.name = undefined
  form.value.description = undefined
  form.value.content = undefined
  form.value.status = 1
  form.value.files = []
  activeFile.value = MAIN_FILE
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm(): void {
  resetForm()
  formTitle.value = '新增技能'
  formVisible.value = true
}

/**
 * 打开修改表单（拉取技能全文回填）
 * @param skill 技能行数据
 */
function handleOpenUpdateForm(skill: SkillRow): void {
  querySkillDetailAPI({ id: skill.id }).then(res => {
    if (!isOk(res) || !res.data) return
    form.value.id = res.data.id
    form.value.name = res.data.name
    form.value.description = res.data.description
    form.value.content = res.data.content
    form.value.status = res.data.status ?? 1
    form.value.files = (res.data.files || []).map(file => ({
      filePath: file.filePath ?? '',
      description: file.description,
      content: file.content,
      sort: file.sort,
    }))
    activeFile.value = MAIN_FILE
    formTitle.value = '修改技能'
    formVisible.value = true
  })
}

/**
 * 关闭表单
 */
function handleCloseForm(): void {
  resetForm()
  formTitle.value = ''
  formVisible.value = false
}

/**
 * 切换当前编辑的文件
 * @param filePath 文件标识
 */
function handleSwitchFile(filePath: string): void {
  activeFile.value = filePath
}

/**
 * 打开添加文件弹窗
 */
function handleOpenFileDialog(): void {
  fileForm.value.filePath = undefined
  fileForm.value.description = undefined
  fileDialogVisible.value = true
}

/**
 * 确认添加技能文件，加入文件列表并切换为当前编辑文件
 */
function handleConfirmAddFile(): void {
  fileFormRef.value?.validate(valid => {
    if (!valid) return
    const filePath = (fileForm.value.filePath ?? '').trim()
    if (filePath === MAIN_FILE) {
      ElMessage.warning('SKILL.md 为主文件，请直接在文件列表中编辑')
      return
    }
    if (form.value.files.some(f => f.filePath === filePath)) {
      ElMessage.warning('文件路径已存在')
      return
    }
    form.value.files.push({
      filePath,
      description: (fileForm.value.description ?? '').trim(),
      content: '',
      sort: form.value.files.length + 1,
    })
    activeFile.value = filePath
    fileDialogVisible.value = false
  })
}

/**
 * 删除技能文件
 * @param filePath 文件路径
 */
function handleRemoveFile(filePath: string): void {
  ElMessageBox.confirm('是否确定删除该文件?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    form.value.files = form.value.files.filter(f => f.filePath !== filePath)
    if (activeFile.value === filePath) {
      activeFile.value = MAIN_FILE
    }
  }).catch(() => {})
}

/**
 * 提交表单（新增 / 修改），技能文件序列化为JSON随表单提交
 */
function handleSubmitForm(): void {
  formRef.value?.validate(valid => {
    if (!valid) return
    const emptyFile = form.value.files.find(f => !f.content || !f.content.trim())
    if (emptyFile) {
      ElMessage.warning(`文件 ${emptyFile.filePath} 内容为空`)
      activeFile.value = emptyFile.filePath
      return
    }
    const data: SkillSaveParams = {
      id: form.value.id,
      name: form.value.name,
      description: form.value.description,
      content: form.value.content,
      status: form.value.status,
      files: form.value.files.length ? JSON.stringify(form.value.files) : undefined,
    }
    if (!data.id) {
      createSkillAPI(data).then(res => {
        if (!isOk(res)) return
        ElMessage.success('技能创建成功')
        handleCloseForm()
        loadSkills()
      })
    } else {
      updateSkillAPI(data).then(res => {
        if (!isOk(res)) return
        ElMessage.success('技能修改成功')
        handleCloseForm()
        loadSkills()
      })
    }
  })
}

/**
 * 删除技能
 * @param skill 技能行数据
 */
function handleDelete(skill: SkillRow): void {
  ElMessageBox.confirm('是否确定删除此条技能?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteSkillAPI({ id: skill.id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('删除技能成功')
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (skills.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1
      }
      loadSkills()
    })
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.skill-header {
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

.skill-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.skill-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.skill-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.skill-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.skill-grid {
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

.skill-file-layout {
  display: flex;
  gap: $spacing-md;
  width: 100%;
}

.skill-file-panel {
  width: 200px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  overflow-y: auto;
  padding: $spacing-sm;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.skill-file-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-xs;
  padding: $spacing-xs $spacing-sm;
  border-radius: $border-radius-sm;
  font-size: 13px;
  color: $color-text-primary;
  cursor: pointer;
  transition: $transition-normal;

  &:hover {
    background-color: $color-primary-light;
  }

  &.active {
    background-color: $color-primary-light;
    color: $color-primary;
    font-weight: 600;
  }
}

.skill-file-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.skill-file-tag {
  flex-shrink: 0;
  font-size: 12px;
  color: $color-text-placeholder;
}

.skill-file-delete {
  flex-shrink: 0;
  color: $color-text-placeholder;

  &:hover {
    color: $color-primary;
  }
}

.skill-file-add {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $spacing-xs;
  padding: $spacing-xs $spacing-sm;
  border: 1px dashed $el-border-color-darker;
  border-radius: $border-radius-sm;
  font-size: 13px;
  color: $color-text-secondary;
  cursor: pointer;
  transition: $transition-normal;

  &:hover {
    color: $color-primary;
    border-color: $color-primary;
  }
}

.skill-file-editor {
  flex: 1;
  min-width: 0;
}
</style>
