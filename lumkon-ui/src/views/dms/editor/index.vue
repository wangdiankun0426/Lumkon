<template>
  <div class="document-editor-page">
    <!--编辑主体-->
    <div class="document-editor-page__body">
      <!--加载中-->
      <div
          v-if="loading"
          class="document-editor-page__placeholder"
      >
        <el-icon class="is-loading"><Loading /></el-icon>
        <span>加载中...</span>
      </div>
      <!--加载失败-->
      <div
          v-else-if="loadError"
          class="document-editor-page__placeholder"
      >
        <el-icon><WarningFilled /></el-icon>
        <span>{{ loadError }}</span>
      </div>
      <!--markdown 编辑器-->
      <v-md-editor
        v-else-if="editMode === 'markdown'"
        v-model="content"
        height="100%"
        class="document-editor-page__editor"
        @save="handleSave"
      />
      <!--office 文档：OnlyOffice 编辑器-->
      <div
          v-else-if="editMode === 'onlyoffice'"
          class="document-editor-page__onlyoffice"
      >
        <div
            id="onlyoffice-editor"
            class="document-editor-page__onlyoffice-container"
        ></div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onBeforeUnmount, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, WarningFilled } from '@element-plus/icons-vue'
import { queryDocumentDetailAPI, downloadDocumentAPI } from '@/api/dms/document'
import { queryOnlyOfficeEditConfigAPI } from '@/api/dms/onlyoffice'
import { isOk } from '@/types/api'
import { chunkUploadFile } from '@/utils/chunkUploadUtil'
import { getFileType, isOfficeEditable, FILE_TYPE } from '@/utils/documentUtil'
import { createOnlyOfficeEditor, destroyOnlyOfficeEditor, loadOnlyOfficeApi, type OnlyOfficeDocEditor } from '@/utils/onlyofficeUtil'

const route = useRoute()
// 文档id，路由查询参数解析为数值，非法值置 null
const documentId = computed<number | null>(() => {
  const raw = route.query.id
  const text = Array.isArray(raw) ? raw[0] : raw
  if (!text) {
    return null
  }
  const parsed = Number(text)
  return Number.isFinite(parsed) ? parsed : null
})

const documentName = ref<string>('')
const documentExt = ref<string>('')
const loading = ref<boolean>(false)
const loadError = ref<string>('')
const content = ref<string>('')
const saving = ref<boolean>(false)
// 编辑模式：markdown / onlyoffice
const editMode = ref<'' | 'markdown' | 'onlyoffice'>('')

// OnlyOffice 编辑器实例
let onlyOfficeEditor: OnlyOfficeDocEditor | null = null

loadDocument()

/**
 * 加载文档详情，按类型分流编辑模式
 */
function loadDocument(): void {
  const id = documentId.value
  if (!id) {
    loadError.value = '文档 ID 不存在'
    return
  }
  loading.value = true
  queryDocumentDetailAPI({ id }).then(res => {
    if (!isOk(res) || !res.data) {
      loadError.value = '文档详情获取失败'
      return
    }
    documentName.value = res.data.name ?? ''
    documentExt.value = res.data.ext ?? ''
    const category = getFileType(documentExt.value)
    if (category === FILE_TYPE.MARKDOWN || category === FILE_TYPE.TXT) {
      editMode.value = 'markdown'
      loadContent()
      return
    }
    if (isOfficeEditable(documentExt.value)) {
      editMode.value = 'onlyoffice'
      renderOnlyOffice()
      return
    }
    loadError.value = '该文件类型暂不支持在线编辑'
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 用 OnlyOffice 渲染 office 编辑器
 */
async function renderOnlyOffice(): Promise<void> {
  const id = documentId.value
  if (id === null) {
    loadError.value = '文档 ID 不存在'
    return
  }
  try {
    const res = await queryOnlyOfficeEditConfigAPI({ id })
    // 失败分支需读取 message，不用 isOk 收窄，保留内联判断
    if (!res || res.code !== 200 || !res.data) {
      loadError.value = res?.message || '编辑配置获取失败'
      return
    }
    const config = res.data
    await loadOnlyOfficeApi(config.serverUrl)
    // 先关闭 loading，让模板渲染出容器
    loading.value = false
    await nextTick()
    onlyOfficeEditor = createOnlyOfficeEditor('onlyoffice-editor', config)
  } catch (e) {
    loadError.value = '编辑器加载失败'
  }
}

/**
 * 加载文档内容
 */
async function loadContent(): Promise<void> {
  const id = documentId.value
  if (id === null) {
    loadError.value = '文档 ID 不存在'
    return
  }
  loading.value = true
  try {
    const blob = await downloadDocumentAPI({ id, ext: documentExt.value })
    content.value = blob ? await blob.text() : ''
  } catch (e) {
    loadError.value = '文档内容加载失败'
  } finally {
    loading.value = false
  }
}

/**
 * 保存文档内容，构造文件走上传新版本链路
 */
async function handleSave(): Promise<void> {
  const id = documentId.value
  if (!content.value || !content.value.trim()) {
    ElMessage.warning('文档内容不能为空')
    return
  }
  saving.value = true
  try {
    const file = new File([content.value], documentName.value, { type: 'text/markdown' })
    await chunkUploadFile(file, { docId: id ?? undefined })
    ElMessage.success('保存成功，已生成新版本')
  } catch (err) {
    const detail = err instanceof Error ? err.message : ''
    ElMessage.error('保存失败：' + (detail || '未知错误'))
  } finally {
    saving.value = false
  }
}

onBeforeUnmount(() => {
  destroyOnlyOfficeEditor(onlyOfficeEditor)
  onlyOfficeEditor = null
})
</script>

<style scoped lang="scss">
.document-editor-page {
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

  &__editor {
    width: 100%;
    height: 100%;
  }

  &__onlyoffice {
    width: 100%;
    height: 100%;
  }

  &__onlyoffice-container {
    width: 100%;
    height: 100%;
  }
}
</style>
