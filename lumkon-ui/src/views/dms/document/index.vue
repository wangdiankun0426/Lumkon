<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="kd-header">
      <div class="kd-header-left">
        <el-button text @click="handleBack">
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
        <el-divider direction="vertical" />
        <div class="kd-header-title">
          <el-icon class="kd-header-icon"><component :is="headerIcon" /></el-icon>
          {{ headerTitle }}
        </div>
      </div>
      <div class="kd-header-right">
        <el-input
            v-model="documentQuery.name"
            placeholder="搜索文档名称"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @input="handleGetDocumentList"
        />
        <el-button type="warning" @click="handleResetDocumentQuery">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button type="info" @click="handleGetDocumentList">
          <el-icon><Search /></el-icon>查询
        </el-button>
        <el-button v-hasPermi="['dms:upload:create']" type="primary" @click="handleUploadDocument">
          <el-icon style="margin-right: 4px"><DocumentAdd /></el-icon>上传文档
        </el-button>
        <el-button v-hasPermi="['dms:upload:importZip']" type="primary" plain @click="handleOpenZipImport">
          <el-icon style="margin-right: 4px"><FolderAdd /></el-icon>压缩包导入
        </el-button>
        <el-button v-hasPermi="['dms:document:move']" type="primary" plain @click="handleOpenMoveDialog" :disabled="selectedIds.length === 0">
          <el-icon style="margin-right: 4px"><FolderOpened /></el-icon>移动到分类
        </el-button>
        <el-button v-hasPermi="['dms:document:delete']" type="danger" @click="handleBatchDelete" :disabled="selectedIds.length === 0">
          <el-icon style="margin-right: 4px"><Delete /></el-icon>删除
          <span v-if="selectedIds.length > 0">({{ selectedIds.length }})</span>
        </el-button>
        <el-button v-hasPermi="['dms:document:resetEvent']" type="warning" @click="handleBatchEvent" :disabled="selectedIds.length === 0">
          <el-icon style="margin-right: 4px"><Refresh /></el-icon>重置事件
          <span v-if="selectedIds.length > 0">({{ selectedIds.length }})</span>
        </el-button>
      </div>
    </div>
    <!-- 主体：左分类树 + 右文档列表 -->
    <div class="kd-body">
      <!-- 左侧文档分类树 -->
      <div class="category-pane">
        <div class="category-pane-title-row">
          <div class="category-pane-title">文档分类</div>
          <el-button v-hasPermi="['dms:category:create']" type="primary" size="small" @click="handleCreateRootCategory">
            <el-icon><Plus /></el-icon>新增分类
          </el-button>
        </div>
        <div class="category-tree-box">
          <div
              class="category-virtual-item"
              :class="{ 'category-virtual-item-active': categoryMode === 'all' }"
              @click="handleSelectAllDocuments"
          >
            <el-icon class="category-node-icon"><Grid /></el-icon>全部文档
          </div>
          <el-tree
              ref="categoryTreeRef"
              :data="categoryTree"
              node-key="id"
              highlight-current
              :expand-on-click-node="false"
              :props="{ children: 'children', label: 'name' }"
              @node-click="handleCategoryNodeClick"
          >
            <template #default="{ data }">
              <div class="category-node">
                <el-icon class="category-node-icon"><Folder /></el-icon>
                <span class="category-node-label">{{ data.name }}</span>
                <span v-if="data.docCount" class="category-node-count">{{ data.docCount }}</span>
                <el-dropdown
                    v-if="hasCategoryOps"
                    trigger="hover"
                    @command="(command: string) => handleCategoryCommand(command, data)"
                >
                  <span class="category-node-more" @click.stop>
                    <el-icon><MoreFilled /></el-icon>
                  </span>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="checkPermi('dms:category:create')" command="child">
                        <el-icon><FolderAdd /></el-icon>新建子分类
                      </el-dropdown-item>
                      <el-dropdown-item v-if="checkPermi('dms:category:update')" command="edit">
                        <el-icon><Edit /></el-icon>改名/排序
                      </el-dropdown-item>
                      <el-dropdown-item v-if="checkPermi('dms:category:delete')" command="delete">
                        <el-icon><Delete /></el-icon>删除
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-tree>
        </div>
      </div>

      <!-- 右侧文档列表 -->
      <div class="kd-main">
      <el-table
          ref="tableRef"
          height="calc(100vh - 220px)"
          :data="documentList"
          highlight-current-row
          @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" align="center"/>
        <el-table-column prop="id" label="编号" width="60" align="center"/>
        <el-table-column prop="name" label="名称" min-width="300px" align="left">
          <template #default="scope">
            <DocumentIcon :ext="scope.row.ext" />
            <el-link
                class="document-name-link"
                underline="never"
                @click="handlePreviewDocument(scope.row)"
            >
              {{ scope.row.name }}
            </el-link>
            <el-tag size="small" type="info" style="margin-left: 4px">V{{ scope.row.versionNo }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="" :width="isGraph ? 300 : 240" align="center">
          <template #default="scope">
            <div class="row-actions">
              <el-button v-if="isGraph" type="primary" text @click="handleOpenGraphDetail(scope.row.id)">
                <el-icon><Connection /></el-icon>
                <span style="font-size: 12px; font-weight: 400">图谱</span>
              </el-button>
              <el-button type="success" text @click="handleDocumentEvent(scope.row.id)">
                <el-icon><HelpFilled /></el-icon>
                <span style="font-size: 12px; font-weight: 400">事件</span>
              </el-button>
              <el-button type="warning" text @click="handleDocumentVersion(scope.row.id)">
                <el-icon><Files /></el-icon>
                <span style="font-size: 12px; font-weight: 400">版本</span>
              </el-button>
              <el-button type="primary" text @click="handleOpenChunkPage(scope.row.id)">
                <el-icon><Grid /></el-icon>
                <span style="font-size: 12px; font-weight: 400">分块</span>
              </el-button>
              <el-button type="info" text @click="handleDocumentMetadata(scope.row.id)">
                <el-icon><Tickets /></el-icon>
                <span style="font-size: 12px; font-weight: 400">元数据</span>
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="categoryName" label="所属分类" width="130" align="center">
          <template #default="scope">
            <span>{{ scope.row.categoryName || '未分类' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sizeStr" label="大小" align="center"/>
        <el-table-column prop="ownerName" label="所有者" align="center" />
        <el-table-column prop="createdDt" label="创建时间" width="160" align="center"/>
        <el-table-column fixed="right" label="操作" width="300" align="center">
          <template #default="scope">
            <el-button v-hasPermi="['dms:upload:create']" type="primary" text @click="handleUploadNewVersion(scope.row)">
              <el-icon><Upload /></el-icon>
              <span style="font-size: 12px; font-weight: 400">上传</span>
            </el-button>
            <el-button v-if="isEditableDocument(scope.row)" type="warning" text @click="handleEditDocument(scope.row)">
              <el-icon><EditPen /></el-icon>
              <span style="font-size: 12px; font-weight: 400">编辑</span>
            </el-button>
            <el-button v-hasPermi="['dms:document:update']" type="success" text @click="handleOpenUpdateDocumentForm(scope.row)">
              <el-icon><Edit /></el-icon>
              <span style="font-size: 12px; font-weight: 400">修改</span>
            </el-button>
            <el-button v-hasPermi="['dms:document:delete']" type="danger" text @click="handleDeleteDocument(scope.row.id)">
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 400">删除</span>
            </el-button>
          </template>
        </el-table-column>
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
    </div>

    <!-- 文档修改表单 -->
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
        <el-form-item label="名称" prop="name">
          <el-input v-model="documentForm.name" placeholder="请输入名称">
            <template v-if="documentForm.ext" #append>.{{ documentForm.ext }}</template>
          </el-input>
        </el-form-item>
        <el-form-item label="大小" prop="sizeStr">
          <el-input v-model="documentForm.sizeStr" placeholder="请输入大小" readonly />
        </el-form-item>
        <el-form-item label="所有者" prop="ownerName">
          <el-input v-model="documentForm.ownerName" placeholder="请输入所有者" readonly />
        </el-form-item>
        <el-form-item :label="isGraph ? '所属知识图谱' : '所属知识库'" prop="kbName">
          <el-input v-model="documentForm.kbName" :placeholder="isGraph ? '所属知识图谱' : '所属知识库'" readonly />
        </el-form-item>
        <el-form-item label="创建时间" prop="createdDt">
          <el-input v-model="documentForm.createdDt" placeholder="创建时间" readonly />
        </el-form-item>
        <el-form-item label="修改人" prop="updatedByName">
          <el-input v-model="documentForm.updatedByName" placeholder="修改人" readonly />
        </el-form-item>
        <el-form-item label="修改时间" prop="updatedDt">
          <el-input v-model="documentForm.updatedDt" placeholder="修改时间" readonly />
        </el-form-item>
      </el-form>
      <form-tip :warn-tips="['修改文档名称不会影响文件本身，但会影响检索关键词匹配，请谨慎操作。']"/>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="handleSubmitDocumentForm">保存</el-button>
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

    <!-- 移动到分类 -->
    <el-drawer
        v-model="moveVisible"
        title="移动到分类"
        direction="ltr"
        size="26%"
        :before-close="handleCloseMove"
        :close-on-click-modal="false"
    >
      <el-form label-width="auto">
        <el-form-item label="目标分类">
          <el-tree-select
              v-model="moveCategoryId"
              :data="categoryTree"
              :props="{ label: 'name', children: 'children' }"
              node-key="id"
              check-strictly
              :render-after-expand="false"
              placeholder="请选择目标分类"
              style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '已选 ' + selectedIds.length + ' 个文档，移动后立即生效并同步检索过滤；',
            '移动到某分类后，该分类及其子分类的筛选与召回范围随之更新。'
          ]"
      />
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="handleSubmitMove">移动</el-button>
          <el-button @click="handleCloseMove">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 分类新增/修改 -->
    <category-edit-drawer
        v-model="categoryEditVisible"
        :owner-id="numericPrtId ?? 0"
        :tree="categoryTree"
        :edit-node="categoryEditNode"
        :default-prt-id="categoryDefaultPrtId"
        @success="handleCategoryChanged"
    />

    <!-- 压缩包导入 -->
    <zip-import-drawer
        v-model="zipImportVisible"
        :prt-id="numericPrtId ?? 0"
        @success="handleCategoryChanged"
    />

    <!-- 文件事件详情 -->
    <document-event v-model="documentEventVisible" :doc-id="documentEventDocId" />

    <!-- 文档版本管理 -->
    <document-version v-model="documentVersionVisible" :doc-id="documentVersionDocId" @success="handleGetDocumentList" />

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
          <el-button type="primary" @click="handleSubmitMetadataForm">保存</el-button>
          <el-button @click="handleCloseMetadataForm">取消</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageDocumentListAPI, updateDocumentAPI, queryDocumentDetailAPI, deleteDocumentAPI,
  batchDeleteDocumentAPI, batchResetDocumentEventAPI, batchMoveDocumentAPI,
  type DocumentQuery, type DocumentResult, type DocumentSaveParams
} from '@/api/dms/document'
import {
  queryDocumentCategoryTreeAPI, deleteDocumentCategoryAPI,
  type DocumentCategoryTreeNode
} from '@/api/dms/documentCategory'
import { checkPermi } from '@/utils/permissionUtil'
import CategoryEditDrawer from '@/views/dms/document/CategoryEditDrawer.vue'
import ZipImportDrawer from '@/views/dms/document/ZipImportDrawer.vue'
import type { TreeInstance } from 'element-plus'
import { queryKnowledgeDetailAPI } from '@/api/kb/knowledge'
import { queryGraphDetailAPI } from '@/api/kg/graph'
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
  ArrowLeft, Collection, Connection, Search, Refresh, DocumentAdd,
  HelpFilled, Grid, Edit, Delete, Tickets, Files, Upload, EditPen,
  Plus, Folder, FolderAdd, FolderOpened, MoreFilled
} from '@element-plus/icons-vue'
import { getDocumentCategory, DOCUMENT_CATEGORY } from '@/utils/documentUtil'

/**
 * 文档修改表单本地类型，sizeStr/kbName 等为只读展示字段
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
   * 所属知识库/图谱名称，后端行未返回该字段时为空
   */
  kbName?: string;

  /**
   * 创建时间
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
 * 解析路由查询参数中的数值id，非法值返回 null
 * @param raw 路由查询参数原始值
 * @returns 数值id
 */
function parseRouteId(raw: string | number | null | undefined): number | null {
  if (raw === null || raw === undefined || raw === '') {
    return null
  }
  const parsed = Number(raw)
  return Number.isFinite(parsed) ? parsed : null
}

const route = useRoute()
const router = useRouter()

// 场景识别：文档列表统一传 prtId，按上级 id 末两位判断类型（14 知识库 / 16 知识图谱）
// 路由原始文本，上传组件透传展示用
const prtId = computed<string | undefined>(() => {
  const raw = route.query.prtId
  const text = Array.isArray(raw) ? raw[0] : raw
  return text ?? undefined
})
// 接口消费用数值 prtId
const numericPrtId = computed<number | null>(() => parseRouteId(prtId.value))
const isGraph = computed<boolean>(() => String(prtId.value ?? '').endsWith('16'))

// 头部标题图标与文本
const parentName = ref<string>('')
const headerIcon = computed(() => isGraph.value ? Connection : Collection)
const headerTitle = computed<string>(() => parentName.value || (isGraph.value ? '知识图谱文档' : '知识库文档'))

// 文档列表查询
const documentQuery = ref<DocumentQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  prtId: undefined
})
const documentList = ref<DocumentResult[]>([])
const total = ref<number>(0)
const pageSizes = [30, 50, 100]

// 文档修改表单
const documentFormVisible = ref<boolean>(false)
const documentFormTitle = ref<string>('')
const documentFormRef = ref<FormInstance | null>(null)
const documentForm = ref<DocumentForm>({
  id: undefined,
  name: undefined,
  ext: undefined,
  sizeStr: undefined,
  ownerName: undefined,
  kbName: undefined,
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

// 批量操作相关
const selectedIds = ref<number[]>([])
const tableRef = ref<{ clearSelection: () => void } | null>(null)

// 文档分类树
const categoryTree = ref<DocumentCategoryTreeNode[]>([])
const categoryTreeRef = ref<TreeInstance | null>(null)
const categoryMode = ref<'all' | 'category'>('all')
const currentCategoryId = ref<number | null>(null)
const currentCategoryName = ref<string>('')
const categoryEditVisible = ref<boolean>(false)
const categoryEditNode = ref<DocumentCategoryTreeNode | null>(null)
const categoryDefaultPrtId = ref<number>(0)
const zipImportVisible = ref<boolean>(false)
const moveVisible = ref<boolean>(false)
const moveCategoryId = ref<number | undefined>(undefined)

// 分类操作入口开关，无任何分类管理权限时隐藏更多气泡
const hasCategoryOps = computed<boolean>(() => checkPermi('dms:category:create')
    || checkPermi('dms:category:update')
    || checkPermi('dms:category:delete'))

// 上传默认归档分类：仅树选中具体分类时携带
const uploadCategoryId = computed<number | undefined>(() => {
  return categoryMode.value === 'category' ? currentCategoryId.value ?? undefined : undefined
})
const uploadCategoryName = computed<string | undefined>(() => {
  return categoryMode.value === 'category' && currentCategoryName.value ? currentCategoryName.value : undefined
})

// 路由参数变化时重新加载
watch(prtId, () => {
  documentQuery.value.prtId = numericPrtId.value ?? undefined
  resetCategoryFilter()
  loadParentDetail()
  loadCategoryTree()
  handleGetDocumentList()
}, { immediate: true })

/**
 * 加载所属知识库 / 知识图谱详情，用于头部标题展示
 */
function loadParentDetail(): void {
  const id = numericPrtId.value
  if (id === null) {
    parentName.value = ''
    return
  }
  if (isGraph.value) {
    queryGraphDetailAPI({ id }).then(res => {
      if (isOk(res) && res.data) {
        parentName.value = res.data.name || ''
      }
    })
  } else {
    queryKnowledgeDetailAPI({ id }).then(res => {
      if (isOk(res) && res.data) {
        parentName.value = res.data.name || ''
      }
    })
  }
}

/**
 * 返回上一层
 */
function handleBack(): void {
  router.back();
}

/**
 * 查询文档列表（按当前知识库 / 知识图谱过滤）
 */
function handleGetDocumentList(): void {
  documentQuery.value.prtId = numericPrtId.value ?? undefined
  pageDocumentListAPI(documentQuery.value).then(res => {
    if (!isOk(res)) return
    documentList.value = res.data.rows || []
    total.value = res.data.total
  })
}

/**
 * 重置查询条件，同时清空分类过滤
 */
function handleResetDocumentQuery(): void {
  documentQuery.value.pageNo = 1
  documentQuery.value.pageSize = 30
  documentQuery.value.name = undefined
  resetCategoryFilter()
  categoryTreeRef.value?.setCurrentKey(null)
  handleGetDocumentList()
}

/**
 * 分页变更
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
 * 提交文档修改表单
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
      ElMessage.success('文档修改成功')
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
  documentForm.value.kbName = undefined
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
 * 打开修改文档表单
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
    // 后端 DocumentResult 无 kbName 字段（父名称为 prtName），与原页面行为一致读空值
    documentForm.value.kbName = (res.data as DocumentResult & { kbName?: string }).kbName
    documentForm.value.createdDt = res.data.createdDt
    documentForm.value.updatedByName = res.data.updatedByName
    documentForm.value.updatedDt = res.data.updatedDt
    documentFormTitle.value = '修改文档'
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
 * 是否支持在线编辑的文档
 * @param row 文档行数据
 */
function isEditableDocument(row: DocumentResult): boolean {
  const category = getDocumentCategory(row.ext)
  return category === DOCUMENT_CATEGORY.MARKDOWN || category === DOCUMENT_CATEGORY.TXT
      || category === DOCUMENT_CATEGORY.WORD || category === DOCUMENT_CATEGORY.EXCEL || category === DOCUMENT_CATEGORY.PPT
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
 * 打开文档对应的知识图谱详情页（新开标签页，仅图谱文档场景）
 * @param docId 文档 ID
 */
function handleOpenGraphDetail(docId: number | undefined): void {
  if (docId == null) return
  const { href } = router.resolve({ path: '/graph/detail', query: { docId } })
  window.open(href, '_blank')
}

/**
 * 表格选择变化
 * @param selection 已勾选行
 */
function handleSelectionChange(selection: DocumentResult[]): void {
  selectedIds.value = selection.map(item => item.id).filter((id): id is number => id != null)
}

/**
 * 加载归属对象下的分类树
 */
function loadCategoryTree(): void {
  const ownerId = numericPrtId.value
  if (ownerId === null) {
    categoryTree.value = []
    return
  }
  queryDocumentCategoryTreeAPI(ownerId).then(res => {
    if (!isOk(res)) return
    categoryTree.value = res.data || []
  })
}

/**
 * 清空分类过滤，回到全部文档
 */
function resetCategoryFilter(): void {
  categoryMode.value = 'all'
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
  categoryTreeRef.value?.setCurrentKey(null)
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 点击分类节点，按分类码前缀穿透查询子树文档
 * @param data 分类节点
 */
function handleCategoryNodeClick(data: DocumentCategoryTreeNode): void {
  categoryMode.value = 'category'
  currentCategoryId.value = data.id
  currentCategoryName.value = data.name ?? ''
  documentQuery.value.onlyUncategorized = undefined
  documentQuery.value.categoryCode = data.code
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 打开根分类新增抽屉
 */
function handleCreateRootCategory(): void {
  categoryEditNode.value = null
  categoryDefaultPrtId.value = 0
  categoryEditVisible.value = true
}

/**
 * 分类节点操作命令
 * @param command 命令标识
 * @param data 分类节点
 */
function handleCategoryCommand(command: string, data: DocumentCategoryTreeNode): void {
  if (command === 'child') {
    categoryEditNode.value = null
    categoryDefaultPrtId.value = data.id
    categoryEditVisible.value = true
    return
  }
  if (command === 'edit') {
    categoryEditNode.value = data
    categoryEditVisible.value = true
    return
  }
  if (command === 'delete') {
    ElMessageBox.confirm(`是否确定删除分类「${data.name ?? ''}」？存在子分类或文档时不允许删除`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      deleteDocumentCategoryAPI({ id: data.id }).then(res => {
        if (!isOk(res)) return
        ElMessage.success('分类删除成功')
        // 删除的分类正被选中时回到全部
        if (currentCategoryId.value === data.id) {
          resetCategoryFilter()
        }
        handleCategoryChanged()
      })
    }).catch(() => {})
  }
}

/**
 * 分类树或列表变动后统一刷新，文档上传/移动/导入成功回调
 */
function handleCategoryChanged(): void {
  loadCategoryTree()
  handleGetDocumentList()
}

/**
 * 打开压缩包导入抽屉
 */
function handleOpenZipImport(): void {
  zipImportVisible.value = true
}

/**
 * 打开移动到分类抽屉
 */
function handleOpenMoveDialog(): void {
  if (selectedIds.value.length === 0) return
  moveCategoryId.value = undefined
  moveVisible.value = true
}

/**
 * 关闭移动抽屉并复位选择
 */
function handleCloseMove(): void {
  moveCategoryId.value = undefined
  moveVisible.value = false
}

/**
 * 提交批量移动分类
 */
function handleSubmitMove(): void {
  if (!moveCategoryId.value || moveCategoryId.value <= 0) {
    ElMessage.warning('请选择目标分类')
    return
  }
  const targetId = moveCategoryId.value
  batchMoveDocumentAPI(selectedIds.value, targetId).then(res => {
    if (!isOk(res)) return
    ElMessage.success('移动成功')
    selectedIds.value = []
    tableRef.value?.clearSelection()
    handleCloseMove()
    handleCategoryChanged()
  })
}

/**
 * 批量删除
 */
function handleBatchDelete(): void {
  ElMessageBox.confirm(`确定要删除选中的 ${selectedIds.value.length} 个文档吗？`, '确认删除', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    batchDeleteDocumentAPI(selectedIds.value).then(res => {
      // 失败分支需读取 message，保留内联判断不用 isOk
      if (res && res.code === 200) {
        ElMessage.success('删除成功')
        selectedIds.value = []
        handleGetDocumentList()
      } else {
        ElMessage.error((res && res.message) || '删除失败')
      }
    })
  }).catch(() => {})
}

/**
 * 批量重置事件
 */
function handleBatchEvent(): void {
  ElMessageBox.confirm(`确定要重置选中的 ${selectedIds.value.length} 个文档的事件吗？`, '确认重置事件', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    batchResetDocumentEventAPI(selectedIds.value).then(res => {
      // 失败分支需读取 message，保留内联判断不用 isOk
      if (res && res.code === 200) {
        ElMessage.success('重置事件成功')
        selectedIds.value = []
      } else {
        ElMessage.error((res && res.message) || '重置事件失败')
      }
    })
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.kd-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
}

.kd-header-left {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.kd-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 18px;
  font-weight: 700;
  color: $color-text-primary;
}

.kd-header-icon {
  font-size: 22px;
  color: $color-primary;
}

.kd-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.document-name-link {
  color: $color-text-primary;
  transition: color $transition-fast;
  &:hover {
    color: $color-primary;
  }
}

.kd-body {
  display: flex;
  gap: $spacing-lg;
  align-items: flex-start;
}

.category-pane {
  width: 240px;
  flex-shrink: 0;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
  padding: $spacing-md;
}

.category-pane-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding: $spacing-xs $spacing-sm $spacing-sm;
}

.category-pane-title {
  font-size: 13px;
  font-weight: 600;
  color: $color-text-secondary;
}

.category-tree-box {
  display: flex;
  flex-direction: column;
  gap: 2px;
  height: calc(100vh - 260px);
  overflow-y: auto;
}

.category-virtual-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-sm;
  border-radius: $border-radius-md;
  cursor: pointer;
  font-size: 13px;
  color: $color-text-primary;
  transition: $transition-fast;
  border: 1px solid transparent;

  &:hover {
    background-color: $color-primary-soft;
  }

  &.category-virtual-item-active {
    background-color: $color-primary-light;
    border-color: $color-primary;
    color: $color-primary;
  }
}

.category-node {
  display: flex;
  align-items: center;
  gap: 4px;
  width: 100%;
  min-width: 0;
  padding-right: 4px;
  font-size: 13px;
}

.category-node-icon {
  flex-shrink: 0;
  color: $color-primary;
}

.category-node-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-node-count {
  flex-shrink: 0;
  font-size: 11px;
  color: $color-text-placeholder;
}

.category-node-more {
  display: none;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: $border-radius-sm;
  color: $color-text-secondary;
  cursor: pointer;
  flex-shrink: 0;

  &:focus,
  &:focus-visible {
    outline: none;
  }
}

:deep(.el-tree-node__content:hover) .category-node-more {
  display: flex;
}

.category-node-more:hover {
  background-color: $color-primary-light;
  color: $color-primary;
}

.kd-main {
  flex: 1;
  min-width: 0;
}

// 行内快捷操作：hover 该行时才显示
.row-actions {
  display: flex;
  justify-content: center;
  opacity: 0;
  transition: opacity $transition-fast;
}

:deep(.el-table__row:hover) .row-actions {
  opacity: 1;
}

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
</style>
