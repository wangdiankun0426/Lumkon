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
            ref="filePreviewRef"
            v-else
            class="file-preview"
            @mousemove="handlePreviewMouseMove"
            @mouseleave="handlePreviewMouseLeave"
        >
          <div
              class="file-preview__scale"
              :style="scaleStyle"
          >
            <!--word 文档-->
            <VueOfficeDocx
              v-if="previewType === 'word'"
              :src="fileData"
              class="file-preview__office"
            />
            <!--excel 表格-->
            <VueOfficeExcel
              v-else-if="previewType === 'excel'"
              :src="fileData"
              class="file-preview__office"
            />
            <!--ppt 演示文稿-->
            <VueOfficePptx
              v-else-if="previewType === 'ppt'"
              :src="fileData"
              :options="pptxOptions"
              class="file-preview__office"
            />
            <!--pdf.js 渲染 pdf-->
            <div
                v-else-if="previewType === 'pdf'"
                class="file-preview__pdf"
            >
              <canvas
                v-for="page in pdfPageCount"
                :key="page"
                ref="canvasList"
                class="file-preview__pdf-canvas"
              />
            </div>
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
          <div
              v-show="lensVisible"
              class="file-preview__lens"
              :style="lensStyle"
          >
            <div
                ref="lensContentRef"
                class="file-preview__lens-content"
            />
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onBeforeUnmount, onMounted, nextTick } from 'vue'
import type { CSSProperties } from 'vue'
import { useRoute } from 'vue-router'
import type { LocationQueryValue } from 'vue-router'
import VueOfficeDocx from '@vue-office/docx'
import VueOfficeExcel from '@vue-office/excel'
import VueOfficePptx from '@vue-office/pptx'
import '@vue-office/docx/lib/index.css'
import '@vue-office/excel/lib/index.css'
import * as pdfjsLib from 'pdfjs-dist'
import pdfWorkerUrl from 'pdfjs-dist/build/pdf.worker.min.mjs?url'
import { queryDocumentDetailAPI, downloadDocumentAPI } from '@/api/dms/document'
import { downloadDocumentVersionAPI } from '@/api/dms/documentVersion'
import { queryAttachmentDetailAPI, downloadAttachmentAPI } from '@/api/dms/attachment'
import { isOk } from '@/types/api'
import { getFileType, FILE_TYPE } from '@/utils/documentUtil'

// worker 以静态资源直出，pdf.js 自行按 module worker 加载
pdfjsLib.GlobalWorkerOptions.workerSrc = pdfWorkerUrl

const TYPE_WORD = 'word'
const TYPE_EXCEL = 'excel'
const TYPE_PPT = 'ppt'
const TYPE_PDF = 'pdf'
const TYPE_IMAGE = 'image'
const TYPE_AUDIO = 'audio'
const TYPE_VIDEO = 'video'
const TYPE_MARKDOWN = 'markdown'
const TYPE_UNSUPPORTED = 'unsupported'

// 类别 -> 预览类型
const CATEGORY_PREVIEW_MAP: Record<string, string> = {
  [FILE_TYPE.WORD]: TYPE_WORD,
  [FILE_TYPE.EXCEL]: TYPE_EXCEL,
  [FILE_TYPE.PDF]: TYPE_PDF,
  [FILE_TYPE.PPT]: TYPE_PPT,
  [FILE_TYPE.TXT]: TYPE_MARKDOWN,
  [FILE_TYPE.MARKDOWN]: TYPE_MARKDOWN,
  [FILE_TYPE.IMAGE]: TYPE_IMAGE,
  [FILE_TYPE.VIDEO]: TYPE_VIDEO,
  [FILE_TYPE.AUDIO]: TYPE_AUDIO
}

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
// 嵌入资料库右侧预览区时按逻辑宽度缩放，完整展示文档
const PREVIEW_LOGICAL_WIDTH = 1200
const isEmbed = computed<boolean>(() => route.query.embed === '1')
const zoomScale = ref<number>(1)
const scaleStyle = computed<CSSProperties | undefined>(() => {
  if (!isEmbed.value) {
    return undefined
  }
  return {
    width: `${PREVIEW_LOGICAL_WIDTH}px`,
    height: `${window.innerHeight / zoomScale.value}px`,
    zoom: zoomScale.value
  }
})
// 放大镜镜片尺寸与放大倍数
const LENS_SIZE = 180
const LENS_SCALE = 2
const lensVisible = ref<boolean>(false)
const lensLeft = ref<number>(0)
const lensTop = ref<number>(0)
const lensContentRef = ref<HTMLElement | null>(null)
const lensStyle = computed<CSSProperties>(() => ({
  left: `${lensLeft.value}px`,
  top: `${lensTop.value}px`
}))
let lensClone: HTMLElement | null = null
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
const fileData = ref<ArrayBuffer | undefined>(undefined)
const objectUrl = ref<string>('')
const markdownContent = ref<string>('')
const pdfPageCount = ref<number>(0)
const canvasList = ref<HTMLCanvasElement[]>([])
const filePreviewRef = ref<HTMLElement | null>(null)
const pptxOptions = ref<{ width?: number; height?: number }>({})

const previewType = computed<string>(() => CATEGORY_PREVIEW_MAP[getFileType(documentExt.value)] || TYPE_UNSUPPORTED)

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
 * 用 pdf.js 渲染 PDF：按容器宽度算 scale 适配宽度，用 DPR 提高分辨率避免发虚
 * @param blob 文件流
 */
async function renderPdf(blob: Blob): Promise<void> {
  const arrayBuffer = await blob.arrayBuffer()
  const pdfDoc = await pdfjsLib.getDocument({ data: arrayBuffer }).promise
  // 先关闭 fileLoading，让模板走出 loading 占位符渲染出 canvas 容器
  // 否则 canvas 不存在，canvasList 收集不到，渲染会被全部跳过
  fileLoading.value = false
  pdfPageCount.value = pdfDoc.numPages
  await nextTick()
  const container = document.querySelector('.file-preview__pdf')
  const containerWidth = (container?.clientWidth || 800) - 32
  const dpr = window.devicePixelRatio || 1
  for (let i = 1; i <= pdfDoc.numPages; i++) {
    const page = await pdfDoc.getPage(i)
    const baseViewport = page.getViewport({ scale: 1 })
    const viewport = page.getViewport({ scale: containerWidth / baseViewport.width })
    const canvas = canvasList.value[i - 1]
    if (!canvas) continue
    canvas.width = Math.floor(viewport.width * dpr)
    canvas.height = Math.floor(viewport.height * dpr)
    canvas.style.width = `${Math.floor(viewport.width)}px`
    canvas.style.height = `${Math.floor(viewport.height)}px`
    const context = canvas.getContext('2d')
    if (!context) continue
    const transform = dpr !== 1 ? [dpr, 0, 0, dpr, 0, 0] : undefined
    // pdfjs 6 类型要求 canvas 必填；走 canvasContext 兼容通道时须显式传 null
    await page.render({ canvas: null, canvasContext: context, viewport, transform }).promise
  }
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
  fileData.value = undefined
  revokeObjectUrl()
  markdownContent.value = ''
  pdfPageCount.value = 0
  canvasList.value = []

  if (previewType.value === TYPE_UNSUPPORTED) {
    fileLoading.value = false
    return
  }

  fileLoading.value = true
  try {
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
    if (previewType.value === TYPE_WORD || previewType.value === TYPE_EXCEL || previewType.value === TYPE_PPT) {
      fileData.value = await blob.arrayBuffer()
    } else if (previewType.value === TYPE_PDF) {
      await renderPdf(blob)
    } else if (previewType.value === TYPE_MARKDOWN) {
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

// 确保 PPTX 组件初始化时能读到正确的容器尺寸
/**
 * 鼠标在预览内容上移动时更新放大镜位置与镜内画面
 * @param event 鼠标事件
 */
function handlePreviewMouseMove(event: MouseEvent): void {
  if (!isEmbed.value) {
    return
  }
  const container = event.currentTarget
  if (!(container instanceof HTMLElement)) {
    return
  }
  const layer = container.querySelector('.file-preview__scale')
  if (!(layer instanceof HTMLElement)) {
    return
  }
  if (!buildLensClone(layer)) {
    return
  }
  const layerRect = layer.getBoundingClientRect()
  const logicalX = (event.clientX - layerRect.left) / zoomScale.value
  const logicalY = (event.clientY - layerRect.top) / zoomScale.value
  const maxLeft = window.innerWidth - LENS_SIZE
  const maxTop = window.innerHeight - LENS_SIZE
  lensLeft.value = Math.min(Math.max(event.clientX - LENS_SIZE / 2, 0), maxLeft)
  lensTop.value = Math.min(Math.max(event.clientY - LENS_SIZE / 2, 0), maxTop)
  if (lensContentRef.value) {
    lensContentRef.value.style.transform = `translate(${LENS_SIZE / 2 - logicalX * LENS_SCALE}px, ${LENS_SIZE / 2 - logicalY * LENS_SCALE}px) scale(${LENS_SCALE})`
  }
  lensVisible.value = true
}

/**
 * 鼠标移出预览内容时隐藏放大镜并释放克隆
 */
function handlePreviewMouseLeave(): void {
  lensVisible.value = false
  lensClone = null
  if (lensContentRef.value) {
    lensContentRef.value.innerHTML = ''
  }
}

/**
 * 克隆预览内容作为镜内画面，画布类内容同步拷贝像素
 * @param layer 预览内容层
 * @returns 是否可用
 */
function buildLensClone(layer: HTMLElement): boolean {
  const container = lensContentRef.value
  if (!container) {
    return false
  }
  if (lensClone) {
    return true
  }
  const clone = layer.cloneNode(true) as HTMLElement
  clone.style.removeProperty('zoom')
  clone.querySelectorAll('[id]').forEach(element => element.removeAttribute('id'))
  const sourceCanvases = layer.querySelectorAll('canvas')
  const cloneCanvases = clone.querySelectorAll('canvas')
  sourceCanvases.forEach((sourceCanvas, index) => {
    const cloneCanvas = cloneCanvases[index]
    if (!cloneCanvas) {
      return
    }
    cloneCanvas.width = sourceCanvas.width
    cloneCanvas.height = sourceCanvas.height
    cloneCanvas.getContext('2d')?.drawImage(sourceCanvas, 0, 0)
  })
  container.innerHTML = ''
  container.appendChild(clone)
  lensClone = clone
  return true
}

/**
 * 计算嵌入预览的缩放比例
 */
function updateZoomScale(): void {
  if (!isEmbed.value) {
    zoomScale.value = 1
    return
  }
  zoomScale.value = Math.min(1, window.innerWidth / PREVIEW_LOGICAL_WIDTH) || 1
}

onMounted(() => {
  updateZoomScale()
  nextTick(() => {
    const el = filePreviewRef.value
    if (el) {
      pptxOptions.value = isEmbed.value
          ? { width: PREVIEW_LOGICAL_WIDTH, height: window.innerHeight / zoomScale.value }
          : { width: el.clientWidth, height: el.clientHeight }
    }
  })
  window.addEventListener('resize', updateZoomScale)
})

onBeforeUnmount(() => {
  revokeObjectUrl()
  window.removeEventListener('resize', updateZoomScale)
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

  &__scale {
    width: 100%;
    height: 100%;
  }

  &__lens {
    position: fixed;
    z-index: 20;
    width: 180px;
    height: 180px;
    overflow: hidden;
    pointer-events: none;
    background-color: $bg-card;
    border: 2px solid $color-primary;
    border-radius: 50%;
    box-shadow: $shadow-card;
  }

  &__lens-content {
    position: absolute;
    top: 0;
    left: 0;
    transform-origin: 0 0;
  }

  &__office {
    width: 100%;
    height: 100%;

    :deep(.vue-office-pptx) {
      height: 100%;
      overflow: hidden;
    }
  }

  &__pdf {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: $spacing-md;
    gap: $spacing-md;
  }

  &__pdf-canvas {
    display: block;
    box-shadow: $shadow-card;
    border-radius: $border-radius-sm;
    background-color: $bg-card;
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
