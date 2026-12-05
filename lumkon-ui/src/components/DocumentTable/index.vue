<template>
  <div class="document-table">
    <el-table
        :height="tableHeight"
        :data="documentList"
        :header-cell-style="sortable ? handleHeaderCellClass : undefined"
        @row-click="handleRowClick"
        @row-contextmenu="handleRowContextmenu"
        @sort-change="handleSortChange"
    >
      <el-table-column
          prop="name"
          label="名称"
          min-width="400px"
          align="left"
      >
        <template #header>
          <div class="name-header">
            <span>名称</span>
            <template v-if="showNameSearch">
              <el-input
                  v-if="nameSearchVisible"
                  :ref="setNameSearchInputRef"
                  v-model="documentQuery.name"
                  class="header-search"
                  size="small"
                  clearable
                  placeholder="检索名称"
                  :prefix-icon="Search"
                  @clear="handleSearchDocument"
                  @keyup.enter="handleSearchDocument"
                  @keyup.esc="toggleNameSearch"
                  @blur="handleNameSearchBlur"
              />
              <el-button
                  v-else
                  class="name-search-toggle"
                  type="info"
                  link
                  :icon="Search"
                  title="名称检索"
                  @click.stop="toggleNameSearch"
              />
            </template>
          </div>
        </template>
        <template #default="scope">
          <div
              v-if="renamingDocId === scope.row.id"
              class="document-name-edit"
              @click.stop
          >
            <DocumentIcon :ext="scope.row.ext" />
            <el-input
                :ref="setRenameInputRef"
                v-model="renamingName"
                placeholder="请输入名称"
                @keyup.enter="handleConfirmRename"
                @keyup.esc="handleCancelRename"
            >
              <template
                  v-if="renamingExt"
                  #append
              >.{{ renamingExt }}</template>
            </el-input>
            <el-button
                class="rename-action"
                type="success"
                :icon="Check"
                circle
                title="保存"
                @click="handleConfirmRename"
            />
            <el-button
                class="rename-action"
                type="danger"
                :icon="Close"
                circle
                title="取消"
                @click="handleCancelRename"
            />
          </div>
          <div
              v-else
              class="document-name-cell"
          >
            <DocumentIcon :ext="scope.row.ext" />
            <el-link
                class="document-name-link"
                underline="never"
                :title="scope.row.name"
                @click.stop="handlePreviewDocument(scope.row)"
            >
              {{ scope.row.name }}
            </el-link>
            <el-tag
                class="document-version-tag"
                size="small"
                type="info"
            >V{{ scope.row.versionNo }}</el-tag>
          </div>
        </template>
      </el-table-column>
      <el-table-column
          label=""
          :width="actionColumnWidth"
          align="center"
      >
        <template #default="scope">
          <div class="row-actions">
            <el-button
                v-if="showFollow && hasPermi('dms:document:query')"
                :type="scope.row.follow ? 'warning' : 'info'"
                text
                @click="handleToggleFollow(scope.row)"
            >
              <el-icon><StarFilled v-if="scope.row.follow" /><Star v-else /></el-icon>
              <span style="font-size: 12px; font-weight: 400">{{ scope.row.follow ? '取消关注' : '关注' }}</span>
            </el-button>
            <el-button
                v-if="showGraphAction"
                type="primary"
                text
                @click="handleOpenGraphDetail(scope.row.id)"
            >
              <el-icon><Connection /></el-icon>
              <span style="font-size: 12px; font-weight: 400">图谱</span>
            </el-button>
            <el-button
                v-if="hasPermi('dms:upload:create')"
                type="primary"
                text
                @click="handleUploadNewVersion(scope.row)"
            >
              <el-icon><Upload /></el-icon>
              <span style="font-size: 12px; font-weight: 400">签入</span>
            </el-button>
            <el-button
                v-if="isEditableDocument(scope.row) && hasPermi('dms:document:update')"
                type="warning"
                text
                @click="handleEditDocument(scope.row)"
            >
              <el-icon><EditPen /></el-icon>
              <span style="font-size: 12px; font-weight: 400">编辑</span>
            </el-button>
            <el-button
                v-if="hasPermi('dms:document:delete')"
                type="danger"
                text
                @click="handleDeleteDocument(scope.row.id)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 400">删除</span>
            </el-button>
          </div>
        </template>
      </el-table-column>
      <el-table-column
          :prop="sortable ? 'size' : 'sizeStr'"
          label="大小"
          :sortable="sortable ? 'custom' : false"
          align="center"
      >
        <template #default="scope">{{ scope.row.sizeStr }}</template>
      </el-table-column>
      <el-table-column
          prop="ownerName"
          label="所有者"
          width="160"
          align="center"
      />
      <el-table-column
          prop="createdDt"
          label="上传时间"
          width="160"
          align="center"
      />
    </el-table>
    <div>
      <el-pagination
          :current-page="documentQuery.pageNo"
          :page-size="documentQuery.pageSize"
          :page-sizes="pageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handlePageChangeSize"
          @current-change="handlePageChangeNo"
      />
    </div>

    <!-- 行右键菜单：低频入口（事件/版本/分块/元数据） -->
    <Teleport to="body">
      <div
          v-if="contextMenuVisible && contextMenuItems.length > 0"
          class="row-context-menu"
          :style="{ left: `${contextMenuX}px`, top: `${contextMenuY}px` }"
      >
        <div
            v-for="item in contextMenuItems"
            :key="item.action"
            class="context-menu-item"
            @click="handleContextMenuAction(item.action)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </div>
      </div>
    </Teleport>

    <!-- 文件上传 -->
    <document-upload
        v-model="uploadDocumentFormVisible"
        :prt-id="prtId"
        :doc-id="uploadDocId"
        :ext="uploadDocExt"
        :category-id="uploadCategoryId"
        :category-name="uploadCategoryName"
        @success="handleUploadChanged"
    />

    <!-- 压缩包导入 -->
    <zip-import-drawer
        v-model="zipImportVisible"
        :prt-id="props.baseId ?? 0"
        @success="handleUploadChanged"
    />

    <!-- 文件事件详情 -->
    <document-event
        v-model="documentEventVisible"
        :doc-id="documentEventDocId"
    />

    <!-- 文档版本管理 -->
    <document-version
        v-model="documentVersionVisible"
        :doc-id="documentVersionDocId"
        @success="handleGetDocumentList"
    />

    <!-- 元数据表单列表 -->
    <el-drawer
        v-model="metadataVisible"
        title="元数据表单列表"
        direction="ltr"
        size="24%"
        :close-on-click-modal="false"
    >
      <div class="metadata-list">
        <div
            v-for="item in metadataList"
            :key="item.id"
            class="metadata-item"
            @click="handleOpenMetadataForm(item)"
        >
          <el-icon class="metadata-item-icon"><Tickets /></el-icon>
          <span class="metadata-item-name">{{ item.name }}</span>
        </div>
      </div>
      <div>
        <el-pagination
            size="small"
            :current-page="metadataQuery.pageNo"
            :page-size="metadataQuery.pageSize"
            :page-sizes="pageMetadataSizes"
            :background="true"
            layout="total, sizes, prev, pager, next"
            :total="metadataTotal"
            @size-change="handleMetadataPageChangeSize"
            @current-change="handleMetadataPageChangeNo"
        />
      </div>
    </el-drawer>

    <!-- 元数据表单 -->
    <el-drawer
        v-model="metadataFormVisible"
        title="元数据表单"
        direction="ltr"
        size="40%"
        :close-on-click-modal="false"
        @close="handleCloseMetadataForm"
    >
      <form-view
          :form="formJson"
          v-if="metadataFormVisible"
      />
      <template #footer>
        <div class="dialog-footer">
          <el-button
              type="primary"
              @click="handleSubmitMetadataForm"
          >保存</el-button>
          <el-button @click="handleCloseMetadataForm">取消</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, markRaw, nextTick, ref, watch, onMounted, onBeforeUnmount } from 'vue'
import type { CSSProperties, Component, ComponentPublicInstance } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { InputInstance } from 'element-plus'
import {
  pageDocumentListAPI, updateDocumentAPI, deleteDocumentAPI,
  followDocumentAPI, unfollowDocumentAPI,
  type DocumentQuery, type DocumentResult, type DocumentSaveParams
} from '@/api/dms/document'
import { checkPermi } from '@/utils/permissionUtil'
import ZipImportDrawer from '@/views/dms/document/ZipImportDrawer.vue'
import FormView from '@/components/FormView/index.vue'
import { collectFormValues, validateFormValues, type FormSchema } from '@/views/formDesigner/formSchema'
import DocumentIcon from '@/components/DocumentIcon/index.vue'
import DocumentEvent from '@/components/DocumentEvent/index.vue'
import DocumentUpload from '@/components/DocumentUpload/index.vue'
import DocumentVersion from '@/components/DocumentVersion/index.vue'
import { pageFormListAPI, queryFormJsonAPI, type FormQuery, type FormResult } from '@/api/form/form'
import { detailFormValueAPI, saveFormValueAPI, type FormObjResult } from '@/api/form/formValue'
import { isOk } from '@/types/api'
import { parseAs } from '@/utils/json'
import {
  Search, Connection, HelpFilled, Grid, Edit, Delete, Tickets, Files, Upload, EditPen,
  Star, StarFilled, Check, Close
} from '@element-plus/icons-vue'
import { getFileType, isOfficeEditable, FILE_TYPE } from '@/utils/documentUtil'

/**
 * 行内重命名状态：名称单元格原位变输入框，后缀只读展示在 append 区
 */
const renamingDocId = ref<number | undefined>(undefined)
const renamingName = ref<string>('')
const renamingExt = ref<string>('')
const renameInputRef = ref<InputInstance | null>(null)

/**
 * 表头单元格数据，仅消费列字段与排序状态
 */
interface HeaderCellData {
  /**
   * 列对象
   */
  column: { property?: string; order?: string | null };
}

/**
 * 分类过滤入参，携带树节点信息供上传默认归档使用
 */
interface CategoryFilter {
  /**
   * 分类id
   */
  id: number;

  /**
   * 分类名称
   */
  name?: string;

  /**
   * 分类码
   */
  code?: string;
}

/**
 * 组件入参，归属对象与差异开关由各使用方传入
 */
interface Props {
  /**
   * 归属对象id
   */
  baseId: number | null;

  /**
   * 归属对象类型，共享库/个人库场景传入
   */
  baseType?: number;

  /**
   * 表格高度表达式
   */
  tableHeight: string;

  /**
   * 权限判断函数，由使用方注入各自的权限映射规则
   */
  hasPermi: (perm: string) => boolean;

  /**
   * 大小列是否支持后端排序
   */
  sortable?: boolean;

  /**
   * 是否展示关注操作
   */
  showFollow?: boolean;

  /**
   * 是否展示图谱跳转操作
   */
  showGraphAction?: boolean;

  /**
   * 是否展示表头名称检索气泡
   */
  showNameSearch?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  baseType: undefined,
  sortable: false,
  showFollow: false,
  showGraphAction: false,
  showNameSearch: true
})

const emit = defineEmits<{
  /**
   * 文档上传或导入成功，使用方据此刷新分类树
   */
  changed: [];

  /**
   * 点击表格行，跳过操作列，供使用方做行级预览
   */
  rowClick: [row: DocumentResult];
}>()

const router = useRouter()

// 上传组件透传展示用
const prtId = computed<string | undefined>(() => {
  return props.baseId == null ? undefined : String(props.baseId)
})

const documentQuery = ref<DocumentQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  baseId: undefined,
  sorts: {}
})
// 表头名称检索：点击图标展开输入框
const nameSearchVisible = ref<boolean>(false)
const nameSearchInputRef = ref<InputInstance | null>(null)
// 最近一次检索名，null 表示未检索，用于失焦去重
const lastSearchedName = ref<string | undefined | null>(null)

/**
 * 切换名称检索输入框显隐，展开时自动聚焦
 */
function toggleNameSearch(): void {
  nameSearchVisible.value = !nameSearchVisible.value
  if (nameSearchVisible.value) {
    nextTick(() => nameSearchInputRef.value?.focus())
  }
}

/**
 * 名称检索输入框失焦：无值收起控件，有值保留展开态，仅在与已检索值不同时触发检索
 */
function handleNameSearchBlur(): void {
  const name = documentQuery.value.name
  if (!name) {
    nameSearchVisible.value = false
  }
  if (name === lastSearchedName.value) return
  handleSearchDocument()
}

/**
 * 动态收集名称检索输入框实例，仅展开时会渲染
 * @param el 输入框实例或空
 */
function setNameSearchInputRef(el: Element | ComponentPublicInstance | null): void {
  nameSearchInputRef.value = (el as InputInstance | null) ?? null
}

const documentList = ref<DocumentResult[]>([])
const total = ref<number>(0)
const pageSizes = [30, 50, 100]

const uploadDocumentFormVisible = ref<boolean>(false)
const uploadDocId = ref<number | undefined>(undefined)
const uploadDocExt = ref<string | undefined>(undefined)

const documentEventVisible = ref<boolean>(false)
const documentEventDocId = ref<number | undefined>(undefined)

const documentVersionVisible = ref<boolean>(false)
const documentVersionDocId = ref<number | undefined>(undefined)

const metadataQuery = ref<FormQuery>({ pageNo: 1, pageSize: 30, type: 3 })
const metadataList = ref<FormResult[]>([])
const pageMetadataSizes = [15, 30, 50]
const metadataTotal = ref<number>(0)
const metadataVisible = ref<boolean>(false)
const metadataFormVisible = ref<boolean>(false)
const currentDocId = ref<number | undefined>(undefined)
const currentFormId = ref<number | undefined>(undefined)
const currentFormRevId = ref<number | undefined>(undefined)
const formJson = ref<FormSchema | undefined>(undefined)

// 上传默认归档分类：仅树选中具体分类时携带
const uploadCategoryId = ref<number | undefined>(undefined)
const uploadCategoryName = ref<string | undefined>(undefined)
const zipImportVisible = ref<boolean>(false)

// 行右键菜单：收纳低频操作
type ContextMenuAction = 'event' | 'version' | 'chunk' | 'metadata' | 'rename'
interface ContextMenuItem {
  action: ContextMenuAction;
  label: string;
  icon: Component;
}
const contextMenuVisible = ref<boolean>(false)
const contextMenuX = ref<number>(0)
const contextMenuY = ref<number>(0)
const contextMenuRow = ref<DocumentResult | null>(null)

/**
 * 当前用户可见的右键菜单项，按权限过滤
 */
const contextMenuItems = computed<ContextMenuItem[]>(() => {
  const items: ContextMenuItem[] = []
  if (props.hasPermi('dms:event:detail')) {
    items.push({ action: 'event', label: '事件', icon: markRaw(HelpFilled) })
  }
  if (props.hasPermi('dms:version:query')) {
    items.push({ action: 'version', label: '版本', icon: markRaw(Files) })
  }
  if (props.hasPermi('dms:chunk:query')) {
    items.push({ action: 'chunk', label: '分块', icon: markRaw(Grid) })
  }
  if (checkPermi('form:form:query')) {
    items.push({ action: 'metadata', label: '元数据', icon: markRaw(Tickets) })
  }
  if (props.hasPermi('dms:document:update')) {
    items.push({ action: 'rename', label: '重命名', icon: markRaw(Edit) })
  }
  return items
})

/**
 * 操作列宽度：固定三项（签入/编辑/删除）加关注/图谱时适当加宽
 */
const actionColumnWidth = computed<number>(() => {
  return 216 + (props.showFollow ? 72 : 0) + (props.showGraphAction ? 66 : 0)
})

// 归属对象变化时重置分类并重新查询
watch(() => [props.baseId, props.baseType], () => {
  resetCategoryFilter()
  documentQuery.value.pageNo = 1
  documentQuery.value.baseId = props.baseId ?? undefined
  documentQuery.value.baseType = props.baseType
  handleGetDocumentList()
}, { immediate: true })

/**
 * 查询当前归属对象下的文档列表
 */
function handleGetDocumentList(): void {
  if (props.baseId == null) {
    documentList.value = []
    total.value = 0
    return
  }
  documentQuery.value.baseId = props.baseId
  documentQuery.value.baseType = props.baseType
  pageDocumentListAPI(documentQuery.value).then(res => {
    if (!isOk(res)) return
    documentList.value = res.data.rows || []
    total.value = res.data.total
  })
}

/**
 * 名称检索变化，回到第一页查询
 */
function handleSearchDocument(): void {
  lastSearchedName.value = documentQuery.value.name
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 表头排序状态回显，刷新列表后保持当前排序箭头
 * @param data 表头单元格数据
 * @returns 表头样式，仅改列状态不附加样式
 */
function handleHeaderCellClass(data: HeaderCellData): CSSProperties {
  const property = data.column.property
  const order = property ? documentQuery.value.sorts?.[property] : undefined
  if (order === 'asc') {
    data.column.order = 'ascending'
  } else if (order === 'desc') {
    data.column.order = 'descending'
  } else {
    data.column.order = null
  }
  return {}
}

/**
 * 大小列排序，清空排序时移除条件
 * @param param0 排序事件，仅消费字段与方向
 */
function handleSortChange({ prop, order }: { prop?: string | null; order?: string | null }): void {
  const key = prop || ''
  if (!key) {
    return
  }
  const sorts = documentQuery.value.sorts ?? {}
  if (order === 'ascending') {
    sorts[key] = 'asc'
  } else if (order === 'descending') {
    sorts[key] = 'desc'
  } else {
    delete sorts[key]
  }
  documentQuery.value.sorts = sorts
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 分页数量变更
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  documentQuery.value.pageSize = pageSize
  handleGetDocumentList()
}

/**
 * 分页页码变更
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  documentQuery.value.pageNo = pageNo
  handleGetDocumentList()
}

/**
 * 上传文档
 */
function handleUploadDocument(): void {
  uploadDocId.value = undefined
  uploadDocExt.value = undefined
  uploadDocumentFormVisible.value = true
}

/**
 * 上传新版本
 * @param row 文档行数据
 */
function handleUploadNewVersion(row: DocumentResult): void {
  uploadDocId.value = row.id
  uploadDocExt.value = row.ext
  uploadDocumentFormVisible.value = true
}

/**
 * 文档上传或导入成功后刷新列表并通知使用方刷新分类树
 */
function handleUploadChanged(): void {
  handleGetDocumentList()
  emit('changed')
}

/**
 * 进入行内重命名：拆分主名与后缀，后缀在 append 区只读展示
 * @param row 文档行数据
 */
function handleStartRename(row: DocumentResult): void {
  if (row.id == null) return
  const ext = row.ext
  const fullName = row.name || ''
  renamingDocId.value = row.id
  renamingExt.value = ext || ''
  renamingName.value = ext && fullName.endsWith('.' + ext)
      ? fullName.slice(0, -(ext.length + 1))
      : fullName
  nextTick(() => renameInputRef.value?.focus())
}

/**
 * 动态收集行内重命名输入框实例，仅当前编辑行会渲染
 * @param el 输入框实例或空
 */
function setRenameInputRef(el: Element | ComponentPublicInstance | null): void {
  renameInputRef.value = (el as InputInstance | null) ?? null
}

/**
 * 确认行内重命名，拼接只读后缀后提交
 */
function handleConfirmRename(): void {
  const id = renamingDocId.value
  if (!id) return
  const mainName = renamingName.value.trim()
  if (!mainName) {
    ElMessage.warning('请输入名称')
    return
  }
  // 拼接后缀，后缀不允许修改
  const fullName = renamingExt.value ? `${mainName}.${renamingExt.value}` : mainName
  const data: DocumentSaveParams = { id, name: fullName }
  updateDocumentAPI(data).then(res => {
    if (!isOk(res)) return
    ElMessage.success('重命名成功')
    handleCancelRename()
    handleGetDocumentList()
  })
}

/**
 * 取消行内重命名，恢复原名称展示
 */
function handleCancelRename(): void {
  renamingDocId.value = undefined
  renamingName.value = ''
  renamingExt.value = ''
}

/**
 * 删除文档
 * @param id 文档id
 */
function handleDeleteDocument(id: number): void {
  ElMessageBox.confirm('是否确定删除此条文档?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    deleteDocumentAPI({ id }).then(res => {
      if (!isOk(res)) return
      handleGetDocumentList()
      ElMessage.success('删除文档成功')
    })
  }).catch(() => {})
}

/**
 * 切换文档关注状态
 * @param row 文档行数据
 */
function handleToggleFollow(row: DocumentResult): void {
  if (row.id == null) {
    return
  }
  const requestApi = row.follow ? unfollowDocumentAPI : followDocumentAPI
  requestApi({ docId: row.id }).then(res => {
    if (!isOk(res)) return
    row.follow = !row.follow
    ElMessage.success(row.follow ? '关注成功' : '已取消关注')
  })
}

/**
 * 展示文档事件
 * @param docId 文档id
 */
function handleDocumentEvent(docId: number): void {
  documentEventDocId.value = docId
  documentEventVisible.value = true
}

/**
 * 展示文档版本
 * @param docId 文档id
 */
function handleDocumentVersion(docId: number): void {
  documentVersionDocId.value = docId
  documentVersionVisible.value = true
}

/**
 * 展示文档元数据列表
 * @param docId 文档id
 */
function handleDocumentMetadata(docId: number): void {
  handleCloseMetadataForm()
  detailFormValueAPI({ objId: docId }).then(res => {
    // data 缺省表示无绑定记录，需读 undefined 分支
    if (!res || res.code !== 200) return
    currentDocId.value = docId
    const detail: FormObjResult | undefined = res.data || undefined
    if (detail === undefined) {
      handleGetMetadataList()
    } else {
      const values = detail.values || []
      const formJsonResult = parseAs<FormSchema>(detail.formJson || '')
      const widgetList = formJsonResult.widgetList
      const codes = values.map(value => value.code)
      widgetList.forEach(widget => {
        const index = codes.indexOf(widget.config.code)
        if (index === -1) return
        const valueRow = values[index]
        if (!valueRow) return
        widget.config.value = valueRow.value
        widget.config.showValue = valueRow.showValue
      })
      formJson.value = formJsonResult
      currentFormId.value = detail.formId
      currentFormRevId.value = detail.formRevId
      metadataFormVisible.value = true
    }
  })
}

/**
 * 查询元数据列表
 */
function handleGetMetadataList(): void {
  pageFormListAPI(metadataQuery.value).then(res => {
    if (!isOk(res)) return
    metadataList.value = res.data.rows || []
    metadataTotal.value = res.data.total
    metadataVisible.value = true
  })
}

/**
 * 打开元数据表单
 * @param item 表单项数据
 */
function handleOpenMetadataForm(item: FormResult): void {
  queryFormJsonAPI({ id: item.id, revId: item.revId }).then(res => {
    if (!isOk(res) || !res.data) return
    formJson.value = parseAs<FormSchema>(res.data)
    currentFormId.value = item.id
    currentFormRevId.value = item.revId
    metadataFormVisible.value = true
  })
}

/**
 * 提交元数据表单
 */
function handleSubmitMetadataForm(): void {
  const objId = currentDocId.value
  const formId = currentFormId.value
  if (objId == null || formId == null) return
  const validation = validateFormValues(formJson.value, '保存')
  if (!validation.valid) {
    ElMessage.warning(validation.message)
    return
  }
  saveFormValueAPI({
    objId,
    formId,
    formRevId: currentFormRevId.value,
    // 表单值类型为 unknown，按接口契约统一转字符串
    values: collectFormValues(formJson.value).map(field => ({
      type: field.type,
      code: field.code,
      value: field.value == null ? undefined : String(field.value),
      showValue: field.showValue == null ? undefined : String(field.showValue)
    }))
  }).then(res => {
    if (!isOk(res)) return
    ElMessage.success('元数据提交成功')
    handleCloseMetadataForm()
    metadataVisible.value = false
  })
}

/**
 * 关闭元数据表单，避免版本上下文带入下一份文档
 */
function handleCloseMetadataForm(): void {
  formJson.value = undefined
  currentFormId.value = undefined
  currentFormRevId.value = undefined
  metadataFormVisible.value = false
}

/**
 * 元数据分页数量变更
 * @param pageSize 每页数量
 */
function handleMetadataPageChangeSize(pageSize: number): void {
  metadataQuery.value.pageSize = pageSize
  metadataQuery.value.pageNo = 1
  handleGetMetadataList()
}

/**
 * 元数据分页页码变更
 * @param pageNo 页码
 */
function handleMetadataPageChangeNo(pageNo: number): void {
  metadataQuery.value.pageNo = pageNo
  handleGetMetadataList()
}

/**
 * 打开文档分块页（新开标签页）
 * @param docId 文档id
 */
function handleOpenChunkPage(docId: number | undefined): void {
  if (docId == null) return
  const { href } = router.resolve({ path: '/document/chunk', query: { id: docId } })
  window.open(href, '_blank')
}

/**
 * 打开文档预览（新开标签页）
 * @param row 文档行数据
 */
function handlePreviewDocument(row: DocumentResult): void {
  if (row.id == null) return
  const { href } = router.resolve({ path: '/document/preview', query: { id: row.id } })
  window.open(href, '_blank')
}

/**
 * 打开文档对应的知识图谱详情页（新开标签页，仅图谱文档场景）
 * @param docId 文档id
 */
function handleOpenGraphDetail(docId: number | undefined): void {
  if (docId == null) return
  const { href } = router.resolve({ path: '/graph/detail', query: { docId } })
  window.open(href, '_blank')
}

/**
 * 点击表格行，跳过操作列后交给使用方处理
 * @param row 文档行数据
 * @param _column 列信息
 * @param event 点击事件
 */
function handleRowClick(row: DocumentResult, _column: unknown, event: Event): void {
  const target = event.target
  if (target instanceof HTMLElement && (target.closest('.row-actions') || target.closest('.document-name-edit'))) {
    return
  }
  if (row.id == null) {
    return
  }
  emit('rowClick', row)
}

/**
 * 行右键打开上下文菜单，收纳事件/版本/分块/元数据低频入口
 * @param row 文档行数据
 * @param _column 列信息
 * @param event 右键事件
 */
function handleRowContextmenu(row: DocumentResult, _column: unknown, event: Event): void {
  if (!(event instanceof MouseEvent)) return
  if (contextMenuItems.value.length === 0) return
  event.preventDefault()
  event.stopPropagation()
  contextMenuRow.value = row
  contextMenuX.value = event.clientX
  contextMenuY.value = event.clientY
  contextMenuVisible.value = true
}

/**
 * 右键菜单动作分发，分发前先关闭菜单
 * @param action 菜单动作类型
 */
function handleContextMenuAction(action: ContextMenuAction): void {
  const row = contextMenuRow.value
  contextMenuVisible.value = false
  if (!row || row.id == null) return
  if (action === 'event') {
    handleDocumentEvent(row.id)
  } else if (action === 'version') {
    handleDocumentVersion(row.id)
  } else if (action === 'chunk') {
    handleOpenChunkPage(row.id)
  } else if (action === 'rename') {
    handleStartRename(row)
  } else {
    handleDocumentMetadata(row.id)
  }
}

/**
 * 关闭右键菜单，供全局点击/滚动/再次右键时调用
 */
function handleCloseContextMenu(): void {
  contextMenuVisible.value = false
}

onMounted(() => {
  document.addEventListener('click', handleCloseContextMenu)
  document.addEventListener('contextmenu', handleCloseContextMenu)
  document.addEventListener('scroll', handleCloseContextMenu, true)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', handleCloseContextMenu)
  document.removeEventListener('contextmenu', handleCloseContextMenu)
  document.removeEventListener('scroll', handleCloseContextMenu, true)
})

/**
 * 是否支持在线编辑的文档
 * @param row 文档行数据
 */
function isEditableDocument(row: DocumentResult): boolean {
  const category = getFileType(row.ext)
  return category === FILE_TYPE.MARKDOWN || category === FILE_TYPE.TXT || isOfficeEditable(row.ext)
}

/**
 * 打开文档在线编辑（新开标签页）
 * @param row 文档行数据
 */
function handleEditDocument(row: DocumentResult): void {
  if (row.id == null) return
  const { href } = router.resolve({ path: '/document/editor', query: { id: row.id } })
  window.open(href, '_blank')
}

/**
 * 清空分类过滤与上传默认归档分类
 */
function resetCategoryFilter(): void {
  uploadCategoryId.value = undefined
  uploadCategoryName.value = undefined
  documentQuery.value.categoryCode = undefined
  documentQuery.value.onlyUncategorized = undefined
}

/**
 * 设置分类过滤并回到第一页查询，不传分类表示查看全部文档
 * @param category 分类树节点信息
 */
function setCategoryFilter(category?: CategoryFilter): void {
  uploadCategoryId.value = category?.id
  uploadCategoryName.value = category?.name || undefined
  documentQuery.value.onlyUncategorized = undefined
  documentQuery.value.categoryCode = category?.code
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 按名称过滤文档，回到第一页查询
 * @param name 文档名称关键字
 */
function searchByName(name?: string): void {
  lastSearchedName.value = name || undefined
  documentQuery.value.name = name || undefined
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 打开压缩包导入抽屉
 */
function openZipImport(): void {
  zipImportVisible.value = true
}

defineExpose({
  openUpload: handleUploadDocument,
  openZipImport,
  reload: handleGetDocumentList,
  setCategoryFilter,
  searchByName
})
</script>

<style scoped lang="scss">
// 表格吃满剩余高度，分页保持内容高度
.document-table {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;

  > :deep(.el-table) {
    flex: 1 1 0;
    min-height: 0;
  }
}

// 名称表头：标题 + 检索切换图标 + 展开式输入框
.name-header {
  display: flex;
  align-items: center;
  gap: $spacing-sm;

  .name-search-toggle {
    height: auto;
    padding: 0;
  }

  .header-search {
    width: 200px;
  }
}

.document-name-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.document-name-link {
  min-width: 0;
  overflow: hidden;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color $transition-fast;

  :deep(.el-link__inner) {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &:hover {
    color: $color-primary;
  }
}

.document-version-tag {
  flex-shrink: 0;
  margin-left: $spacing-xs;
}

// 行内重命名：仅名称变输入框，图标与操作按钮位置固定
.document-name-edit {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  min-width: 0;

  > :first-child {
    flex-shrink: 0;
  }

  :deep(.el-input) {
    flex: 1;
    min-width: 0;
  }

  // 尾部 ext 附加区收紧，减少无效占位
  :deep(.el-input-group__append) {
    padding: 0 6px;
    font-size: 12px;
  }

  :deep(.el-button + .el-button) {
    margin-left: 0;
  }

  .rename-action {
    flex-shrink: 0;
  }
}

// 行内快捷操作：hover 该行时才显示
.row-actions {
  display: flex;
  justify-content: center;
  gap: 2px;
  opacity: 0;
  transition: opacity $transition-fast;

  :deep(.el-button + .el-button) {
    margin-left: 0;
  }
}

:deep(.el-table__row:hover) .row-actions {
  opacity: 1;
}

// 行右键菜单：低频操作收纳入口
.row-context-menu {
  position: fixed;
  z-index: 3000;
  min-width: 116px;
  padding: 6px;
  background: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;

  .context-menu-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    font-size: 13px;
    color: $color-text-primary;
    border-radius: $border-radius-sm;
    cursor: pointer;
    transition: $transition-fast;

    .el-icon {
      font-size: 15px;
      color: $color-text-secondary;
    }

    &:hover {
      color: $color-primary;
      background-color: $color-primary-light;

      .el-icon {
        color: $color-primary;
      }
    }
  }
}

.metadata-list {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  padding: $spacing-sm;
  height: 100%;
  min-height: 0;
  overflow-y: auto;

  .metadata-item {
    display: flex;
    align-items: center;
    gap: $spacing-sm;
    padding: $spacing-sm $spacing-md;
    font-size: 14px;
    color: $color-text-primary;
    border-radius: $border-radius-sm;
    cursor: pointer;
    transition: $transition-fast;

    .metadata-item-icon {
      flex-shrink: 0;
      font-size: 16px;
    }

    .metadata-item-name {
      flex: 1;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    &:hover {
      color: $color-primary;
      background-color: $color-primary-light;

      .metadata-item-icon {
        color: $color-primary;
      }
    }
  }
}
</style>
