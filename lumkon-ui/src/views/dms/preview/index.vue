<template>
  <div class="document-preview-page">
    <!--预览主体-->
    <div class="document-preview-page__body">
      <!--详情加载中-->
      <div
          v-if="detailLoading"
          class="document-preview-page__placeholder"
      >
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      <!--详情加载失败-->
      <div
          v-else-if="detailError"
          class="document-preview-page__placeholder"
      >
        <el-icon><WarningFilled /></el-icon>
        <span>{{ detailError }}</span>
      </div>
      <template v-else>
        <!--文件加载中-->
        <div
            v-if="fileLoading"
            class="document-preview-page__placeholder"
        >
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载中...</span>
        </div>
        <!--文件加载失败-->
        <div
            v-else-if="fileError"
            class="document-preview-page__placeholder"
        >
          <el-icon><WarningFilled /></el-icon>
          <span>{{ fileError }}</span>
        </div>
        <!--预览主体-->
        <div
            v-else
            class="file-preview"
        >
          <!--office 文档：OnlyOffice 只读预览-->
          <div
              v-if="previewType === 'office'"
              id="dms-onlyoffice-preview"
              class="file-preview__office"
          />
          <!--图片-->
          <img
            v-else-if="previewType === 'image'"
            :src="objectUrl"
            class="file-preview__image"
          />
          <!--音频-->
          <audio
            v-else-if="previewType === 'audio'"
            :src="objectUrl"
            controls
            class="file-preview__audio"
          />
          <!--视频-->
          <video
            v-else-if="previewType === 'video'"
            :src="objectUrl"
            controls
            class="file-preview__video"
          />
          <!--markdown 文件-->
          <v-md-preview
            v-else-if="previewType === 'markdown'"
            :text="markdownContent"
            class="file-preview__markdown"
          />
          <!--不支持的类型-->
          <div
              v-else
              class="document-preview-page__placeholder"
          >
            <el-icon><QuestionFilled /></el-icon>
            <span>该文件类型暂不支持预览</span>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import type { LocationQueryValue } from 'vue-router'
import { queryDocumentDetailAPI, downloadDocumentAPI } from '@/api/dms/document'
import { downloadDocumentVersionAPI } from '@/api/dms/documentVersion'
import { queryAttachmentDetailAPI, downloadAttachmentAPI } from '@/api/dms/attachment'
import { queryOnlyOfficeViewConfigAPI } from '@/api/dms/onlyoffice'
import { isOk } from '@/types/api'
import { getFileType, isOfficePreviewable, FILE_TYPE } from '@/utils/documentUtil'
import { createOnlyOfficeEditor, destroyOnlyOfficeEditor, loadOnlyOfficeApi, type OnlyOfficeDocEditor } from '@/utils/onlyofficeUtil'

const TYPE_OFFICE = 'office'
const TYPE_IMAGE = 'image'
const TYPE_AUDIO = 'audio'
const TYPE_VIDEO = 'video'
const TYPE_MARKDOWN = 'markdown'
const TYPE_UNSUPPORTED = 'unsupported'

/**
 * 路由查询参数解析为数值id，非法值返回 null
 * @param raw 路由查询参数原始值
 * @returns 数值id
 */
function parseRouteId(raw: LocationQueryValue | LocationQueryValue[] | undefined): number | null {
  const text = Array.isArray(raw) ? raw[0] : raw
  if (!text) {
    return null
  }
  const parsed = Number(text)
  return Number.isFinite(parsed) ? parsed : null
}

const route = useRoute()
const documentId = computed<number | null>(() => parseRouteId(route.query.id))
// 版本预览时携带，取流走版本下载接口
const versionId = computed<number | null>(() => parseRouteId(route.query.versionId))
// 按对象ID尾数区分类型：文档为9、附件为7（genObjectId 规则：n*100+typeValue）
const isAttachment = computed<boolean>(() => Number(documentId.value) % 100 === 7)
const documentExt = ref<string>('')
const detailLoading = ref<boolean>(false)
const detailError = ref<string>('')

const fileLoading = ref<boolean>(false)
const fileError = ref<string>('')
const objectUrl = ref<string>('')
const markdownContent = ref<string>('')

// OnlyOffice 编辑器实例
let onlyOfficeEditor: OnlyOfficeDocEditor | null = null

const previewType = computed<string>(() => {
  if (isOfficePreviewable(documentExt.value)) {
    return TYPE_OFFICE
  }
  const category = getFileType(documentExt.value)
  if (category === FILE_TYPE.TXT || category === FILE_TYPE.MARKDOWN) {
    return TYPE_MARKDOWN
  }
  if (category === FILE_TYPE.IMAGE) {
    return TYPE_IMAGE
  }
  if (category === FILE_TYPE.VIDEO) {
    return TYPE_VIDEO
  }
  if (category === FILE_TYPE.AUDIO) {
    return TYPE_AUDIO
  }
  return TYPE_UNSUPPORTED
})

loadDocumentDetail()

/**
 * 加载文档或附件详情，识别扩展名后触发预览
 */
function loadDocumentDetail(): void {
  const id = documentId.value
  if (!id) {
    detailError.value = '文档 ID 不存在'
    return
  }
  detailLoading.value = true
  if (isAttachment.value) {
    queryAttachmentDetailAPI({ id }).then(res => {
      if (!isOk(res) || !res.data) {
        detailError.value = '附件详情获取失败'
        return
      }
      documentExt.value = res.data.ext ?? ''
      loadAndPreview()
    }).finally(() => {
      detailLoading.value = false
    })
    return
  }
  queryDocumentDetailAPI({ id }).then(res => {
    if (!isOk(res) || !res.data) {
      detailError.value = '文档详情获取失败'
      return
    }
    documentExt.value = res.data.ext ?? ''
    loadAndPreview()
  }).finally(() => {
    detailLoading.value = false
  })
}

/**
 * 下载时传后端的 ext
 * @returns 扩展名
 */
function resolveDownloadExt(): string {
  const category = getFileType(documentExt.value)
  if (category === FILE_TYPE.PDF) {
    return 'pdf'
  }
  return (documentExt.value || '').toLowerCase().replace(/^\./, '')
}

/**
 * 释放对象URL
 */
function revokeObjectUrl(): void {
  if (objectUrl.value) {
    URL.revokeObjectURL(objectUrl.value)
    objectUrl.value = ''
  }
}

/**
 * 用 OnlyOffice 渲染只读预览
 */
async function renderOnlyOffice(): Promise<void> {
  const id = documentId.value
  if (id === null) {
    return
  }
  const res = await queryOnlyOfficeViewConfigAPI({
    id,
    versionId: versionId.value ?? undefined,
    source: isAttachment.value ? 'attachment' : 'document'
  })
  // 失败分支需读取 message，不用 isOk 收窄，保留内联判断
  if (!res || res.code !== 200 || !res.data) {
    fileError.value = res?.message || '预览配置获取失败'
    return
  }
  const config = res.data
  await loadOnlyOfficeApi(config.serverUrl)
  // 先关闭 loading，让模板渲染出容器
  fileLoading.value = false
  await nextTick()
  onlyOfficeEditor = createOnlyOfficeEditor('dms-onlyoffice-preview', config)
}

/**
 * 下载文件流并按预览类型分发渲染
 */
async function loadAndPreview(): Promise<void> {
  const id = documentId.value
  if (id === null) {
    return
  }
  fileError.value = ''
  revokeObjectUrl()
  markdownContent.value = ''

  if (previewType.value === TYPE_UNSUPPORTED) {
    fileLoading.value = false
    return
  }

  fileLoading.value = true
  try {
    if (previewType.value === TYPE_OFFICE) {
      await renderOnlyOffice()
      return
    }
    let blob: Blob | undefined
    if (isAttachment.value) {
      blob = await downloadAttachmentAPI({ id })
    } else if (versionId.value) {
      blob = await downloadDocumentVersionAPI({ id: versionId.value, ext: resolveDownloadExt() })
    } else {
      blob = await downloadDocumentAPI({ id, ext: resolveDownloadExt() })
    }
    if (!blob) {
      throw new Error('file stream unavailable')
    }
    if (previewType.value === TYPE_MARKDOWN) {
      markdownContent.value = await blob.text()
    } else {
      objectUrl.value = URL.createObjectURL(blob)
    }
  } catch (e) {
    fileError.value = '文件加载失败'
    console.error('file preview error:', e)
  } finally {
    fileLoading.value = false
  }
}

onBeforeUnmount(() => {
  destroyOnlyOfficeEditor(onlyOfficeEditor)
  onlyOfficeEditor = null
  revokeObjectUrl()
})
</script>

<style scoped lang="scss">
.document-preview-page {
  display: flex;
  flex-direction: column;
  height: 100vh;

  &__body {
    flex: 1;
    overflow: hidden;
  }

  &__placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    height: 100%;
    gap: $spacing-sm;
    color: $color-text-secondary;
    font-size: 14px;

    .el-icon {
      font-size: 32px;
    }
  }
}

.file-preview {
  width: 100%;
  height: 100%;
  overflow: auto;
  background-color: $bg-page;

  &__office {
    width: 100%;
    height: 100%;
  }

  &__image {
    display: block;
    margin: 0 auto;
  }

  &__audio {
    display: block;
    width: 100%;
    max-width: 600px;
    margin: $spacing-lg auto;
  }

  &__video {
    display: block;
    width: 100%;
    max-width: 960px;
    margin: $spacing-lg auto;
  }

  &__markdown {
    width: 100%;
    min-height: 100%;
    padding: $spacing-lg;
    background-color: $bg-card;
    box-sizing: border-box;
  }
}
</style>