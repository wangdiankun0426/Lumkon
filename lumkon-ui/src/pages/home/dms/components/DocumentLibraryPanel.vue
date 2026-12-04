<template>
  <div class="kd-library-panel">
    <!-- 左分类树 + 右文档列表 -->
    <div class="kd-body">
      <!-- 左侧文档分类树 -->
      <document-category-tree
          ref="categoryTreeRef"
          :base-id="baseId"
          :can-create="hasDmsPermi('dms:category:create')"
          :can-update="hasDmsPermi('dms:category:update')"
          :can-delete="hasDmsPermi('dms:category:delete')"
          @select-all="handleSelectAllDocuments"
          @select-category="handleSelectCategory"
          @change="handleCategoryListChange"
      />

      <!-- 右侧文档列表 -->
      <div class="kd-main">
        <div class="kd-main-body">
          <div class="kd-table-wrap">
            <!-- 文档上传入口 -->
            <div class="kd-library-toolbar">
              <div class="kd-library-toolbar-actions">
                <el-button
                    v-if="hasDmsPermi('dms:upload:create')"
                    type="primary"
                    @click="handleUploadDocument"
                >
                  <el-icon style="margin-right: 4px"><DocumentAdd /></el-icon>上传文档
                </el-button>
                <el-button
                    v-if="hasDmsPermi('dms:upload:importZip')"
                    type="primary"
                    plain
                    @click="handleOpenZipImport"
                >
                  <el-icon style="margin-right: 4px"><FolderAdd /></el-icon>压缩包导入
                </el-button>
              </div>
              <div
                  v-if="!previewPaneVisible"
                  class="kd-library-toolbar-actions"
              >
                <el-button
                    text
                    title="展开预览"
                    @click="previewPaneVisible = true"
                >
                  <el-icon><DArrowRight /></el-icon>
                </el-button>
              </div>
            </div>
            <el-table
                height="calc(100vh - 310px)"
                :data="documentList"
                :header-cell-style="handleHeaderCellClass"
                @row-click="handleRowClick"
                @sort-change="handleSortChange"
            >
              <el-table-column
                  prop="name"
                  label="名称"
                  min-width="300px"
                  align="left"
              >
                <template #header>
                  名称
                  <el-popover
                      :visible="searchFlag"
                      placement="bottom"
                      :width="220"
                      trigger="click"
                  >
                    <template #reference>
                      <el-button
                          :type="searchFlag ? 'primary' : 'info'"
                          link
                          :icon="Search"
                          @click.stop="searchFlag = !searchFlag"
                      />
                    </template>
                    <el-input
                        v-model="documentQuery.name"
                        clearable
                        placeholder="请输入文档名称"
                        @change="handleSearchDocument"
                        @clear="handleSearchDocument"
                        @keyup.enter="handleSearchDocument"
                    />
                  </el-popover>
                </template>
                <template #default="scope">
                  <div class="document-name-cell">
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
                  :width="560"
                  align="center"
              >
                <template #default="scope">
                  <div class="row-actions">
                    <el-button
                        v-if="hasDmsPermi('dms:document:query')"
                        :type="scope.row.follow ? 'warning' : 'info'"
                        text
                        @click="handleToggleFollow(scope.row)"
                    >
                      <el-icon><StarFilled v-if="scope.row.follow" /><Star v-else /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">{{ scope.row.follow ? '取消关注' : '关注' }}</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:event:detail')"
                        type="success"
                        text
                        @click="handleDocumentEvent(scope.row.id)"
                    >
                      <el-icon><HelpFilled /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">事件</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:version:query')"
                        type="warning"
                        text
                        @click="handleDocumentVersion(scope.row.id)"
                    >
                      <el-icon><Files /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">版本</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:chunk:query')"
                        type="primary"
                        text
                        @click="handleOpenChunkPage(scope.row.id)"
                    >
                      <el-icon><Grid /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">分块</span>
                    </el-button>
                    <el-button
                        v-if="checkPermi('form:form:query')"
                        type="info"
                        text
                        @click="handleDocumentMetadata(scope.row.id)"
                    >
                      <el-icon><Tickets /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">元数据</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:upload:create')"
                        type="primary"
                        text
                        @click="handleUploadNewVersion(scope.row)"
                    >
                      <el-icon><Upload /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">签入</span>
                    </el-button>
                    <el-button
                        v-if="isEditableDocument(scope.row) && hasDmsPermi('dms:document:update')"
                        type="warning"
                        text
                        @click="handleEditDocument(scope.row)"
                    >
                      <el-icon><EditPen /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">编辑</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:document:update')"
                        type="success"
                        text
                        @click="handleOpenUpdateDocumentForm(scope.row)"
                    >
                      <el-icon><Edit /></el-icon>
                      <span style="font-size: 12px; font-weight: 400">重命名</span>
                    </el-button>
                    <el-button
                        v-if="hasDmsPermi('dms:document:delete')"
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
                  prop="size"
                  label="大小"
                  sortable="custom"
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
            <!-- 分页 -->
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
          </div>
          <!-- 行预览区域，可收起 -->
          <div
              v-if="previewPaneVisible"
              class="kd-preview-pane"
          >
            <div class="kd-preview-pane-header">
              <span class="kd-preview-pane-title">{{ previewDocumentName || '文档预览' }}</span>
              <el-button
                  text
                  @click="previewPaneVisible = false"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <div class="kd-preview-pane-body">
              <iframe
                  v-if="previewUrl"
                  :src="previewUrl"
                  class="document-preview-frame"
              />
              <div
                  v-else
                  class="kd-preview-empty"
              >
                <el-icon><Document /></el-icon>
                <span>点击文档行预览</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 文档重命名表单 -->
    <el-drawer
        v-model="documentFormVisible"
        :title="documentFormTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseDocumentForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="documentForm"
          label-width="auto"
          :rules="documentFormRules"
          ref="documentFormRef"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="documentForm.name"
              placeholder="请输入名称"
          >
            <template
                v-if="documentForm.ext"
                #append
            >.{{ documentForm.ext }}</template>
          </el-input>
        </el-form-item>
        <el-form-item
            label="大小"
            prop="sizeStr"
        >
          <el-input
              v-model="documentForm.sizeStr"
              placeholder="请输入大小"
              readonly
          />
        </el-form-item>
        <el-form-item
            label="所有者"
            prop="ownerName"
        >
          <el-input
              v-model="documentForm.ownerName"
              placeholder="请输入所有者"
              readonly
          />
        </el-form-item>
        <el-form-item
            label="上传时间"
            prop="createdDt"
        >
          <el-input
              v-model="documentForm.createdDt"
              placeholder="上传时间"
              readonly
          />
        </el-form-item>
        <el-form-item
            label="修改人"
            prop="updatedByName"
        >
          <el-input
              v-model="documentForm.updatedByName"
              placeholder="修改人"
              readonly
          />
        </el-form-item>
        <el-form-item
            label="修改时间"
            prop="updatedDt"
        >
          <el-input
              v-model="documentForm.updatedDt"
              placeholder="修改时间"
              readonly
          />
        </el-form-item>
      </el-form>
      <form-tip :warn-tips="['重命名不会影响文件本身，但会影响检索关键词匹配，请谨慎操作。']"/>
      <template #footer>
        <div class="dialog-footer">
          <el-button
              type="primary"
              @click="handleSubmitDocumentForm"
          >保存</el-button>
          <el-button @click="handleCloseDocumentForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 文件上传 -->
    <document-upload
        v-model="uploadDocumentFormVisible"
        :prt-id="prtId"
        :doc-id="uploadDocId"
        :ext="uploadDocExt"
        :category-id="uploadCategoryId"
        :category-name="uploadCategoryName"
        @success="handleCategoryChanged"
    />

    <!-- 压缩包导入 -->
    <zip-import-drawer
        v-model="zipImportVisible"
        :prt-id="baseId ?? 0"
        @success="handleCategoryChanged"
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
import { computed, ref, watch } from 'vue'
import type { CSSProperties } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageDocumentListAPI, updateDocumentAPI, queryDocumentDetailAPI, deleteDocumentAPI,
  followDocumentAPI, unfollowDocumentAPI,
  type DocumentQuery, type DocumentResult, type DocumentSaveParams
} from '@/api/dms/document'
import type { DocumentCategoryTreeNode } from '@/api/dms/documentCategory'
import { checkPermi } from '@/utils/permissionUtil'
import ZipImportDrawer from '@/views/dms/document/ZipImportDrawer.vue'
import DocumentCategoryTree from '@/components/DocumentCategoryTree/index.vue'
import FormView from '@/components/FormView/index.vue'
import { collectFormValues, validateFormValues, type FormSchema } from '@/views/formDesigner/formSchema'
import DocumentIcon from '@/components/DocumentIcon/index.vue'
import DocumentEvent from '@/components/DocumentEvent/index.vue'
import DocumentUpload from '@/components/DocumentUpload/index.vue'
import DocumentVersion from '@/components/DocumentVersion/index.vue'
import FormTip from '@/components/FormTip/index.vue'
import { pageFormListAPI, queryFormJsonAPI, type FormQuery, type FormResult } from '@/api/form/form'
import { detailFormValueAPI, saveFormValueAPI, type FormObjResult } from '@/api/form/formValue'
import { isOk } from '@/types/api'
import { parseAs } from '@/utils/json'
import {
  Search, DocumentAdd, HelpFilled, Grid, Edit, Delete, Tickets, Files, Upload, EditPen,
  FolderAdd, Star, StarFilled, DArrowRight, Document, Close
} from '@element-plus/icons-vue'
import { getFileType, isOfficeEditable, FILE_TYPE } from '@/utils/documentUtil'
import { hasDmsPermi } from '../dmsUtil'

/**
 * 文档重命名表单本地类型，sizeStr 等为只读展示字段
 */
interface DocumentForm {
  /**
   * 文档id
   */
  id?: number;

  /**
   * 主名称，不含后缀
   */
  name?: string;

  /**
   * 后缀，只读展示
   */
  ext?: string;

  /**
   * 大小文本
   */
  sizeStr?: string;

  /**
   * 所有者名称
   */
  ownerName?: string;

  /**
   * 上传时间
   */
  createdDt?: string;

  /**
   * 修改人名称
   */
  updatedByName?: string;

  /**
   * 修改时间
   */
  updatedDt?: string;
}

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
 * 组件入参，归属对象由页面按库类型传入
 */
interface Props {
  /**
   * 归属对象id
   */
  baseId: number | null;

  /**
   * 归属对象类型
   */
  baseType: number;
}

const props = defineProps<Props>()

const router = useRouter()

// 当前归属对象id
const baseId = computed<number | null>(() => props.baseId)
// 上传组件透传展示用
const prtId = computed<string | undefined>(() => {
  return baseId.value == null ? undefined : String(baseId.value)
})

// 行点击右侧预览
const previewPaneVisible = ref<boolean>(true)
const previewUrl = ref<string>('')
const previewDocumentName = ref<string>('')

// 文档列表查询
const documentQuery = ref<DocumentQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  baseId: undefined,
  sorts: {}
})
// 表头名称检索气泡开关
const searchFlag = ref<boolean>(false)
const documentList = ref<DocumentResult[]>([])
const total = ref<number>(0)
const pageSizes = [30, 50, 100]

// 文档重命名表单
const documentFormVisible = ref<boolean>(false)
const documentFormTitle = ref<string>('')
const documentFormRef = ref<FormInstance | null>(null)
const documentForm = ref<DocumentForm>({
  id: undefined,
  name: undefined,
  ext: undefined,
  sizeStr: undefined,
  ownerName: undefined,
  createdDt: undefined,
  updatedByName: undefined,
  updatedDt: undefined
})
const documentFormRules: FormRules<DocumentForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入名称' }],
  sizeStr: [{ required: true, trigger: 'blur', message: '请输入大小' }],
  ownerName: [{ required: true, trigger: 'blur', message: '请输入所有者' }]
}

// 上传相关
const uploadDocumentFormVisible = ref<boolean>(false)
const uploadDocId = ref<number | undefined>(undefined)
const uploadDocExt = ref<string | undefined>(undefined)

// 事件详情
const documentEventVisible = ref<boolean>(false)
const documentEventDocId = ref<number | undefined>(undefined)

// 版本管理
const documentVersionVisible = ref<boolean>(false)
const documentVersionDocId = ref<number | undefined>(undefined)

// 元数据相关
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

// 文档分类树组件与当前选中分类
const categoryTreeRef = ref<InstanceType<typeof DocumentCategoryTree> | null>(null)
const currentCategoryId = ref<number | null>(null)
const currentCategoryName = ref<string>('')
const zipImportVisible = ref<boolean>(false)

// 上传默认归档分类：仅树选中具体分类时携带
const uploadCategoryId = computed<number | undefined>(() => currentCategoryId.value ?? undefined)
const uploadCategoryName = computed<string | undefined>(() => currentCategoryName.value || undefined)

// 归属对象变化时重置分类并重新查询
watch(() => [props.baseId, props.baseType], () => {
  if (props.baseId == null) {
    documentList.value = []
    total.value = 0
    return
  }
  documentQuery.value.pageNo = 1
  documentQuery.value.baseId = props.baseId
  documentQuery.value.baseType = props.baseType
  resetCategoryFilter()
  handleGetDocumentList()
}, { immediate: true })

/**
 * 查询当前资料库下的文档列表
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
 * 提交文档重命名表单
 */
function handleSubmitDocumentForm(): void {
  documentFormRef.value?.validate(valid => {
    if (!valid) return
    if (!documentForm.value.id) {
      ElMessage.warning('文档id不存在')
      return
    }
    // 拼接后缀，后缀不允许修改
    const fullName = documentForm.value.ext
        ? `${documentForm.value.name ?? ''}.${documentForm.value.ext}`
        : documentForm.value.name ?? ''
    const data: DocumentSaveParams = { id: documentForm.value.id, name: fullName }
    updateDocumentAPI(data).then(res => {
      if (!isOk(res)) return
      ElMessage.success('重命名成功')
      handleCloseDocumentForm()
      handleGetDocumentList()
    })
  })
}

/**
 * 关闭文档表单
 */
function handleCloseDocumentForm(): void {
  documentForm.value.id = undefined
  documentForm.value.name = undefined
  documentForm.value.ext = undefined
  documentForm.value.sizeStr = undefined
  documentForm.value.ownerName = undefined
  documentForm.value.createdDt = undefined
  documentForm.value.updatedByName = undefined
  documentForm.value.updatedDt = undefined
  documentFormTitle.value = ''
  documentFormVisible.value = false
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
 * 打开文档重命名表单
 * @param row 文档行数据
 */
function handleOpenUpdateDocumentForm(row: DocumentResult): void {
  queryDocumentDetailAPI({ id: row.id }).then(res => {
    if (!isOk(res) || !res.data) return
    const ext = res.data.ext
    // 拆分主名与后缀，后缀在输入框 append 区只读展示，禁止修改
    const fullName = res.data.name || ''
    const mainName = ext && fullName.endsWith('.' + ext)
        ? fullName.slice(0, -(ext.length + 1))
        : fullName
    documentForm.value.id = res.data.id
    documentForm.value.name = mainName
    documentForm.value.ext = ext
    documentForm.value.sizeStr = res.data.sizeStr
    documentForm.value.ownerName = res.data.ownerName
    documentForm.value.createdDt = res.data.createdDt
    documentForm.value.updatedByName = res.data.updatedByName
    documentForm.value.updatedDt = res.data.updatedDt
    documentFormTitle.value = '重命名文档'
    documentFormVisible.value = true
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
    // data 缺省表示无绑定记录，需要读 undefined 分支，保留内联判断不用 isOk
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
    // collectFormValues 返回 unknown 值，按接口入参契约统一字符串化，标量绑定结果与原行为一致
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
 * 点击表格行时在右侧抽屉中预览文档
 * @param row 文档行数据
 * @param _column 列信息
 * @param event 点击事件
 */
function handleRowClick(row: DocumentResult, _column: unknown, event: Event): void {
  const target = event.target
  if (target instanceof HTMLElement && target.closest('.row-actions')) {
    return
  }
  if (row.id == null) {
    return
  }
  const { href } = router.resolve({ path: '/document/preview', query: { id: row.id, embed: '1' } })
  previewUrl.value = href
  previewDocumentName.value = row.name ?? '文档预览'
  previewPaneVisible.value = true
}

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
 * 清空分类过滤，回到全部文档
 */
function resetCategoryFilter(): void {
  currentCategoryId.value = null
  currentCategoryName.value = ''
  documentQuery.value.categoryCode = undefined
  documentQuery.value.onlyUncategorized = undefined
}

/**
 * 选中全部文档，清除分类过滤
 */
function handleSelectAllDocuments(): void {
  resetCategoryFilter()
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 点击分类节点，按分类码前缀穿透查询子树文档
 * @param data 分类节点
 */
function handleSelectCategory(data: DocumentCategoryTreeNode): void {
  currentCategoryId.value = data.id
  currentCategoryName.value = data.name ?? ''
  documentQuery.value.onlyUncategorized = undefined
  documentQuery.value.categoryCode = data.code
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 分类树增删改后刷新文档列表
 */
function handleCategoryListChange(): void {
  handleGetDocumentList()
}

/**
 * 文档上传/导入成功后刷新分类树与列表
 */
function handleCategoryChanged(): void {
  categoryTreeRef.value?.reload()
  handleGetDocumentList()
}

/**
 * 打开压缩包导入抽屉
 */
function handleOpenZipImport(): void {
  zipImportVisible.value = true
}
</script>

<style scoped lang="scss">
.kd-library-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  margin-bottom: $spacing-sm;
}

.kd-library-toolbar-actions {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.kd-body {
  display: flex;
  gap: $spacing-lg;
  align-items: flex-start;
}

.kd-main {
  flex: 1;
  min-width: 0;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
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

// 元数据表单列表
.metadata-list {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  padding: $spacing-sm;
  height: calc(100vh - 120px);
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

.kd-main-body {
  display: flex;
  gap: $spacing-md;
  align-items: stretch;
}

.kd-table-wrap {
  flex: 1;
  min-width: 0;
}

// 行预览区域，可收起
.kd-preview-pane {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  width: 25%;
  min-width: 260px;
  padding-left: $spacing-md;
  border-left: 1px solid $border-color-light;
}

.kd-preview-pane-header {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding-bottom: $spacing-sm;
}

.kd-preview-pane-title {
  min-width: 0;
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kd-preview-pane-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.kd-preview-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: $spacing-sm;
  height: 100%;
  font-size: 13px;
  color: $color-text-secondary;

  .el-icon {
    font-size: 32px;
  }
}


.document-preview-frame {
  width: 100%;
  height: 100%;
  border: none;
}
</style>