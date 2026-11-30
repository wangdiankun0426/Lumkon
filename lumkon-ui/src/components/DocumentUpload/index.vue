<template>
  <el-drawer
    v-model="drawerVisible"
    :title="docId ? '上传新版本' : '上传文档'"
    direction="ltr"
    size="30%"
    :before-close="handleClose"
    :close-on-click-modal="false"
  >
    <el-form :model="form" label-width="auto">
      <el-form-item label="选择文件">
        <el-upload
          class="document-uploader"
          drag
          :show-file-list="false"
          :http-request="handleUploadRequest"
          :before-upload="beforeUploadDocument"
          :disabled="uploading"
        >
          <el-icon class="el-icon--upload"><upload-filled /></el-icon>
          <div class="el-upload__text">
            拖拽文件到此处或<em>点击上传</em>
          </div>
          <template #tip>
            <div class="el-upload__tip">超过 1MB 自动分片上传</div>
          </template>
        </el-upload>
      </el-form-item>

      <el-form-item v-if="uploadProgress.visible" label="上传进度">
        <div class="upload-progress-container">
          <el-progress
            :percentage="uploadProgress.percentage"
            :status="uploadProgress.status"
            :stroke-width="20"
          />
          <div class="progress-info">
            <span>{{ uploadProgress.currentSize }} / {{ uploadProgress.totalSize }}</span>
            <span>{{ uploadProgress.speed }}</span>
          </div>
          <div class="progress-status">{{ uploadProgress.statusText }}</div>
        </div>
      </el-form-item>
    </el-form>
    <form-tip :tips="tipList"/>
    <template #footer>
      <div class="dialog-footer">
        <el-button v-if="canResume" type="warning" @click="handleResume" :disabled="uploading">
          继续上传
        </el-button>
        <el-button @click="handleClose">关闭</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { chunkUploadFile } from '@/utils/chunkUploadUtil'
import FormTip from '@/components/FormTip/index.vue'

/**
 * 上传进度展示模型
 */
interface UploadProgressState {
    /**
     * 是否展示进度区
     */
    visible: boolean;

    /**
     * 百分比 0-100
     */
    percentage: number;

    /**
     * 进度条状态，空串表示进行中
     */
    status: '' | 'success' | 'exception';

    /**
     * 状态文案
     */
    statusText: string;

    /**
     * 已上传大小文本
     */
    currentSize: string;

    /**
     * 文件总大小文本
     */
    totalSize: string;

    /**
     * 速率文本
     */
    speed: string;
}

const props = withDefaults(defineProps<{
  /** 上传抽屉是否可见 */
  modelValue?: boolean;
  /** 运行契约允许 null，等价未传 */
  prtId?: string | number | null;
  /** 运行契约允许 null，等价未传 */
  docId?: string | number | null;
  /** 运行契约允许 null，等价未传，归档为文档时挂到该分类 */
  categoryId?: string | number | null;
  /** 当前目标分类名称，仅用于解释文案展示 */
  categoryName?: string | null;
  /** 新版本文件须一致的扩展名，上传新版本时校验 */
  ext?: string | null;
  /** 抽屉内展示的上传说明文案 */
  tips?: string;
}>(), {
  modelValue: false,
  prtId: undefined,
  docId: undefined,
  categoryId: undefined,
  categoryName: undefined,
  ext: undefined,
  tips: '超过 1MB 自动分片上传；上传成功后将自动触发预览、内容提取、索引、向量化等后续事件，可在"事件"中查看处理进度。'
})

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  success: [];
}>()

const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val)
})

// 上传表单无绑定字段，模型占位供 el-form 使用
const form = reactive<Record<string, unknown>>({});

const uploading = ref<boolean>(false)
const uploadProgress = ref<UploadProgressState>(defaultProgress())
// 断点续传状态
const lastUploadId = ref<string | undefined>(undefined)
const lastFile = ref<File | undefined>(undefined)

// 是否可续传：有保存的 uploadId 且上传失败
const canResume = computed(() => {
  return lastUploadId.value && lastFile.value && uploadProgress.value.status === 'exception'
})

// 解释面板文案，携带目标分类时追加归档去向说明
const tipList = computed<string[]>(() => {
  const tips: string[] = [props.tips]
  if (props.categoryName) {
    tips.push(`本次上传的文档将归档到分类「${props.categoryName}」。`)
  }
  return tips
})

watch(() => props.modelValue, (val: boolean) => {
  if (val) {
    uploadProgress.value = defaultProgress()
    lastUploadId.value = undefined
    lastFile.value = undefined
  }
})

/**
 * 构造默认进度状态
 * @returns 进度状态
 */
function defaultProgress(): UploadProgressState {
  return {
    visible: false,
    percentage: 0,
    status: '',
    statusText: '',
    currentSize: '0 B',
    totalSize: '0 B',
    speed: ''
  }
}

/**
 * 上传前校验
 * @param file 待上传文件
 * @returns 是否继续上传
 */
function beforeUploadDocument(file: UploadRawFile): boolean {
  // 上传新版本时文件格式必须与原文档一致
  if (props.docId && props.ext) {
    const fileExt = file.name.includes('.') ? (file.name.split('.').pop() ?? '').toLowerCase() : ''
    if (fileExt !== props.ext.toLowerCase()) {
      ElMessage.warning(`新版本文件格式必须与原文档一致（.${props.ext}）`)
      return false
    }
  }
  // 清除之前的续传状态
  lastUploadId.value = undefined
  lastFile.value = undefined
  uploadProgress.value = {
    visible: true,
    percentage: 0,
    status: '',
    statusText: '准备上传...',
    currentSize: '0 B',
    totalSize: formatFileSize(file.size),
    speed: ''
  }
  return true
}

/**
 * 执行上传（新上传或续传）
 * @param file 待上传文件
 * @param uploadId 续传会话id（可选）
 */
async function doUpload(file: File, uploadId?: string): Promise<void> {
  uploading.value = true
  lastFile.value = file
  try {
    await chunkUploadFile(file, {
      uploadId,
      prtId: props.prtId ?? undefined,
      docId: props.docId ?? undefined,
      categoryId: props.categoryId ?? undefined,
      onUploadId: (id: string) => {
        lastUploadId.value = id
      },
      onStatus: (statusText: string) => {
        uploadProgress.value.statusText = statusText
      },
      onProgress: (progress) => {
        uploadProgress.value.percentage = progress.percent
        uploadProgress.value.currentSize = formatFileSize(progress.uploadedBytes)
        uploadProgress.value.totalSize = formatFileSize(progress.totalBytes)
        uploadProgress.value.speed = progress.speed
      }
    })
    // 上传成功，清除续传状态
    lastUploadId.value = undefined
    lastFile.value = undefined
    uploadProgress.value.status = 'success'
    uploadProgress.value.percentage = 100
    ElMessage.success(props.docId ? '新版本上传成功' : '文件上传成功')
    emit('success')
    setTimeout(() => {
      uploadProgress.value = defaultProgress()
    }, 1000)
  } catch (err) {
    uploadProgress.value.status = 'exception'
    uploadProgress.value.statusText = '上传失败，可点击"继续上传"重试'
    ElMessage.error('文件上传失败：' + (err instanceof Error ? err.message : String(err)))
  } finally {
    uploading.value = false
  }
}

/**
 * 自定义上传：分片上传（不超过 1MB 直接整包）并归档为文档
 * @param option 上传选项（含 file）
 * @returns 上传任务
 */
function handleUploadRequest(option: UploadRequestOptions): Promise<void> {
  return doUpload(option.file)
}

/**
 * 继续上传：使用保存的 uploadId 续传
 */
function handleResume(): void {
  if (lastUploadId.value && lastFile.value) {
    uploadProgress.value.status = ''
    uploadProgress.value.statusText = '继续上传中...'
    doUpload(lastFile.value, lastUploadId.value)
  }
}

/**
 * 格式化文件大小
 * @param bytes 字节数
 * @returns 格式化大小
 */
function formatFileSize(bytes: number): string {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + (sizes[i] ?? '')
}

/**
 * 关闭抽屉
 */
function handleClose(): void {
  uploadProgress.value = defaultProgress()
  lastUploadId.value = undefined
  lastFile.value = undefined
  drawerVisible.value = false
}
</script>

<style scoped lang="scss">
.document-uploader :deep(.el-upload) {
  border: 2px dashed $el-border-color;
  border-radius: 8px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: $el-transition-duration-fast;
  width: 100%;
  padding: 40px 20px;
}
.document-uploader :deep(.el-upload:hover) {
  border-color: $el-color-primary;
  background-color: $el-color-primary-light-9;
}
.document-uploader :deep(.el-upload.is-dragover) {
  border-color: $el-color-primary;
  background-color: $el-color-primary-light-8;
}
.el-icon--upload {
  font-size: 48px;
  color: $el-color-primary;
  margin-bottom: 16px;
}
.el-upload__text {
  color: $el-text-color-regular;
  font-size: 14px;
}
.el-upload__text em {
  color: $el-color-primary;
  font-style: normal;
  font-weight: 400;
}
.upload-progress-container {
  width: 100%;
  padding: 10px 0;
}
.progress-info {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
  color: $el-text-color-secondary;
}
.progress-status {
  margin-top: 8px;
  font-size: 12px;
  color: $el-text-color-secondary;
}
</style>
