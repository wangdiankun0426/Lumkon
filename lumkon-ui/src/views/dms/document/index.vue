<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="kd-header">
      <div class="kd-header-left">
        <el-button v-if="!isLibrary" text @click="handleBack">
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
        <el-divider v-if="!isLibrary" direction="vertical" />
        <!-- 资料库左上角共享库与个人库切换，默认共享库 -->
        <div v-if="isLibrary" class="kd-library-switch" role="tablist" aria-label="资料库类型切换">
          <button
              type="button"
              role="tab"
              class="kd-library-switch-item"
              :class="{ 'kd-library-switch-item-active': libraryMode === 'shared' }"
              :aria-selected="libraryMode === 'shared'"
              @click="libraryMode = 'shared'"
          >
            <span class="kd-library-switch-icon"><el-icon><SharedLibrary /></el-icon></span>
            <span class="kd-library-switch-text">
              <span class="kd-library-switch-label">共享库</span>
              <span class="kd-library-switch-desc">租户共享文档</span>
            </span>
          </button>
          <button
              type="button"
              role="tab"
              class="kd-library-switch-item"
              :class="{ 'kd-library-switch-item-active': libraryMode === 'personal' }"
              :aria-selected="libraryMode === 'personal'"
              @click="libraryMode = 'personal'"
          >
            <span class="kd-library-switch-icon"><el-icon><PersonalLibrary /></el-icon></span>
            <span class="kd-library-switch-text">
              <span class="kd-library-switch-label">个人库</span>
              <span class="kd-library-switch-desc">我的文档</span>
            </span>
          </button>
        </div>
        <div class="kd-header-title-wrap">
          <div class="kd-header-title">
            {{ headerTitle }}
          </div>
          <div class="kd-header-subtitle">{{ headerSubtitle }}</div>
        </div>
      </div>
      <div class="kd-header-right">
        <el-input
            v-model="documentQuery.name"
            placeholder="搜索文档名称"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @input="handleSearchDocument"
        />
        <el-button v-if="hasDmsPermi('dms:upload:create')" type="primary" @click="handleUploadDocument">
          <el-icon style="margin-right: 4px"><DocumentAdd /></el-icon>上传文档
        </el-button>
        <el-button v-if="hasDmsPermi('dms:upload:importZip')" type="primary" plain @click="handleOpenZipImport">
          <el-icon style="margin-right: 4px"><FolderAdd /></el-icon>压缩包导入
        </el-button>
      </div>
    </div>
    <!-- 主体：左分类树 + 右文档列表 -->
    <div class="kd-body">
      <!-- 左侧文档分类树 -->
      <div class="kd-category-pane">
        <div class="kd-category-pane-title-row">
          <div class="kd-category-pane-title">文档分类</div>
          <el-button v-if="hasDmsPermi('dms:category:create')" type="primary" size="small" @click="handleCreateRootCategory">
            <el-icon><Plus /></el-icon>新增分类
          </el-button>
        </div>
        <div class="kd-category-tree-box">
          <div
              class="kd-category-virtual-item"
              :class="{ 'kd-category-virtual-item-active': categoryMode === 'all' }"
              @click="handleSelectAllDocuments"
          >
            <el-icon class="kd-category-node-icon"><Grid /></el-icon>全部文档
          </div>
          <div
              v-if="isSharedLibrary"
              class="kd-category-virtual-item"
              :class="{ 'kd-category-virtual-item-active': categoryMode === 'favorite' }"
              @click="handleSelectFavoriteDocuments"
          >
            <el-icon class="kd-category-node-icon kd-category-favorite-icon"><StarFilled /></el-icon>我的收藏
          </div>
          <el-tree
              ref="categoryTreeRef"
              :data="categoryTree"
              node-key="id"
              highlight-current
              :expand-on-click-node="false"
              :default-expanded-keys="expandedCategoryKeys"
              :props="{ children: 'children', label: 'name' }"
              @node-click="handleCategoryNodeClick"
              @node-expand="handleCategoryNodeExpand"
              @node-collapse="handleCategoryNodeCollapse"
          >
            <template #default="{ data }">
              <div class="kd-category-node">
                <el-icon class="kd-category-node-icon kd-category-folder-icon"><FolderOpened /></el-icon>
                <div v-if="data.id === editingNodeId" class="kd-category-inline-edit" @click.stop>
                  <el-input
                      ref="inlineInputRef"
                      v-model="editingName"
                      size="small"
                      maxlength="64"
                      placeholder="请输入分类名称"
                      @keyup.enter="submitCategoryRename"
                      @keyup.esc="cancelCategoryRename"
                  />
                  <el-button link type="primary" @click="submitCategoryRename">
                    <el-icon><Check /></el-icon>
                  </el-button>
                  <el-button link @click="cancelCategoryRename">
                    <el-icon><Close /></el-icon>
                  </el-button>
                </div>
                <div v-else-if="data.id === NEW_CATEGORY_NODE_ID" class="kd-category-inline-edit" @click.stop>
                  <el-input
                      ref="inlineInputRef"
                      v-model="creatingName"
                      size="small"
                      maxlength="64"
                      :placeholder="creatingParentId === 0 ? '请输入分组名称' : '请输入子分类名称'"
                      @keyup.enter="submitCategoryCreate"
                      @keyup.esc="cancelCategoryCreate"
                  />
                  <el-button link type="primary" @click="submitCategoryCreate">
                    <el-icon><Check /></el-icon>
                  </el-button>
                  <el-button link @click="cancelCategoryCreate">
                    <el-icon><Close /></el-icon>
                  </el-button>
                </div>
                <span v-else class="kd-category-node-label">{{ data.name }}</span>
                <el-dropdown
                    v-if="hasCategoryOps && data.id !== NEW_CATEGORY_NODE_ID && data.id !== editingNodeId"
                    trigger="hover"
                    @command="(command: string) => handleCategoryCommand(command, data)"
                >
                  <span class="kd-category-node-more" @click.stop>
                    <el-icon><MoreFilled /></el-icon>
                  </span>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item v-if="hasDmsPermi('dms:category:create')" command="child">
                        <el-icon><FolderAdd /></el-icon>新增分类
                      </el-dropdown-item>
                      <el-dropdown-item v-if="hasDmsPermi('dms:category:update')" command="edit">
                        <el-icon><Edit /></el-icon>重命名
                      </el-dropdown-item>
                      <el-dropdown-item v-if="hasDmsPermi('dms:category:delete')" command="delete">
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
          height="calc(100vh - 240px)"
          :data="documentList"
      >
        <el-table-column prop="id" label="编号" width="80" align="center"/>
        <el-table-column prop="name" label="名称" min-width="300px" align="left">
          <template #default="scope">
            <div class="document-name-cell">
              <DocumentIcon :ext="scope.row.ext" />
              <el-link
                  class="document-name-link"
                  underline="never"
                  :title="scope.row.name"
                  @click="handlePreviewDocument(scope.row)"
              >
                {{ scope.row.name }}
              </el-link>
              <el-tag class="document-version-tag" size="small" type="info">V{{ scope.row.versionNo }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="" :width="isGraph ? 620 : 560" align="center">
          <template #default="scope">
            <div class="row-actions">
              <el-button v-if="isSharedLibrary && hasDmsPermi('dms:document:query')" :type="scope.row.favorite ? 'warning' : 'info'" text @click="handleToggleFavorite(scope.row)">
                <el-icon><StarFilled v-if="scope.row.favorite" /><Star v-else /></el-icon>
                <span style="font-size: 12px; font-weight: 400">{{ scope.row.favorite ? '取消收藏' : '收藏' }}</span>
              </el-button>
              <el-button v-if="isGraph" type="primary" text @click="handleOpenGraphDetail(scope.row.id)">
                <el-icon><Connection /></el-icon>
                <span style="font-size: 12px; font-weight: 400">图谱</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:event:detail')" type="success" text @click="handleDocumentEvent(scope.row.id)">
                <el-icon><HelpFilled /></el-icon>
                <span style="font-size: 12px; font-weight: 400">事件</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:version:query')" type="warning" text @click="handleDocumentVersion(scope.row.id)">
                <el-icon><Files /></el-icon>
                <span style="font-size: 12px; font-weight: 400">版本</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:chunk:query')" type="primary" text @click="handleOpenChunkPage(scope.row.id)">
                <el-icon><Grid /></el-icon>
                <span style="font-size: 12px; font-weight: 400">分块</span>
              </el-button>
              <el-button v-if="checkPermi('form:form:query')" type="info" text @click="handleDocumentMetadata(scope.row.id)">
                <el-icon><Tickets /></el-icon>
                <span style="font-size: 12px; font-weight: 400">元数据</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:upload:create')" type="primary" text @click="handleUploadNewVersion(scope.row)">
                <el-icon><Upload /></el-icon>
                <span style="font-size: 12px; font-weight: 400">签入</span>
              </el-button>
              <el-button v-if="isEditableDocument(scope.row) && hasDmsPermi('dms:document:update')" type="warning" text @click="handleEditDocument(scope.row)">
                <el-icon><EditPen /></el-icon>
                <span style="font-size: 12px; font-weight: 400">编辑</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:document:update')" type="success" text @click="handleOpenUpdateDocumentForm(scope.row)">
                <el-icon><Edit /></el-icon>
                <span style="font-size: 12px; font-weight: 400">重命名</span>
              </el-button>
              <el-button v-if="hasDmsPermi('dms:document:delete')" type="danger" text @click="handleDeleteDocument(scope.row.id)">
                <el-icon><Delete /></el-icon>
                <span style="font-size: 12px; font-weight: 400">删除</span>
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sizeStr" label="大小" align="center"/>
        <el-table-column prop="ownerName" label="所有者" width="160" align="center" />
        <el-table-column prop="createdDt" label="创建时间" width="160" align="center"/>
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
        <el-form-item v-if="!isLibrary" :label="isGraph ? '所属知识图谱' : '所属知识库'" prop="kbName">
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
      <form-tip :warn-tips="['重命名不会影响文件本身，但会影响检索关键词匹配，请谨慎操作。']"/>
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
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules, InputInstance, TreeInstance } from 'element-plus'
import {
  pageDocumentListAPI, updateDocumentAPI, queryDocumentDetailAPI, deleteDocumentAPI,
  favoriteDocumentAPI, unfavoriteDocumentAPI,
  type DocumentQuery, type DocumentResult, type DocumentSaveParams
} from '@/api/dms/document'
import {
  queryDocumentCategoryTreeAPI, createDocumentCategoryAPI, updateDocumentCategoryAPI,
  deleteDocumentCategoryAPI, type DocumentCategoryTreeNode
} from '@/api/dms/documentCategory'
import { checkPermi } from '@/utils/permissionUtil'
import ZipImportDrawer from './ZipImportDrawer.vue'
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
  ArrowLeft, Connection, Search, DocumentAdd,
  HelpFilled, Grid, Edit, Delete, Tickets, Files, Upload, EditPen,
  Plus, FolderOpened, FolderAdd, MoreFilled, Check, Close, Star, StarFilled
} from '@element-plus/icons-vue'
import PersonalLibrary from '@/assets/icons/personalLibrary.vue'
import SharedLibrary from '@/assets/icons/sharedLibrary.vue'
import { getFileType, isOfficeEditable, FILE_TYPE } from '@/utils/documentUtil'

/**
 * 文档重命名表单本地类型，sizeStr/kbName 等为只读展示字段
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

// 归属对象类型取值，对齐后端 ObjectTypeEnum
const BASE_TYPE_USER = 1
const BASE_TYPE_TENANT = 3

/**
 * 组件入参，资料库场景由首页传入，共享库与个人库切换
 */
interface Props {
  /**
   * 是否资料库场景
   */
  library?: boolean;

  /**
   * 个人库归属用户id
   */
  ownerId?: number | string | null;

  /**
   * 共享库归属租户id
   */
  tenantId?: number | string | null;
}

const props = withDefaults(defineProps<Props>(), {
  library: false,
  ownerId: null,
  tenantId: null,
})

const route = useRoute()
const router = useRouter()

// 资料库由调用方标记，其余入口按 prtId 末两位判断知识库(14)/知识图谱(16)
const isLibrary = computed<boolean>(() => props.library)
// 资料库视图，默认共享库
const libraryMode = ref<string>('shared')
// 仅共享库展示收藏入口
const isSharedLibrary = computed<boolean>(() => isLibrary.value && libraryMode.value === 'shared')
// 资料库归属对象id：共享库取租户id，个人库取用户id
const libraryBaseId = computed<number | null>(() => {
  const raw = libraryMode.value === 'shared' ? props.tenantId : props.ownerId
  return raw == null ? null : parseRouteId(String(raw))
})
// 资料库归属对象类型：共享库为租户，个人库为用户
const libraryBaseType = computed<number>(() => libraryMode.value === 'shared' ? BASE_TYPE_TENANT : BASE_TYPE_USER)
// 上传组件透传展示用；资料库取切换后的归属对象，其余入口取路由参数
const prtId = computed<string | undefined>(() => {
  if (isLibrary.value) {
    return libraryBaseId.value == null ? undefined : String(libraryBaseId.value)
  }
  const raw = route.query.prtId
  const text = Array.isArray(raw) ? raw[0] : raw
  return text ?? undefined
})
// 接口消费用数值 prtId
const numericPrtId = computed<number | null>(() => {
  if (isLibrary.value) {
    return libraryBaseId.value
  }
  return parseRouteId(prtId.value)
})
const isGraph = computed<boolean>(() => !isLibrary.value && String(prtId.value ?? '').endsWith('16'))

// 头部标题图标与文本
const parentName = ref<string>('')
const headerTitle = computed<string>(() => {
  if (isLibrary.value) {
    return '资料库'
  }
  return parentName.value || (isGraph.value ? '知识图谱文档' : '知识库文档')
})
const headerSubtitle = computed<string>(() => {
  if (isLibrary.value) {
    return libraryMode.value === 'shared' ? '浏览与管理租户共享文档' : '管理我的个人文档'
  }
  return isGraph.value ? '浏览与管理知识图谱文档' : '浏览与管理知识库文档'
})

// 文档列表查询
const documentQuery = ref<DocumentQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  baseId: undefined
})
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

// 文档分类树
const categoryTree = ref<DocumentCategoryTreeNode[]>([])
const categoryTreeRef = ref<TreeInstance | null>(null)
const expandedCategoryKeys = ref<number[]>([])
const categoryMode = ref<'all' | 'category' | 'favorite'>('all')
const currentCategoryId = ref<number | null>(null)
const currentCategoryName = ref<string>('')
const creatingParentId = ref<number | null>(null)
const creatingName = ref<string>('')
const editingNodeId = ref<number | null>(null)
const editingName = ref<string>('')
const inlineInputRef = ref<InputInstance | null>(null)
const inlineSubmitting = ref<boolean>(false)
const zipImportVisible = ref<boolean>(false)

// 树中临时新增节点的固定标识，不参与文档筛选
const NEW_CATEGORY_NODE_ID = -1

// 分类操作入口开关，无任何分类管理权限时隐藏更多气泡
const hasCategoryOps = computed<boolean>(() => hasDmsPermi('dms:category:create')
    || hasDmsPermi('dms:category:update')
    || hasDmsPermi('dms:category:delete'))

/**
 * 场景感知的文档权限判断，资料库共享库与个人库统一使用 my 权限
 * @param perm 知识库/图谱管理权限串
 * @returns 当前场景是否具备该操作权限
 */
function hasDmsPermi(perm: string): boolean {
  if (!isLibrary.value) {
    return checkPermi(perm)
  }
  const parts = perm.split(':')
  const domain = parts[1] ?? ''
  const action = parts[2] ?? ''
  const personalDomain = 'my' + domain.charAt(0).toUpperCase() + domain.slice(1)
  return checkPermi('dms:' + personalDomain + ':' + action)
}

// 上传默认归档分类：仅树选中具体分类时携带
const uploadCategoryId = computed<number | undefined>(() => {
  return categoryMode.value === 'category' ? currentCategoryId.value ?? undefined : undefined
})
const uploadCategoryName = computed<string | undefined>(() => {
  return categoryMode.value === 'category' && currentCategoryName.value ? currentCategoryName.value : undefined
})

// 场景、库类型或归属参数变化时重新加载，资料库等待用户信息就绪后再查询
watch(() => [isLibrary.value, numericPrtId.value] as const, () => {
  if (isLibrary.value && numericPrtId.value === null) {
    documentList.value = []
    total.value = 0
    return
  }
  documentQuery.value.pageNo = 1
  documentQuery.value.baseId = numericPrtId.value ?? undefined
  documentQuery.value.baseType = isLibrary.value ? libraryBaseType.value : undefined
  resetCategoryFilter()
  expandedCategoryKeys.value = []
  loadParentDetail()
  loadCategoryTree()
  handleGetDocumentList()
}, { immediate: true })

/**
 * 加载所属知识库 / 知识图谱详情，用于头部标题展示
 */
function loadParentDetail(): void {
  const id = numericPrtId.value
  if (isLibrary.value || id === null) {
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
  if (isLibrary.value && numericPrtId.value === null) {
    documentList.value = []
    total.value = 0
    return
  }
  documentQuery.value.baseId = numericPrtId.value ?? undefined
  documentQuery.value.baseType = isLibrary.value ? libraryBaseType.value : undefined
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
 * 切换文档收藏状态，收藏视图下取消收藏后刷新列表
 * @param row 文档行数据
 */
function handleToggleFavorite(row: DocumentResult): void {
  if (row.id == null) {
    return
  }
  const requestApi = row.favorite ? unfavoriteDocumentAPI : favoriteDocumentAPI
  requestApi({ docId: row.id }).then(res => {
    if (!isOk(res)) return
    row.favorite = !row.favorite
    if (row.favorite) {
      ElMessage.success('收藏成功')
      return
    }
    ElMessage.success('已取消收藏')
    if (categoryMode.value === 'favorite') {
      handleGetDocumentList()
    }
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
    // 后端 DocumentResult 无 kbName 字段（父名称为 prtName），与原页面行为一致读空值
    documentForm.value.kbName = (res.data as DocumentResult & { kbName?: string }).kbName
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
 * 打开文档对应的知识图谱详情页（新开标签页，仅图谱文档场景）
 * @param docId 文档 ID
 */
function handleOpenGraphDetail(docId: number | undefined): void {
  if (docId == null) return
  const { href } = router.resolve({ path: '/graph/detail', query: { docId } })
  window.open(href, '_blank')
}

/**
 * 加载归属对象下的分类树
 * @returns 加载完成后的Promise
 */
function loadCategoryTree(): Promise<void> {
  const baseId = numericPrtId.value
  if (baseId === null) {
    categoryTree.value = []
    return Promise.resolve()
  }
  return queryDocumentCategoryTreeAPI(baseId).then(res => {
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
  documentQuery.value.favorite = undefined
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
 * 选中我的收藏，仅查询当前用户收藏的文档
 */
function handleSelectFavoriteDocuments(): void {
  resetCategoryFilter()
  categoryTreeRef.value?.setCurrentKey(null)
  categoryMode.value = 'favorite'
  documentQuery.value.favorite = true
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 点击分类节点，按分类码前缀穿透查询子树文档
 * @param data 分类节点
 */
function handleCategoryNodeClick(data: DocumentCategoryTreeNode): void {
  if (data.id === NEW_CATEGORY_NODE_ID) {
    return
  }
  categoryMode.value = 'category'
  currentCategoryId.value = data.id
  currentCategoryName.value = data.name ?? ''
  documentQuery.value.onlyUncategorized = undefined
  documentQuery.value.favorite = undefined
  documentQuery.value.categoryCode = data.code
  documentQuery.value.pageNo = 1
  handleGetDocumentList()
}

/**
 * 顶部新增分类，在根级插入输入框
 */
function handleCreateRootCategory(): void {
  startCategoryCreate(0)
}

/**
 * 分类节点操作命令
 * @param command 命令标识
 * @param data 分类节点
 */
function handleCategoryCommand(command: string, data: DocumentCategoryTreeNode): void {
  if (command === 'child') {
    startCategoryCreate(data.id)
    return
  }
  if (command === 'edit') {
    startCategoryRename(data)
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
        expandedCategoryKeys.value = expandedCategoryKeys.value.filter(id => id !== data.id)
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
 * 记录展开的分类节点，刷新树后保持展开状态
 * @param data 分类节点
 */
function handleCategoryNodeExpand(data: DocumentCategoryTreeNode): void {
  if (!expandedCategoryKeys.value.includes(data.id)) {
    expandedCategoryKeys.value = [...expandedCategoryKeys.value, data.id]
  }
}

/**
 * 移除已收起的分类节点
 * @param data 分类节点
 */
function handleCategoryNodeCollapse(data: DocumentCategoryTreeNode): void {
  expandedCategoryKeys.value = expandedCategoryKeys.value.filter(id => id !== data.id)
}

/**
 * 在指定父级下插入新增分类输入节点
 * @param parentId 父分类id，根传0
 */
function startCategoryCreate(parentId: number): void {
  cancelCategoryRename()
  cancelCategoryCreate()
  creatingParentId.value = parentId
  creatingName.value = ''
  const newNode: DocumentCategoryTreeNode = { id: NEW_CATEGORY_NODE_ID, name: '', prtId: parentId }
  if (parentId === 0) {
    categoryTree.value = [newNode, ...categoryTree.value]
    focusInlineInput()
    return
  }
  categoryTree.value = insertCategoryNode(categoryTree.value, parentId, newNode)
  nextTick(() => {
    categoryTreeRef.value?.getNode(parentId)?.expand()
    focusInlineInput()
  })
}

/**
 * 在树中指定节点下插入新节点
 * @param nodes 分类树
 * @param parentId 父分类id
 * @param newNode 新节点
 * @returns 插入后的分类树
 */
function insertCategoryNode(nodes: DocumentCategoryTreeNode[], parentId: number, newNode: DocumentCategoryTreeNode): DocumentCategoryTreeNode[] {
  return nodes.map(node => {
    if (node.id === parentId) {
      return { ...node, children: [newNode, ...(node.children ?? [])] }
    }
    if (node.children && node.children.length > 0) {
      return { ...node, children: insertCategoryNode(node.children, parentId, newNode) }
    }
    return node
  })
}

/**
 * 聚焦当前内联输入框
 */
function focusInlineInput(): void {
  nextTick(() => inlineInputRef.value?.focus())
}

/**
 * 取消新增分类并移除临时节点
 */
function cancelCategoryCreate(): void {
  if (creatingParentId.value === null) {
    return
  }
  categoryTree.value = removeCategoryNewNode(categoryTree.value)
  creatingParentId.value = null
  creatingName.value = ''
}

/**
 * 递归移除树中的新增分类临时节点
 * @param nodes 分类树
 * @returns 移除后的分类树
 */
function removeCategoryNewNode(nodes: DocumentCategoryTreeNode[]): DocumentCategoryTreeNode[] {
  return nodes
      .filter(node => node.id !== NEW_CATEGORY_NODE_ID)
      .map(node => node.children ? { ...node, children: removeCategoryNewNode(node.children) } : node)
}

/**
 * 提交新增分类
 */
function submitCategoryCreate(): void {
  if (inlineSubmitting.value) {
    return
  }
  const name = creatingName.value.trim()
  const parentId = creatingParentId.value
  const baseId = numericPrtId.value
  if (parentId === null || baseId === null) {
    return
  }
  if (!name) {
    ElMessage.warning('请输入分类名称')
    return
  }
  inlineSubmitting.value = true
  createDocumentCategoryAPI({ baseId, name, prtId: parentId }).then(res => {
    if (!isOk(res)) {
      return
    }
    cancelCategoryCreate()
    ElMessage.success('分类新增成功')
    loadCategoryTree().then(() => {
      if (parentId !== 0) {
        categoryTreeRef.value?.getNode(parentId)?.expand()
      }
    })
  }).finally(() => {
    inlineSubmitting.value = false
  })
}

/**
 * 进入分类重命名状态
 * @param data 分类节点
 */
function startCategoryRename(data: DocumentCategoryTreeNode): void {
  cancelCategoryCreate()
  editingNodeId.value = data.id
  editingName.value = data.name ?? ''
  focusInlineInput()
}

/**
 * 提交分类重命名
 */
function submitCategoryRename(): void {
  if (inlineSubmitting.value) {
    return
  }
  const id = editingNodeId.value
  const name = editingName.value.trim()
  if (id === null) {
    return
  }
  if (!name) {
    ElMessage.warning('请输入分类名称')
    return
  }
  inlineSubmitting.value = true
  updateDocumentCategoryAPI({ id, name }).then(res => {
    if (!isOk(res)) {
      return
    }
    editingNodeId.value = null
    editingName.value = ''
    if (currentCategoryId.value === id) {
      currentCategoryName.value = name
    }
    ElMessage.success('分类重命名成功')
    handleCategoryChanged()
  }).finally(() => {
    inlineSubmitting.value = false
  })
}

/**
 * 取消分类重命名
 */
function cancelCategoryRename(): void {
  editingNodeId.value = null
  editingName.value = ''
}

/**
 * 分类树或列表变动后统一刷新，文档上传/导入成功回调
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

</script>

<style scoped lang="scss">
.kd-header {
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

.kd-header-left {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.kd-library-switch {
  display: flex;
  align-items: stretch;
  gap: $spacing-xs;
  flex-shrink: 0;
  padding: $spacing-xs;
  background-color: $el-fill-color-light;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
}

.kd-library-switch-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  min-width: 132px;
  padding: $spacing-sm $spacing-md;
  font-family: inherit;
  text-align: left;
  color: $color-text-secondary;
  cursor: pointer;
  background-color: transparent;
  border: 1px solid transparent;
  border-radius: $border-radius-md;
  transition: $transition-fast;

  &:hover {
    background-color: rgba($agent-theme-blue, 0.08);
  }

  &.kd-library-switch-item-active {
    color: $agent-theme-blue;
    background-color: $bg-card;
    border-color: $border-color-light;
    box-shadow: 0 4px 16px rgba($agent-theme-blue, 0.16);
  }
}

.kd-library-switch-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  flex-shrink: 0;
  font-size: 24px;
  background-color: $el-fill-color-light;
  border-radius: $border-radius-md;
  transition: $transition-fast;
}

.kd-library-switch-text {
  display: flex;
  flex-direction: column;
  line-height: $line-height-compact;
}

.kd-library-switch-label {
  font-size: 14px;
  font-weight: 600;
}

.kd-library-switch-desc {
  font-size: 12px;
  color: $color-text-placeholder;
  transition: $transition-fast;

  .kd-library-switch-item-active & {
    color: $color-text-secondary;
  }
}

.kd-header-title-wrap {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.kd-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.kd-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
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

.kd-body {
  display: flex;
  gap: $spacing-lg;
  align-items: flex-start;
}

.kd-category-pane {
  width: 240px;
  flex-shrink: 0;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
  padding: $spacing-md;
}

.kd-category-pane-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding: $spacing-xs $spacing-sm $spacing-sm;
}

.kd-category-pane-title {
  font-size: 13px;
  font-weight: 600;
  color: $color-text-secondary;
}

.kd-category-tree-box {
  display: flex;
  flex-direction: column;
  gap: 2px;
  height: calc(100vh - 260px);
  overflow-y: auto;
}

.kd-category-virtual-item {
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

  &.kd-category-virtual-item-active {
    background-color: $color-primary-light;
    border-color: $color-primary;
    color: $color-primary;
  }
}

.kd-category-node {
  display: flex;
  align-items: center;
  gap: 4px;
  width: 100%;
  min-width: 0;
  padding-right: 4px;
  font-size: 13px;
}

.kd-category-node-icon {
  flex-shrink: 0;
  color: $color-primary;
}

.kd-category-folder-icon {
  font-size: 18px;
  color: $el-color-warning;
}

.kd-category-favorite-icon {
  color: $el-color-warning;
}

:deep(.el-tree-node__content) {
  height: auto;
  min-height: 26px;
}

.kd-category-node-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kd-category-inline-edit {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 2px;
  min-width: 0;

  :deep(.el-input) {
    flex: 1;
    min-width: 0;
  }

  :deep(.el-input__wrapper) {
    min-height: 22px;
    padding: 0 $spacing-xs;
  }

  :deep(.el-input__inner) {
    height: 20px;
    line-height: 20px;
    font-size: 13px;
  }

  :deep(.el-button) {
    width: 18px;
    height: 18px;
    margin-left: 0;
    padding: 0;
  }
}

.kd-category-node-more {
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

:deep(.el-tree-node__content:hover) .kd-category-node-more {
  display: flex;
}

.kd-category-node-more:hover {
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
