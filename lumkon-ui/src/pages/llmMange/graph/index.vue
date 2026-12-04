<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="graph-header">
      <div class="graph-header-left">
        <div class="graph-header-title">
          知识图谱
        </div>
        <div class="graph-header-subtitle">浏览知识图谱的实体与关系 Schema，支撑图谱检索与问答</div>
      </div>
      <div class="graph-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索图谱名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['kg:graph:create']"
            type="primary"
            @click="handleOpenCreateForm"
        >
          <el-icon><Plus /></el-icon>新增知识图谱
        </el-button>
      </div>
    </div>

    <!-- 知识图谱卡片网格 -->
    <div
        class="graph-grid info-card-grid"
        v-if="graphList.length">
      <info-card
          v-for="item in graphList"
          :key="item.id"
          :icon="Graph"
          :title="item.name"
          :description="item.description"
          :disabled="item.status === 0"
          :actions="cardActions(item)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的知识图谱' : '暂无知识图谱'"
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
    <!-- 新增 / 修改 知识图谱表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="46%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
        destroy-on-close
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
              placeholder="请输入名称"
              maxlength="128"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="0"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="抽取模型"
            prop="extractModelId"
        >
          <el-select
              v-model="form.extractModelId"
              placeholder="请选择抽取模型"
              style="width: 100%"
              filterable
          >
            <el-option
                v-for="item in extractModelOptions"
                :key="item.id"
                :label="item.providerName + ' - ' + item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="块大小"
            prop="chunkSize"
        >
          <el-input-number
              v-model="form.chunkSize"
              :min="1"
              :max="10000"
              :step="100"
              controls-position="right"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="块重叠"
            prop="overlap"
        >
          <el-input-number
              v-model="form.overlap"
              :min="0"
              :max="1000"
              :step="50"
              controls-position="right"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="描述"
            prop="description"
        >
          <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              placeholder="请输入描述"
              maxlength="512"
              show-word-limit
          />
        </el-form-item>
        <el-divider content-position="left">实体类型 Schema</el-divider>
        <div class="schema-edit-wrapper">
          <el-table
              :data="form.entityTypeList"
              border
          >
            <el-table-column
                label="序号"
                type="index"
                width="60"
                align="center"
            />
            <el-table-column
                label="名称"
                min-width="140"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.name"
                    placeholder="请输入名称"
                    maxlength="64"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="识别描述"
                min-width="200"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.description"
                    placeholder="该类型的识别范围"
                    maxlength="200"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="命名规范"
                min-width="160"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.rule"
                    placeholder="实体命名要求"
                    maxlength="100"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="操作"
                width="80"
                align="center"
            >
              <template #default="{ $index }">
                <el-button
                    type="danger"
                    text
                    @click="handleRemoveEntityType($index)"
                >
                  <el-icon><Delete /></el-icon>
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button
              class="schema-add-btn"
              type="primary"
              plain
              size="small"
              @click="handleAddEntityType"
          >
            <el-icon><Plus /></el-icon>添加实体类型
          </el-button>
        </div>
        <el-divider content-position="left">关系类型 Schema</el-divider>
        <div class="schema-edit-wrapper">
          <el-table
              :data="form.relationTypeList"
              border
          >
            <el-table-column
                label="序号"
                type="index"
                width="60"
                align="center"
            />
            <el-table-column
                label="名称"
                min-width="130"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.name"
                    placeholder="请输入名称"
                    maxlength="64"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="头实体类型"
                min-width="130"
                align="center"
            >
              <template #default="{ row }">
                <el-select
                    v-model="row.headType"
                    placeholder="不限"
                    clearable
                    filterable
                    style="width: 100%"
                >
                  <el-option
                      v-for="name in entityTypeNameOptions"
                      :key="name"
                      :label="name"
                      :value="name"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column
                label="尾实体类型"
                min-width="130"
                align="center"
            >
              <template #default="{ row }">
                <el-select
                    v-model="row.tailType"
                    placeholder="不限"
                    clearable
                    filterable
                    style="width: 100%"
                >
                  <el-option
                      v-for="name in entityTypeNameOptions"
                      :key="name"
                      :label="name"
                      :value="name"
                  />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column
                label="识别描述"
                min-width="180"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.description"
                    placeholder="该关系的语义说明"
                    maxlength="200"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="命名规范"
                min-width="150"
                align="center"
            >
              <template #default="{ row }">
                <el-input
                    v-model="row.rule"
                    placeholder="关系命名要求"
                    maxlength="100"
                />
              </template>
            </el-table-column>
            <el-table-column
                label="操作"
                width="80"
                align="center"
            >
              <template #default="{ $index }">
                <el-button
                    type="danger"
                    text
                    @click="handleRemoveRelationType($index)"
                >
                  <el-icon><Delete /></el-icon>
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button
              class="schema-add-btn"
              type="primary"
              plain
              size="small"
              @click="handleAddRelationType"
          >
            <el-icon><Plus /></el-icon>添加关系类型
          </el-button>
        </div>
      </el-form>
      <form-tip
          class="schema-form-tip"
          :tips="[
            '名称为必填项，用于在知识图谱列表中标识与检索；',
            '抽取模型用于从文档中识别实体与它们之间的关系，建议选择语言类型模型；',
            '块大小决定每次送入模型抽取的文本长度，过大会超出模型上下文、过小会割裂语义；',
            '块重叠用于避免实体或关系正好落在块的边界被切断，通常取块大小的 10%~20%；',
            '实体类型与关系类型用于限定抽取结果中允许出现的类别，建议只保留业务真正关注的类型；',
            '实体类型的识别描述与命名规范会注入抽取提示词，类型越界的实体将被丢弃；',
            '关系类型的头尾实体类型限定关系方向与端点，留空表示不限，端点不匹配或方向倒置的关系将被丢弃；',
            '修改 Schema 后存量抽取结果不会自动更新，可执行重新抽取重建图谱；',
            '实体消解会调用模型判定同义实体并直接合并，建议避开文档入库时段；',
            '停用的知识图谱不会参与新文档的抽取。'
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
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageGraphListAPI,
  createGraphAPI,
  updateGraphAPI,
  deleteGraphAPI,
  rebuildGraphAPI,
  type KgGraphPageQuery,
  type KgGraphRow,
  type KgGraphSaveParams
} from '@/api/kg/graph'
import { resolveEntityAPI, type KgResolveReport } from '@/api/kg/entity'
import { pageModelListAPI, type ModelRow } from '@/api/llm/model'
import { isOk } from '@/types/api'
import { tryParseAs } from '@/utils/json'
import { Search, Plus, Delete } from '@element-plus/icons-vue'
import InfoCard from '@/components/InfoCard/index.vue'
import FormTip from '@/components/FormTip/index.vue'
import Graph from "@/assets/icons/graph.vue";

/**
 * 实体类型 schema 行，entityTypes JSON 数组元素消费形状
 */
interface EntityTypeRow {
  /**
   * 类型名称
   */
  name: string;

  /**
   * 识别描述
   */
  description?: string;

  /**
   * 命名规范
   */
  rule?: string;
}

/**
 * 关系类型 schema 行，relationTypes JSON 数组元素消费形状
 */
interface RelationTypeRow {
  /**
   * 关系名称
   */
  name: string;

  /**
   * 头实体类型
   */
  headType?: string;

  /**
   * 尾实体类型
   */
  tailType?: string;

  /**
   * 识别描述
   */
  description?: string;

  /**
   * 命名规范
   */
  rule?: string;
}

interface GraphCardRow extends KgGraphRow {
  /**
   * 解析后的实体类型列表
   */
  entityTypeList: EntityTypeRow[];

  /**
   * 解析后的关系类型列表
   */
  relationTypeList: RelationTypeRow[];
}

interface GraphForm {
  /**
   * 图谱id，修改时有值
   */
  id?: number;

  /**
   * 图谱名称
   */
  name: string;

  /**
   * 图谱描述
   */
  description: string;

  /**
   * 实体类型 schema JSON 串，提交前由列表序列化
   */
  entityTypes: string;

  /**
   * 关系类型 schema JSON 串，提交前由列表序列化
   */
  relationTypes: string;

  /**
   * 实体类型编辑列表
   */
  entityTypeList: EntityTypeRow[];

  /**
   * 关系类型编辑列表
   */
  relationTypeList: RelationTypeRow[];

  /**
   * 抽取模型id
   */
  extractModelId?: number;

  /**
   * 块大小
   */
  chunkSize: number;

  /**
   * 块重叠
   */
  overlap: number;

  /**
   * 状态，1启用 0停用
   */
  status: number;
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
   * 是否加载中
   */
  loading?: boolean;

  /**
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

const router = useRouter()

const graphList = ref<GraphCardRow[]>([])
const total = ref<number>(0)
const pageSizes = [15, 30, 50]
const keyword = ref<string>('')
// 分页查询条件
const query = ref<KgGraphPageQuery>({
  pageNo: 1,
  pageSize: 15,
})

let searchTimer: ReturnType<typeof setTimeout> | null = null

// 新增 / 修改 表单
const formVisible = ref<boolean>(false)
const formTitle = ref<string>('')
const formRef = ref<FormInstance | null>(null)

/**
 * 获取表单默认值
 */
function getDefaultFormData(): GraphForm {
  return {
    id: undefined,
    name: '',
    description: '',
    entityTypes: '',
    relationTypes: '',
    entityTypeList: [],
    relationTypeList: [],
    extractModelId: undefined,
    chunkSize: 500,
    overlap: 50,
    status: 1,
  };
}
const form = ref<GraphForm>(getDefaultFormData());

const formRules: FormRules<GraphForm> = {
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { max: 128, message: '名称不能超过 128 个字符', trigger: 'blur' },
  ],
  description: [
    { max: 512, message: '描述不能超过 512 个字符', trigger: 'blur' },
  ],
  extractModelId: [
    { required: true, message: '请选择抽取模型', trigger: 'change' },
  ],
  chunkSize: [
    { required: true, message: '请输入块大小', trigger: 'blur' },
    { type: 'number', min: 1, max: 10000, message: '块大小需在 1-10000 之间', trigger: 'blur' },
  ],
  overlap: [
    { required: true, message: '请输入块重叠', trigger: 'blur' },
    { type: 'number', min: 0, max: 1000, message: '块重叠需在 0-1000 之间', trigger: 'blur' },
  ],
};

// 选项行 id 由后端列表接口必返，收窄为必填以对齐 el-option value 约束
type WithId<T> = T & { id: number };

// 抽取模型选项
const extractModelOptions = ref<WithId<ModelRow>[]>([]);

// 重抽与消解按图谱 id 记录进行中状态
const rebuildingMap = ref<Record<string, boolean>>({})
const resolvingMap = ref<Record<string, boolean>>({})

// 关系端点下拉选项取当前实体类型名称
const entityTypeNameOptions = computed<string[]>(() => {
  return form.value.entityTypeList.map(item => item.name).filter(name => !!name)
})

onMounted(() => {
  loadGraphList()
  loadExtractModelOptions()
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
    loadGraphList()
  }, 300)
})

/**
 * 加载抽取模型选项列表（语言模型类型）
 */
function loadExtractModelOptions(): void {
  pageModelListAPI({ page: false, type: 1 }).then(res => {
    if (!isOk(res) || !res.data) return;
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    extractModelOptions.value = (res.data.rows || []) as WithId<ModelRow>[];
  });
}

/**
 * 分页查询知识图谱列表
 */
function loadGraphList(): void {
  const params: KgGraphPageQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
  }
  if (keyword.value) {
    params.name = keyword.value
  }
  pageGraphListAPI(params).then(res => {
    if (!isOk(res) || !res.data) return
    graphList.value = (res.data.rows || []).map(row => ({
      ...row,
      entityTypeList: parseEntityTypeSchema(row.entityTypes),
      relationTypeList: parseRelationTypeSchema(row.relationTypes)
    }))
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
  loadGraphList()
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadGraphList()
}

/**
 * 卡片底部工具栏按钮
 * @param item 图谱行数据
 */
function cardActions(item: GraphCardRow): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit',perms: ['kg:graph:update'],onClick: () => handleOpenUpdateForm(item) },
    { key: 'delete', label: '删除', icon: 'Delete',perms: ['kg:graph:delete'],onClick: () => handleDelete(item) },
    { key: 'document', label: '文档',icon: 'Document', perms: ['dms:document:query'], onClick: () => handleOpenDocument(item) },
    { key: 'entity', label: '实体', icon: 'Ticket', perms: ['kg:entity:query'], onClick: () => handleOpenEntity(item) },
    { key: 'relation', label: '关系', icon: 'List', perms: ['kg:relation:query'], onClick: () => handleOpenRelation(item) },
    { key: 'graph', label: '图谱', icon: 'Discount', perms: ['kg:graph:detail'], onClick: () => handleOpenGraphDetail(item) },
    { key: 'rebuild', label: '重新抽取', icon: 'Refresh',perms: ['kg:graph:rebuild'],loading: item.id ? !!rebuildingMap.value[item.id] : false,onClick: () => handleRebuild(item) },
    { key: 'resolve', label: '实体消解', icon: 'MagicStick',perms: ['kg:entity:resolve'],loading: item.id ? !!resolvingMap.value[item.id] : false,onClick: () => handleResolve(item) },
  ]
}

/**
 * 打开图谱的文档列表
 * @param item 图谱行数据
 */
function handleOpenDocument(item: GraphCardRow): void {
  router.push({ path: '/llm/graph/document', query: { prtId: item.id } })
}

/**
 * 打开图谱可视化详情页
 * @param item 图谱行数据
 */
function handleOpenGraphDetail(item: GraphCardRow): void {
  router.push({ path: '/llm/graph/detail', query: { graphId: item.id } })
}

/**
 * 跳转到实体列表
 * @param item 图谱行数据
 */
function handleOpenEntity(item: GraphCardRow): void {
  router.push({ path: '/llm/graph/entity', query: { graphId: item.id } })
}

/**
 * 跳转到关系列表
 * @param item 图谱行数据
 */
function handleOpenRelation(item: GraphCardRow): void {
  router.push({ path: '/llm/graph/relation', query: { graphId: item.id } })
}

/**
 * 解析实体类型 schema 字符串
 * @param schemaStr 图谱 entityTypes JSON 串
 * @returns 实体类型列表，非法内容返回空数组
 */
function parseEntityTypeSchema(schemaStr: string | undefined): EntityTypeRow[] {
  if (!schemaStr) return []
  const parsed = tryParseAs<unknown>(schemaStr)
  // tryParseAs 返回 unknown，确认数组后按 schema 约定结构断言为实体类型数组
  return Array.isArray(parsed) ? parsed as EntityTypeRow[] : []
}

/**
 * 解析关系类型 schema 字符串
 * @param schemaStr 图谱 relationTypes JSON 串
 * @returns 关系类型列表，非法内容返回空数组
 */
function parseRelationTypeSchema(schemaStr: string | undefined): RelationTypeRow[] {
  if (!schemaStr) return []
  const parsed = tryParseAs<unknown>(schemaStr)
  // tryParseAs 返回 unknown，确认数组后按 schema 约定结构断言为关系类型数组
  return Array.isArray(parsed) ? parsed as RelationTypeRow[] : []
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm(): void {
  Object.assign(form.value, getDefaultFormData());
  formTitle.value = '新增知识图谱';
  formVisible.value = true;
}

/**
 * 打开修改表单
 * @param item 图谱行数据
 */
function handleOpenUpdateForm(item: GraphCardRow): void {
  const entityTypeList = parseEntityTypeSchema(item.entityTypes);
  const relationTypeList = parseRelationTypeSchema(item.relationTypes);
  Object.assign(form.value, getDefaultFormData(), item, {
    entityTypeList,
    relationTypeList,
  });
  formTitle.value = '修改知识图谱';
  formVisible.value = true;
}

/**
 * 关闭表单
 */
function handleCloseForm(): void {
  Object.assign(form.value, getDefaultFormData());
  formTitle.value = '';
  formVisible.value = false;
}

/**
 * 添加实体类型行
 */
function handleAddEntityType(): void {
  form.value.entityTypeList.push({ name: '', description: '', rule: '' });
}

/**
 * 删除实体类型行
 * @param index 行下标
 */
function handleRemoveEntityType(index: number): void {
  form.value.entityTypeList.splice(index, 1);
}

/**
 * 添加关系类型行
 */
function handleAddRelationType(): void {
  form.value.relationTypeList.push({ name: '', headType: '', tailType: '', description: '', rule: '' });
}

/**
 * 删除关系类型行
 * @param index 行下标
 */
function handleRemoveRelationType(index: number): void {
  form.value.relationTypeList.splice(index, 1);
}

/**
 * 提交表单（新增 / 修改）
 */
function handleSubmitForm(): void {
  formRef.value?.validate(valid => {
    if (!valid) return;
    const entityTypeList = form.value.entityTypeList || [];
    const relationTypeList = form.value.relationTypeList || [];
    const hasBlankName = entityTypeList.some(item => !item.name || !item.name.trim())
        || relationTypeList.some(item => !item.name || !item.name.trim());
    if (hasBlankName) {
      ElMessage.warning('Schema 类型名称不能为空');
      return;
    }
    const data: KgGraphSaveParams = {
      id: form.value.id,
      name: form.value.name,
      description: form.value.description,
      entityTypes: JSON.stringify(entityTypeList),
      relationTypes: JSON.stringify(relationTypeList),
      extractModelId: form.value.extractModelId,
      chunkSize: form.value.chunkSize,
      overlap: form.value.overlap,
      status: form.value.status,
    };
    if (!data.id) {
      createGraphAPI(data).then(res => {
        if (!isOk(res)) return;
        ElMessage.success('创建成功');
        handleCloseForm();
        loadGraphList();
      });
    } else {
      updateGraphAPI(data).then(res => {
        // 成功分支还要读 message 里的重抽建议，保留内联判断不用 isOk
        if (!res || res.code !== 200) return;
        ElMessage.success('修改成功');
        handleCloseForm();
        loadGraphList();
        // Schema 变更且已有抽取数据时后端带回重抽建议
        if (res.message) {
          ElMessageBox.alert(res.message, '提示', { confirmButtonText: '知道了', type: 'warning' });
        }
      });
    }
  });
}

/**
 * 删除知识图谱
 * @param item 图谱行数据
 */
function handleDelete(item: GraphCardRow): void {
  ElMessageBox.confirm('是否确定删除此条知识图谱?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteGraphAPI({ id: item.id }).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('删除成功');
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (graphList.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1
      }
      loadGraphList();
    });
  }).catch(() => {});
}

/**
 * 重新抽取知识图谱
 * @param item 图谱行数据
 */
function handleRebuild(item: GraphCardRow): void {
  const id = item.id
  if (!id) return
  ElMessageBox.confirm('重新抽取将清空该图谱的全部实体与关系，包括手动维护的数据，并重置文档抽取任务由定时任务自动重建，是否继续?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    rebuildingMap.value[id] = true;
    rebuildGraphAPI({ id }).then(res => {
      if (isOk(res)) {
        ElMessage.success('已清空图谱数据，文档抽取任务将自动重建');
        loadGraphList();
      }
    }).finally(() => {
      delete rebuildingMap.value[id];
    });
  }).catch(() => {});
}

/**
 * LLM实体消解
 * @param item 图谱行数据
 */
function handleResolve(item: GraphCardRow): void {
  const id = item.id
  if (!id) return
  ElMessageBox.confirm('将调用模型按类型判定同义实体并直接合并，被合并实体不再可见，建议避开文档入库时段，是否继续?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    resolvingMap.value[id] = true;
    resolveEntityAPI({ graphId: id }).then(res => {
      if (!isOk(res)) return;
      const report: KgResolveReport = res.data || {};
      ElMessage.success(`消解完成，合并 ${report.mergedCount || 0} 个实体（${report.groupCount || 0} 组）`);
      loadGraphList();
    }).finally(() => {
      delete resolvingMap.value[id];
    });
  }).catch(() => {});
}
</script>

<style scoped lang="scss">
.graph-header {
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

.graph-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.graph-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.graph-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.graph-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.graph-grid {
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

.schema-edit-wrapper {
  padding: 0 $spacing-sm;
}

.schema-add-btn {
  margin-top: $spacing-sm;
  width: 100%;
}

.schema-form-tip {
  margin-top: $spacing-md;
}
</style>
