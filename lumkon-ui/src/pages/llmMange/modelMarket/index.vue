<template>
  <div class="app-container is-fill">
    <div class="market-header">
      <div class="market-header-left">
        <div class="market-header-title">
          模型市场
        </div>
        <div class="market-header-subtitle">浏览各厂商提供的语言模型、向量模型与排序模型，按需选用</div>
      </div>
      <div class="market-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索模型名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
            @change="handleSearch"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
        />
      </div>
    </div>

    <!-- 主体：左厂商 + 右模型 -->
    <div
        class="market-body fill-body"
        v-loading="loading"
    >
      <!-- 左侧厂商列表 -->
      <div class="provider-pane">
        <div class="provider-pane-title-row">
          <div class="provider-pane-title">厂商列表</div>
          <el-button
              v-hasPermi="['llm:provider:create']"
              type="primary"
              size="small"
              @click="handleOpenCreateProvider"
          >
            <el-icon><Plus /></el-icon>新增厂商
          </el-button>
        </div>
        <div class="provider-list">
          <div
              class="provider-item"
              :class="{ 'provider-item-active': activeProviderId === null }"
              @click="handleSelectProvider(null)"
          >
            <div class="provider-item-icon provider-item-icon-all">
              <el-icon><Grid /></el-icon>
            </div>
            <div class="provider-item-info">
              <div class="provider-item-name">全部厂商</div>
              <div class="provider-item-count">{{ providerList.length }} 家厂商</div>
            </div>
          </div>
          <div
              v-for="provider in providerList"
              :key="provider.id"
              class="provider-item"
              :class="{ 'provider-item-active': activeProviderId === provider.id }"
              @click="handleSelectProvider(provider.id)"
          >
            <el-image
                v-if="provider.icon"
                :src="provider.icon"
                fit="cover"
                class="provider-item-icon"
            >
              <template #error>
                <div class="provider-item-icon provider-item-icon-fallback">
                  {{ provider.name?.charAt(0) }}
                </div>
              </template>
            </el-image>
            <div
                v-else
                class="provider-item-icon provider-item-icon-fallback"
            >
              {{ provider.name?.charAt(0) }}
            </div>
            <div class="provider-item-info">
              <div class="provider-item-name">
                <span class="provider-item-name-text">{{ provider.name }}</span>
                <el-tag
                    v-if="provider.circuitState && provider.circuitState !== 1"
                    :type="provider.circuitState === 2 ? 'danger' : 'warning'"
                    size="small"
                >{{ provider.circuitStateName }}</el-tag>
              </div>
              <div
                  class="provider-item-count"
                  v-if="provider.description"
              >{{ provider.description }}</div>
            </div>
            <div class="provider-item-actions">
              <el-dropdown
                  v-if="hasProviderOps"
                  trigger="hover"
                  @command="(command: string) => handleProviderCommand(command, provider)"
              >
                <span
                    class="p-more"
                    @click.stop
                >
                  <el-icon><MoreFilled /></el-icon>
                </span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                        v-if="checkPermi('llm:providerKey:query')"
                        command="key"
                    >
                      <el-icon><Key /></el-icon>密钥
                    </el-dropdown-item>
                    <el-dropdown-item
                        v-if="checkPermi('llm:provider:update')"
                        command="edit"
                    >
                      <el-icon><Edit /></el-icon>修改
                    </el-dropdown-item>
                    <el-dropdown-item
                        v-if="checkPermi('llm:provider:delete')"
                        command="delete"
                        :divided="checkPermi('llm:providerKey:query') || checkPermi('llm:provider:update')"
                    >
                      <el-icon><Delete /></el-icon>删除
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧模型卡片网格 -->
      <div class="model-pane">
        <div class="model-pane-toolbar">
          <div class="model-pane-current">
            <el-icon><Collection /></el-icon>
            <span>{{ currentProviderName }}</span>
            <el-divider direction="vertical" />
            <span class="model-pane-total">共 {{ total }} 个模型</span>
          </div>
          <div class="model-toolbar-actions">
            <el-button
                v-hasPermi="['llm:model:create']"
                type="primary"
                size="small"
                @click="handleOpenCreateModel">
              <el-icon><Plus /></el-icon>新增模型
            </el-button>
            <el-radio-group
                v-model="modelTypeFilter"
                size="small"
            >
              <el-radio-button :value="0">全部</el-radio-button>
              <el-radio-button :value="1">
                <el-icon class="model-type-icon">
                  <ModelLanguage/>
                </el-icon>
                语言模型
              </el-radio-button>
              <el-radio-button :value="2">
                <el-icon class="model-type-icon">
                  <ModelVector/>
                </el-icon>
                向量模型
              </el-radio-button>
              <el-radio-button :value="3">
                <el-icon class="model-type-icon">
                  <ModelRank/>
                </el-icon>
                排序模型
              </el-radio-button>
            </el-radio-group>
          </div>
        </div>

        <div
            class="model-grid info-card-grid"
            v-if="modelList.length"
        >
          <info-card
              v-for="model in modelList"
              :key="model.id"
              :icon="getIcon(model)"
              :title="model.name"
              :description="model.description"
              :tag="modelHealthTag(model)"
              :actions="cardActions(model)"
          />
        </div>
        <el-empty
            class="empty-grid"
            v-else
            :description="emptyText"
            :image-size="120"
        />

        <div class="card-pagination">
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
        </div>
      </div>
    </div>

    <!-- 新增 / 修改 厂商抽屉 -->
    <el-drawer
        v-model="providerFormVisible"
        :title="providerFormTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseProviderForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="providerForm"
          label-width="auto"
          :rules="providerFormRules"
          ref="providerFormRef"
      >
        <el-form-item
            label="厂商名称"
            prop="name"
        >
          <el-input
              v-model="providerForm.name"
              placeholder="请输入厂商名称，如：DeepSeek"
              maxlength="50"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="厂商图标"
            prop="icon"
        >
          <el-input
              v-model="providerForm.icon"
              placeholder="请输入厂商图标 URL 或图标标识"
              maxlength="128"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="API地址"
            prop="apiUrl"
        >
          <el-input
              v-model="providerForm.apiUrl"
              placeholder="请输入 API 地址，如：https://api.openai.com"
              maxlength="128"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            v-if="!providerForm.id"
            label="密钥"
            prop="secretKey"
        >
          <el-input
              v-model="providerForm.secretKey"
              placeholder="请输入厂商密钥（API Key），如：sk-xxxxxxxx"
              type="password"
              show-password
              maxlength="256"
          />
        </el-form-item>
        <el-form-item
            label="厂商描述"
            prop="description"
        >
          <el-input
              v-model="providerForm.description"
              type="textarea"
              :rows="5"
              placeholder="请输入厂商描述，简要说明厂商背景与提供的服务，最多 200 字"
              maxlength="256"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="备注"
            prop="remark"
        >
          <el-input
              v-model="providerForm.remark"
              type="textarea"
              :rows="5"
              placeholder="请输入备注信息，记录其他需要说明的事项，最多 200 字"
              maxlength="256"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="排序"
            prop="orderNum"
        >
          <el-input-number
              v-model="providerForm.orderNum"
              :min="1"
              :max="999"
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '厂商名称建议与官方名称保持一致，会展示在模型选择列表中；',
            '厂商图标填图标 URL 或图标标识，用于列表中的品牌展示；',
            'API 地址为该厂商的接口基址，需带协议头，如 https://api.openai.com；',
            '平台目前仅支持 OpenAI 兼容协议的接口（如 OpenAI、DeepSeek、通义千问兼容模式等），其他协议（如 Anthropic 原生接口）暂不支持；',
            providerForm.id ? '厂商密钥请在密钥管理中维护，仅显示尾 4 位，完整密钥不会回显；' : '新建厂商需填写初始密钥，保存后仅显示尾 4 位，完整密钥不会回显；',
            '排序用于控制厂商在列表中的展示顺序。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitProviderForm"
          >保存</el-button>
          <el-button @click="handleCloseProviderForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 新增 / 修改 模型抽屉 -->
    <el-drawer
        v-model="modelFormVisible"
        :title="modelFormTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseModelForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="modelForm"
          label-width="auto"
          :rules="modelFormRules"
          ref="modelFormRef"
      >
        <el-form-item
            label="供应商"
            prop="providerId"
        >
          <el-select
              v-model="modelForm.providerId"
              placeholder="请选择模型供应商，如：DeepSeek"
              style="width: 100%"
          >
            <el-option
                v-for="item in providerList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="模型类型"
            prop="type"
        >
          <el-select
              v-model="modelForm.type"
              placeholder="请选择模型类型"
              style="width: 100%"
              @change="handleModelTypeChange"
          >
            <el-option
                v-for="item in modelTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="降级模型"
            prop="fallbackModelIds"
        >
          <el-select
              v-model="modelForm.fallbackModelIds"
              multiple
              filterable
              :loading="fallbackCandidateLoading"
              :disabled="!modelForm.type"
              placeholder="请选择调用失败时按序尝试的模型"
              style="width: 100%"
          >
            <el-option
                v-for="item in fallbackCandidateList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="模型名称"
            prop="name"
        >
          <el-input
              v-model="modelForm.name"
              placeholder="请输入模型名称，如：gpt-4、claude-3-opus"
              maxlength="50"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="思考模式"
            prop="enableThinking"
            v-if="modelForm.type === 1"
        >
          <el-switch
              v-model="modelForm.enableThinking"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="支持图片输入"
            prop="supportVision"
            v-if="modelForm.type === 1"
        >
          <el-switch
              v-model="modelForm.supportVision"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="温度参数"
            prop="temperature"
            v-if="modelForm.type === 1"
        >
          <el-input-number
              v-model="modelForm.temperature"
              :min="0"
              :max="2"
              :step="0.01"
              :precision="2"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="调用超时"
            prop="timeoutMs"
        >
          <el-input-number
              v-model="modelForm.timeoutMs"
              :min="1000"
              :max="600000"
              :step="1000"
              style="width: 100%"
          >
            <template #suffix>毫秒</template>
          </el-input-number>
        </el-form-item>
        <el-form-item
            label="额外重试次数"
            prop="maxRetries"
        >
          <el-input-number
              v-model="modelForm.maxRetries"
              :min="0"
              :max="5"
              :step="1"
              :precision="0"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="上下文窗口"
            prop="contextLength"
        >
          <el-input-number
              v-model="modelForm.contextLength"
              :min="1"
              :step="1"
              :precision="0"
              placeholder="如 8192，留空按条数窗口保留记忆"
              style="width: 100%"
          >
            <template #suffix>Token</template>
          </el-input-number>
        </el-form-item>
        <el-form-item
            label="输入单价"
            prop="inputPrice"
        >
          <el-input-number
              v-model="modelForm.inputPrice"
              :min="0"
              :step="0.1"
              :precision="4"
              placeholder="如 2.0000，留空不计费"
              style="width: 100%"
          >
            <template #suffix>元/百万Token</template>
          </el-input-number>
        </el-form-item>
        <el-form-item
            label="输出单价"
            prop="outputPrice"
        >
          <el-input-number
              v-model="modelForm.outputPrice"
              :min="0"
              :step="0.1"
              :precision="4"
              placeholder="如 6.0000，留空不计费"
              style="width: 100%"
          >
            <template #suffix>元/百万Token</template>
          </el-input-number>
        </el-form-item>
        <el-form-item
            label="缓存输入单价"
            prop="cacheInputPrice"
        >
          <el-input-number
              v-model="modelForm.cacheInputPrice"
              :min="0"
              :step="0.1"
              :precision="4"
              placeholder="如 0.4000，留空按输入单价计"
              style="width: 100%"
          >
            <template #suffix>元/百万Token</template>
          </el-input-number>
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="modelForm.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="默认权重"
            prop="weight"
        >
          <el-input-number
              v-model="modelForm.weight"
              :min="0"
              :max="9999"
              :step="1"
              :precision="0"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="模型描述"
            prop="description"
        >
          <el-input
              v-model="modelForm.description"
              placeholder="请输入模型描述，简要说明模型能力与适用场景，最多 200 字"
              type="textarea"
              :rows="5"
              maxlength="256"
              show-word-limit
          />
        </el-form-item>
        <el-form-item
            label="备注"
            prop="remark"
        >
          <el-input
              v-model="modelForm.remark"
              placeholder="请输入备注信息，记录其他需要说明的事项，最多 200 字"
              type="textarea"
              :rows="5"
              maxlength="256"
              show-word-limit
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '供应商决定调用该模型时使用的 API 地址与密钥，需先在「模型厂商」中完成配置；',
            '模型名称必须与厂商接口中的模型标识完全一致（如 gpt-4、deepseek-chat），否则调用会失败；',
            '模型类型决定用途：语言模型用于对话与信息抽取，向量模型用于知识库向量化，排序模型用于召回结果重排；',
            '降级模型在调用失败时按选择顺序依次尝试，候选仅显示同类型且已启用的其他模型；',
            '思考模式与温度参数仅对语言模型生效，温度值越大回答越发散、越小越稳定；',
            '支持图片输入标记该模型能否看图，开启后可用于对话图片问答与知识库图片描述，未开启时图片输入会被拒绝；',
            '额外重试次数为 0 表示关闭重试，流式响应首输出后不再重试；',
            '上下文窗口用于对话记忆的 token 预算截断，未配置时按条数窗口保留记忆；',
            '输入/输出单价按元/百万Token计费，用量落库时快照当时单价，历史账单不受后续改价影响；',
            '缓存输入单价用于命中供应商上下文缓存的输入Token折扣计价，留空时该部分按输入单价计；',
            '默认权重用于同类型默认模型的选取，健康模型中权重最高者优先；',
            '停用的模型不会出现在知识库、智能体等功能的模型可选列表中。'
          ]"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitModelForm"
          >保存</el-button>
          <el-button @click="handleCloseModelForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 厂商密钥管理抽屉 -->
    <provider-key-drawer
        v-model="providerKeyDrawerVisible"
        :provider-id="providerKeyProviderId"
        :provider-name="providerKeyProviderName"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  pageModelListAPI,
  createModelAPI,
  updateModelAPI,
  deleteModelAPI,
  queryModelDetailAPI,
  type ModelQuery,
  type ModelRow,
  type ModelSaveParams
} from '@/api/llm/model'
import {
  pageProviderListAPI,
  createProviderAPI,
  updateProviderAPI,
  deleteProviderAPI,
  queryProviderDetailAPI,
  type ProviderRow,
  type ProviderSaveParams
} from '@/api/llm/provider'
import { isOk } from '@/types/api'
import InfoCard from '@/components/InfoCard/index.vue'
import FormTip from '@/components/FormTip/index.vue'
import ProviderKeyDrawer from '@/pages/llmMange/modelMarket/components/ProviderKeyDrawer.vue'
import { checkPermi } from '@/utils/permissionUtil'
import {Search, Grid, Collection, Plus, MoreFilled, Delete} from '@element-plus/icons-vue'
import ModelLanguage from "@/assets/icons/modelLanguage.vue";
import ModelVector from "@/assets/icons/modelVector.vue";
import ModelRank from "@/assets/icons/ModelRank.vue";

interface ModelTypeOption {
  /**
   * 类型名称
   */
  label: string;

  /**
   * 类型值，1语言 2向量 3排序
   */
  value: number;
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
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

interface HealthTag {
  /**
   * 标签文本
   */
  text: string;

  /**
   * 标签类型，对齐 InfoCard 标签契约
   */
  type: 'primary' | 'success' | 'info' | 'warning' | 'danger';

  /**
   * 悬浮提示
   */
  title: string;
}

/**
 * 表单本地类型：降级模型多选字段按控件形状定义为数组，提交时 join(',') 还原后端逗号分隔契约
 */
interface ModelForm {
  /**
   * 模型id，修改时有值
   */
  id?: number;

  /**
   * 供应商id
   */
  providerId?: number;

  /**
   * 模型类型，1语言 2向量 3排序
   */
  type?: number;

  /**
   * 模型名称
   */
  name?: string;

  /**
   * 是否开启思考模式，1开启 -1不开启
   */
  enableThinking: number;

  /**
   * 是否支持图片输入，1支持 -1不支持
   */
  supportVision: number;

  /**
   * 温度参数
   */
  temperature?: number;

  /**
   * 调用超时毫秒
   */
  timeoutMs?: number;

  /**
   * 额外重试次数
   */
  maxRetries?: number;

  /**
   * 上下文窗口token数
   */
  contextLength?: number;

  /**
   * 输入单价 元/百万token
   */
  inputPrice?: number;

  /**
   * 输出单价 元/百万token
   */
  outputPrice?: number;

  /**
   * 缓存输入单价 元/百万token
   */
  cacheInputPrice?: number;

  /**
   * 降级模型id列表
   */
  fallbackModelIds: number[];

  /**
   * 状态，1开启 -1关闭
   */
  status: number;

  /**
   * 默认权重
   */
  weight: number;

  /**
   * 模型描述
   */
  description?: string;

  /**
   * 备注
   */
  remark?: string;
}

const loading = ref<boolean>(false)
const keyword = ref<string>('')
const modelTypeFilter = ref<number>(0)
// id 后端必返，收窄为必填以对齐 el-option
type WithId<T> = T & { id: number }
const providerList = ref<WithId<ProviderRow>[]>([])
const modelList = ref<ModelRow[]>([])
const total = ref<number>(0)
const pageSizes = [12, 24, 48]
const query = ref<ModelQuery>({
  pageNo: 1,
  pageSize: 12,
})
const activeProviderId = ref<number | null>(null)

let searchTimer: ReturnType<typeof setTimeout> | null = null
let providerRefreshTimer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  loadProviders()
  loadModels()
  // 熔断与健康状态运行时变化，定时静默刷新保持展示近实时
  providerRefreshTimer = setInterval(() => {
    loadProviders()
    loadModels(true)
  }, 30000)
})

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  if (providerRefreshTimer) {
    clearInterval(providerRefreshTimer)
  }
})

/**
 * 关键字搜索防抖，300ms 后回到第一页并重新检索
 */
watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1
    loadModels()
  }, 300)
})

/**
 * 模型类型切换
 */
watch(modelTypeFilter, () => {
  query.value.pageNo = 1
  loadModels()
})

/**
 * 当前选中厂商名称
 */
const currentProviderName = computed<string>(() => {
  if (activeProviderId.value === null) {
    return '全部厂商'
  }
  const matched = providerList.value.find(p => p.id === activeProviderId.value)
  return matched ? matched.name || '全部厂商' : '全部厂商'
})

/**
 * 厂商操作入口开关，无密钥、修改与删除权限时隐藏更多气泡
 */
const hasProviderOps = computed<boolean>(() => checkPermi('llm:providerKey:query')
    || checkPermi('llm:provider:update')
    || checkPermi('llm:provider:delete'))

/**
 * 空状态文案
 */
const emptyText = computed<string>(() => {
  if (keyword.value) {
    return '未找到匹配的模型'
  }
  if (modelTypeFilter.value !== 0) {
    return modelTypeFilter.value === 1 ? '暂无语言模型' : modelTypeFilter.value === 2 ? '暂无向量模型' : '暂无排序模型'
  }
  return activeProviderId.value === null ? '暂无模型' : '该厂商暂无模型'
})

/**
 * 加载模型厂商列表
 */
function loadProviders(): void {
  pageProviderListAPI({ page: false }).then(res => {
    if (!isOk(res)) return
    // 主键后端必返，DTO 基类声明可空，断言 WithId 收窄
    providerList.value = (res.data.rows || []) as WithId<ProviderRow>[]
  })
}

/**
 * 分页加载模型列表，静默模式不触发 loading 避免网格闪烁
 * @param silent 是否静默刷新
 */
function loadModels(silent = false): void {
  if (!silent) {
    loading.value = true
  }
  const params: ModelQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
    providerId: activeProviderId.value || undefined,
    type: modelTypeFilter.value || undefined,
    name: keyword.value || undefined
  }
  pageModelListAPI(params).then(res => {
    if (!isOk(res)) return
    modelList.value = res.data.rows || []
    total.value = res.data.total || 0
  }).finally(() => {
    if (!silent) {
      loading.value = false
    }
  })
}

/**
 * 立即触发模型检索，回到第一页
 */
function handleSearch(): void {
  if (searchTimer) {
    clearTimeout(searchTimer)
    searchTimer = null
  }
  query.value.pageNo = 1
  loadModels()
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size 每页条数
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size
  query.value.pageNo = 1
  loadModels()
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadModels()
}

/**
 * 切换选中厂商并重新查询模型列表，回到第一页
 * @param providerId 厂商id，null 表示全部厂商
 */
function handleSelectProvider(providerId: number | null | undefined): void {
  activeProviderId.value = providerId ?? null
  query.value.pageNo = 1
  loadModels()
}

// 厂商密钥管理
const providerKeyDrawerVisible = ref<boolean>(false)
const providerKeyProviderId = ref<number | undefined>(undefined)
const providerKeyProviderName = ref<string>('')

// 新增 / 修改 厂商表单
const providerFormVisible = ref<boolean>(false)
const providerFormTitle = ref<string>('')
const providerFormRef = ref<FormInstance | null>(null)
const providerForm = ref<ProviderSaveParams>(createEmptyProviderForm())
const providerFormRules: FormRules<ProviderSaveParams> = {
  name: [{ required: true, trigger: 'blur', message: '请输入厂商名称' }],
  icon: [{ required: true, trigger: 'blur', message: '请输入厂商图标' }],
  apiUrl: [{ required: true, trigger: 'blur', message: '请输入API地址' }],
  secretKey: [{ required: true, trigger: 'blur', message: '请输入厂商密钥' }],
  orderNum: [{ required: true, trigger: 'blur', message: '请输入排序' }],
}

/**
 * 构造空厂商表单
 */
function createEmptyProviderForm(): ProviderSaveParams {
  return {
    id: undefined,
    name: undefined,
    icon: undefined,
    apiUrl: undefined,
    secretKey: undefined,
    description: undefined,
    remark: undefined,
    orderNum: undefined,
  }
}

/**
 * 打开新建厂商表单
 */
function handleOpenCreateProvider(): void {
  providerForm.value = createEmptyProviderForm()
  providerForm.value.orderNum = 1
  providerFormTitle.value = '新建厂商'
  providerFormVisible.value = true
}

/**
 * 打开修改厂商表单，先拉取详情回填
 * @param provider 厂商行数据
 */
function handleOpenUpdateProvider(provider: ProviderRow): void {
  queryProviderDetailAPI({ id: provider.id }).then(res => {
    if (!isOk(res) || !res.data) return
    const d = res.data
    providerForm.value = {
      id: d.id,
      name: d.name,
      icon: d.icon,
      apiUrl: d.apiUrl,
      description: d.description,
      remark: d.remark,
      orderNum: d.orderNum,
    }
    providerFormTitle.value = '修改厂商'
    providerFormVisible.value = true
  })
}

/**
 * 关闭厂商表单
 */
function handleCloseProviderForm(): void {
  providerForm.value = createEmptyProviderForm()
  if (providerFormRef.value) {
    providerFormRef.value.clearValidate()
  }
  providerFormTitle.value = ''
  providerFormVisible.value = false
}

/**
 * 提交厂商表单（新增 / 修改）
 */
function handleSubmitProviderForm(): void {
  providerFormRef.value?.validate(valid => {
    if (!valid) return
    const data: ProviderSaveParams = { ...providerForm.value }
    if (data.id) {
      delete data.secretKey
    }
    const api = data.id ? updateProviderAPI : createProviderAPI
    api(data).then(res => {
      if (!isOk(res)) return
      ElMessage.success(data.id ? '厂商修改成功' : '厂商创建成功')
      handleCloseProviderForm()
      loadProviders()
    })
  })
}

/**
 * 打开厂商密钥管理
 * @param provider 厂商行数据
 */
function handleOpenProviderKey(provider: ProviderRow): void {
  providerKeyProviderId.value = provider.id
  providerKeyProviderName.value = provider.name || ''
  providerKeyDrawerVisible.value = true
}

/**
 * 删除厂商
 * @param provider 厂商行数据
 */
function handleDeleteProvider(provider: ProviderRow): void {
  ElMessageBox.confirm('是否确定删除此条模型厂商?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteProviderAPI({ id: provider.id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('删除模型厂商成功')
      if (activeProviderId.value === provider.id) {
        activeProviderId.value = null
        query.value.pageNo = 1
        loadModels()
      }
      loadProviders()
    })
  }).catch(() => {})
}

// 新增 / 修改 模型表单
const modelFormVisible = ref<boolean>(false)
const modelFormTitle = ref<string>('')
const modelFormRef = ref<FormInstance | null>(null)
const modelForm = ref<ModelForm>(createEmptyModelForm())
const fallbackCandidateList = ref<WithId<ModelRow>[]>([])
const fallbackCandidateLoading = ref<boolean>(false)
const modelTypeOptions: ModelTypeOption[] = [
  { label: '语言模型', value: 1 },
  { label: '向量模型', value: 2 },
  { label: '排序模型', value: 3 }
]
const modelFormRules: FormRules<ModelForm> = {
  providerId: [{ required: true, trigger: 'change', message: '请选择供应商' }],
  type: [{ required: true, trigger: 'change', message: '请选择模型类型' }],
  name: [{ required: true, trigger: 'blur', message: '请输入模型名称' }],
  temperature: [
    { required: true, message: '请输入温度参数', trigger: 'blur' },
    { type: 'number', min: 0, max: 2, message: '温度参数范围为 0.0-2.0', trigger: 'blur' }
  ],
  timeoutMs: [
    { required: true, message: '请输入调用超时', trigger: 'blur' },
    { type: 'number', min: 1000, max: 600000, message: '调用超时范围为 1000-600000 毫秒', trigger: 'blur' }
  ],
  maxRetries: [
    { required: true, message: '请输入额外重试次数', trigger: 'blur' },
    { type: 'number', min: 0, max: 5, message: '额外重试次数范围为 0-5', trigger: 'blur' }
  ],
  contextLength: [
    { type: 'number', min: 1, message: '上下文窗口必须为正整数', trigger: 'blur' }
  ],
  inputPrice: [
    { type: 'number', min: 0, message: '输入单价不能为负数', trigger: 'blur' }
  ],
  outputPrice: [
    { type: 'number', min: 0, message: '输出单价不能为负数', trigger: 'blur' }
  ],
  cacheInputPrice: [
    { type: 'number', min: 0, message: '缓存输入单价不能为负数', trigger: 'blur' }
  ],
  weight: [
    { required: true, message: '请输入默认权重', trigger: 'blur' },
    { type: 'number', min: 0, max: 9999, message: '默认权重范围为 0-9999', trigger: 'blur' }
  ],
}

/**
 * 构造空模型表单
 */
function createEmptyModelForm(): ModelForm {
  return {
    id: undefined,
    providerId: undefined,
    type: undefined,
    name: undefined,
    enableThinking: -1,
    supportVision: -1,
    temperature: 0.10,
    timeoutMs: 60000,
    maxRetries: 3,
    contextLength: undefined,
    inputPrice: undefined,
    outputPrice: undefined,
    cacheInputPrice: undefined,
    fallbackModelIds: [],
    status: 1,
    weight: 100,
    description: undefined,
    remark: undefined,
  }
}

/**
 * 打开新建模型表单
 */
function handleOpenCreateModel(): void {
  modelForm.value = createEmptyModelForm()
  // 已选具体厂商时自动带入供应商，全部厂商时留空
  if (activeProviderId.value !== null) {
    modelForm.value.providerId = activeProviderId.value
  }
  fallbackCandidateList.value = []
  modelFormTitle.value = '新建模型'
  modelFormVisible.value = true
}

/**
 * 模型类型变化后清空降级链并加载新类型候选
 */
function handleModelTypeChange(): void {
  modelForm.value.fallbackModelIds = []
  loadFallbackCandidates()
}

/**
 * 加载当前类型的全部可用降级模型
 */
function loadFallbackCandidates(): void {
  const type = modelForm.value.type
  fallbackCandidateList.value = []
  if (!type) {
    fallbackCandidateLoading.value = false
    return
  }
  fallbackCandidateLoading.value = true
  pageModelListAPI({ page: false, type, status: 1 }).then(res => {
    if (modelForm.value.type !== type) return
    const rootId = modelForm.value.id
    const rows = (isOk(res) && res.data.rows) || []
    // 主键后端必返，DTO 基类声明可空，断言 WithId 收窄
    fallbackCandidateList.value = rows.filter(item => item.id !== rootId) as WithId<ModelRow>[]
  }).finally(() => {
    if (modelForm.value.type === type) {
      fallbackCandidateLoading.value = false
    }
  })
}

/**
 * 打开修改模型表单，先拉取详情回填
 * @param model 模型行数据
 */
function handleOpenUpdateModel(model: ModelRow): void {
  queryModelDetailAPI({ id: model.id }).then(res => {
    if (!isOk(res) || !res.data) return
    const d = res.data
    modelForm.value = {
      id: d.id,
      providerId: d.providerId,
      type: d.type,
      name: d.name,
      enableThinking: d.enableThinking ?? -1,
      supportVision: d.supportVision ?? -1,
      temperature: d.temperature,
      timeoutMs: d.timeoutMs ?? 60000,
      maxRetries: d.maxRetries ?? 3,
      contextLength: d.contextLength,
      inputPrice: d.inputPrice,
      outputPrice: d.outputPrice,
      cacheInputPrice: d.cacheInputPrice,
      // 详情返回逗号分隔字符串，回填为多选控件数组
      fallbackModelIds: d.fallbackModelIds ? d.fallbackModelIds.split(',').map(Number) : [],
      status: d.status ?? 1,
      weight: d.weight ?? 100,
      description: d.description,
      remark: d.remark,
    }
    modelFormTitle.value = '修改模型'
    modelFormVisible.value = true
    loadFallbackCandidates()
  })
}

/**
 * 关闭模型表单
 */
function handleCloseModelForm(): void {
  modelForm.value = createEmptyModelForm()
  fallbackCandidateList.value = []
  fallbackCandidateLoading.value = false
  if (modelFormRef.value) {
    modelFormRef.value.clearValidate()
  }
  modelFormTitle.value = ''
  modelFormVisible.value = false
}

/**
 * 提交模型表单（新增 / 修改）
 */
function handleSubmitModelForm(): void {
  modelFormRef.value?.validate(valid => {
    if (!valid) return
    // 后端契约为逗号分隔，降级链在提交处统一 join
    const data: ModelSaveParams = {
      id: modelForm.value.id,
      providerId: modelForm.value.providerId,
      type: modelForm.value.type,
      name: modelForm.value.name,
      enableThinking: modelForm.value.type === 1 ? modelForm.value.enableThinking : -1,
      supportVision: modelForm.value.type === 1 ? modelForm.value.supportVision : -1,
      temperature: modelForm.value.temperature,
      timeoutMs: modelForm.value.timeoutMs,
      maxRetries: modelForm.value.maxRetries,
      contextLength: modelForm.value.contextLength,
      inputPrice: modelForm.value.inputPrice,
      outputPrice: modelForm.value.outputPrice,
      cacheInputPrice: modelForm.value.cacheInputPrice,
      fallbackModelIds: modelForm.value.fallbackModelIds.join(','),
      status: modelForm.value.status,
      weight: modelForm.value.weight,
      description: modelForm.value.description,
      remark: modelForm.value.remark,
    }
    const api = data.id ? updateModelAPI : createModelAPI
    api(data).then(res => {
      if (!isOk(res)) return
      ElMessage.success(data.id ? '模型修改成功' : '模型创建成功')
      handleCloseModelForm()
      loadModels()
    })
  })
}

/**
 * 删除模型
 * @param model 模型行数据
 */
function handleDeleteModel(model: ModelRow): void {
  ElMessageBox.confirm('是否确定删除此条模型?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteModelAPI({ id: model.id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('删除模型成功')
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (modelList.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1
      }
      loadModels()
    })
  }).catch(() => {})
}

/**
 * 卡片底部工具栏按钮
 * @param model 模型行数据
 */
function cardActions(model: ModelRow): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['llm:model:update'], onClick: () => handleOpenUpdateModel(model) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['llm:model:delete'], onClick: () => handleDeleteModel(model) }
  ]
}

/**
 * 模型健康标签，仅探活异常时展示，悬停提示最近失败时间
 * @param model 模型行数据
 * @returns 标签数据，正常时返回 null 不展示
 */
function modelHealthTag(model: ModelRow): HealthTag | null {
  if (model.healthStatus !== 2) return null
  const title = model.lastFailDt ? `最近探活失败：${model.lastFailDt}` : '最近探活失败'
  return { text: '异常', type: 'danger', title }
}

/**
 * 根据模型类型返回头像图标
 * @param model 模型行数据
 */
function getIcon(model: ModelRow) {
  if (model.type === 1) return ModelLanguage
  if (model.type === 2) return ModelVector
  return ModelRank
}

/**
 * 厂商「···」菜单命令
 * @param command 命令标识
 * @param provider 厂商行数据
 */
function handleProviderCommand(command: string, provider: ProviderRow): void {
  if (command === 'key') {
    handleOpenProviderKey(provider)
    return
  }
  if (command === 'edit') {
    handleOpenUpdateProvider(provider)
    return
  }
  if (command === 'delete') {
    handleDeleteProvider(provider)
  }
}
</script>

<style scoped lang="scss">
.market-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-sm $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.market-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.market-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.market-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.market-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.market-body {
  display: flex;
  gap: $spacing-lg;
  align-items: stretch;
  min-height: 0;
}

.provider-pane {
  width: 240px;
  flex-shrink: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background-color: $bg-card;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
  padding: $spacing-md;
  position: sticky;
}

.provider-pane-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding: $spacing-xs $spacing-sm $spacing-sm;
}

.provider-pane-title {
  font-size: 13px;
  font-weight: 600;
  color: $color-text-secondary;
}

.provider-item-actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  opacity: 0;
  transition: $transition-fast;
}

.provider-item:hover .provider-item-actions {
  opacity: 1;
}

.p-more {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: $border-radius-sm;
  color: $color-text-secondary;
  cursor: pointer;
  transition: $transition-fast;

  &:focus,
  &:focus-visible {
    outline: none;
  }

  &:hover {
    background-color: $color-primary-light;
    color: $color-primary;
  }
}

.drawer-footer {
  padding: 0 $spacing-md;
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

.provider-list {
  flex: 1 1 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  overflow-y: auto;
}

.provider-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-sm;
  border-radius: $border-radius-md;
  cursor: pointer;
  transition: $transition-fast;
  border: 1px solid transparent;

  &:hover {
    background-color: $color-primary-soft;
  }

  &.provider-item-active {
    background-color: $color-primary-light;
    border-color: $color-primary;
  }
}

.provider-item-icon {
  width: 32px;
  height: 32px;
  border-radius: $border-radius-md;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
  color: $color-text-white;
  background-color: $color-primary;
}

.provider-item-icon-all {
  background-color: $color-text-secondary;
}

.provider-item-icon-fallback {
  background-color: $color-primary-mid;
}

.provider-item-info {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.provider-item-name {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 13px;
  font-weight: 600;
  color: $color-text-primary;

  .el-tag {
    flex: none;
  }
}

.provider-item-name-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

// 厂商描述最多渲染三行，超出省略号截断
.provider-item-count {
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  font-size: 11px;
  color: $color-text-placeholder;
}

.model-pane {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;

  > * {
    flex: none;
  }

  > .model-grid {
    flex: 1 1 0;
    min-height: 0;
    overflow-y: auto;
    align-content: start;
  }
}

.model-pane-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
  margin-bottom: $spacing-lg;
}

.model-pane-current {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 14px;
  font-weight: 600;
  color: $color-text-primary;

  .el-icon {
    color: $color-primary;
  }
}

.model-pane-total {
  font-size: 13px;
  font-weight: 400;
  color: $color-text-secondary;
}

.model-grid {
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}
.empty-grid {
  flex: 1 1 0;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.model-toolbar-actions {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.model-type-icon {
  margin-right: 4px;
  font-size: 16px;
  vertical-align: -3px;
}
</style>
