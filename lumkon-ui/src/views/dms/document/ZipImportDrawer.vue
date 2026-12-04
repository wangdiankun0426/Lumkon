<template>
  <el-drawer
      v-model="drawerVisible"
      title="zip整包导入"
      direction="ltr"
      size="30%"
      :before-close="handleClose"
      :close-on-click-modal="false"
  >
    <el-form label-width="auto">
      <el-form-item label="选择压缩包">
        <el-upload
            ref="uploadRef"
            drag
            accept=".zip"
            :limit="1"
            :auto-upload="false"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :file-list="fileList"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">
            拖拽 zip 压缩包到此处或<em>点击选择</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">按压缩包内文件夹层级自动创建分类，根下文件归入未分类</div>
          </template>
        </el-upload>
      </el-form-item>
      <el-form-item
          v-if="importing"
          label="导入状态"
      >
        <el-text>正在解析压缩包并建档，请勿关闭抽屉…</el-text>
      </el-form-item>
    </el-form>

    <div
        v-if="result"
        class="kd-zip-result"
    >
      <div class="kd-zip-result-summary">
        <span>成功导入 <b>{{ result.createdCount ?? 0 }}</b> 个文档</span>
        <span>新建 <b>{{ result.createdCategoryCount ?? 0 }}</b> 个分类</span>
      </div>
      <div
          v-if="result.skippedFiles && result.skippedFiles.length > 0"
          class="kd-zip-result-list"
      >
        <div class="kd-zip-result-list-title">已跳过（后缀不支持）：</div>
        <div
            v-for="item in result.skippedFiles"
            :key="item"
            class="kd-zip-result-item"
        >{{ item }}</div>
      </div>
      <div
          v-if="result.failedFiles && result.failedFiles.length > 0"
          class="kd-zip-result-list"
      >
        <div class="kd-zip-result-list-title">导入失败：</div>
        <div
            v-for="item in result.failedFiles"
            :key="item"
            class="kd-zip-result-item"
        >{{ item }}</div>
      </div>
    </div>

    <form-tip
        :tips="[
          '仅支持 zip 格式，文件夹层级即分类层级；',
          '支持建档的后缀：pdf、doc、docx、ppt、pptx、xls、xlsx、txt、md、jpg、jpeg、png、yml、sql，其余后缀自动跳过；',
          '压缩包内隐藏文件与系统产物（如 .DS_Store、__MACOSX）不会导入。'
        ]"
    />
    <template #footer>
      <div class="drawer-footer">
        <el-button
            type="primary"
            :loading="importing"
            :disabled="selectedFile === null"
            @click="handleImport"
        >开始导入</el-button>
        <el-button @click="handleClose">关闭</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadFile, UploadInstance, UploadRawFile } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { importZipAPI, type ZipImportResult } from '@/api/dms/dms'
import { isOk } from '@/types/api'
import FormTip from '@/components/FormTip/index.vue'

const props = defineProps<{
  /** 抽屉是否可见 */
  modelValue: boolean;
  /** 归档目标父id */
  prtId: number;
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  success: [];
}>()

const uploadRef = ref<UploadInstance | null>(null)
const fileList = ref<UploadFile[]>([])
const selectedFile = ref<UploadRawFile | null>(null)
const importing = ref<boolean>(false)
const result = ref<ZipImportResult | null>(null)

const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val)
})

/**
 * 记录待导入文件，超限即时提示
 * @param file 选中的文件
 */
function handleFileChange(file: UploadFile): void {
  if (!file.raw) return
  selectedFile.value = file.raw
  result.value = null
}

/**
 * 移除已选文件
 */
function handleFileRemove(): void {
  selectedFile.value = null
  fileList.value = []
}

/**
 * 提交 zip 导入，成功后回报结果并通知父页刷新
 */
function handleImport(): void {
  const file = selectedFile.value
  if (!file) {
    ElMessage.warning('请先选择 zip 压缩包')
    return
  }
  importing.value = true
  importZipAPI(file, props.prtId).then(res => {
    if (!isOk(res) || !res.data) return
    result.value = res.data
    ElMessage.success(`导入完成，成功 ${res.data.createdCount ?? 0} 个文档`)
    emit('success')
  }).finally(() => {
    importing.value = false
  })
}

/**
 * 关闭抽屉并重置选择状态
 */
function handleClose(): void {
  selectedFile.value = null
  fileList.value = []
  result.value = null
  importing.value = false
  uploadRef.value?.clearFiles()
  drawerVisible.value = false
}
</script>

<style scoped lang="scss">
.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

.kd-zip-result {
  padding: $spacing-sm $spacing-md;
  margin-bottom: $spacing-sm;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  background-color: $bg-card;
}

.kd-zip-result-summary {
  display: flex;
  gap: $spacing-lg;
  font-size: 13px;
  color: $color-text-primary;
}

.kd-zip-result-list {
  margin-top: $spacing-sm;
}

.kd-zip-result-list-title {
  font-size: 12px;
  color: $color-text-secondary;
  margin-bottom: $spacing-xs;
}

.kd-zip-result-item {
  font-size: 12px;
  color: $color-text-secondary;
  line-height: 20px;
  word-break: break-all;
}
</style>
