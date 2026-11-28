<template>
  <div class="app-container aichat-container">
    <div class="aichat-body">
      <!-- 左侧会话记录 -->
      <session-pane
          ref="sessionPaneRef"
          :space-type="CHAT_SPACE_TYPE_MODEL"
          :new-disabled="!modelList.length"
          :active-space-id="currentSpaceId"
          @select="handleSelectSession"
          @new="handleNewSession"
          @loaded="handleSessionsLoaded"
      />

      <!-- 右侧聊天区 -->
      <div class="chat-pane">
        <chat
            :target="currentTarget"
            target-type="model"
            :lock-while-streaming="true"
            :max-length="2000"
            placeholder="给 AI 发送消息，回车发送，Shift + 回车换行"
            :space-creator="createSpaceForChat"
            @message-received="handleMessageReceived"
        >
          <template #header-left>
            <el-icon class="chat-panel-title-icon"><Aichat /></el-icon>
            <el-select
                v-model="selectedModelId"
                placeholder="请选择语言模型"
                class="header-select"
                :disabled="!modelList.length"
                @change="handleModelChange"
            >
              <el-option
                  v-for="model in modelList"
                  :key="model.id"
                  :label="modelOptionLabel(model)"
                  :value="model.id"
              />
            </el-select>
          </template>
          <template #empty>
            <div class="chat-welcome">
              <el-icon class="chat-welcome-icon"><Aichat /></el-icon>
              <div class="chat-welcome-title">有什么可以帮你的？</div>
              <div class="chat-welcome-subtitle">点击左上角选择模型后输入问题，即可开始对话</div>
            </div>
          </template>
        </chat>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import { pageModelListAPI, type ModelRow } from '@/api/llm/model'
import { createAiChatSpaceAPI } from '@/api/chat/space'
import { isOk } from '@/types/api'
import SessionPane from '@/components/Chat/sessionPane.vue'
import Chat from '@/components/Chat/index.vue'
import Aichat from "@/assets/icons/aichat.vue";

// 会话列表刷新延迟，等待服务端回填会话标题
const SESSION_REFRESH_DELAY = 800
// 会话类型，对应后端 ChatSpaceTypeEnum 的取值
const CHAT_SPACE_TYPE_MODEL = 2

/**
 * 聊天目标，草稿态无 chatSpaceId
 */
interface ChatTarget {
  /**
   * 模型id
   */
  id?: number | null;

  /**
   * 显示名称
   */
  name?: string;

  /**
   * 会话空间id，草稿态为空
   */
  chatSpaceId?: number | null;

  /**
   * 会话身份键，草稿态为字符串，已有会话为空间id
   */
  sessionKey?: string | number;
}

/**
 * 会话记录列表项，sessionPane 上抛的数据子集
 */
interface ChatSessionItem {
  /**
   * 会话空间id
   */
  spaceId?: number;

  /**
   * 接收方模型id
   */
  receiverId?: number;

  /**
   * 接收方名称
   */
  receiverName?: string;

  /**
   * 会话标题
   */
  title?: string;
}

/**
 * sessionPane 组件暴露方法的最小契约
 */
interface SessionPaneExpose {
  /**
   * 加载并选中首条会话
   */
  loadFirst: () => Promise<void>;

  /**
   * 刷新会话列表
   */
  refresh: () => Promise<void>;
}

/**
 * 模型选项行，后端列表行 id 恒有值
 */
interface ModelOption extends ModelRow {
  /**
   * 模型id
   */
  id: number;
}

const modelList = ref<ModelOption[]>([])
const selectedModelId = ref<number | null>(null)
const currentTarget = ref<ChatTarget>({})
// 会话记录面板
const sessionPaneRef = ref<SessionPaneExpose | null>(null)
// 当前对话区标题
const currentTitle = ref<string>('新对话')

// 草稿会话序号，用于生成稳定的会话身份键
let draftSeq = 0
let refreshTimer: ReturnType<typeof setTimeout> | undefined

/**
 * 当前会话空间id，草稿态为空
 */
const currentSpaceId = computed<number | undefined>(() => currentTarget.value.chatSpaceId || undefined)

onMounted(() => {
  loadModels()
})

/**
 * 会话列表加载完成后同步当前会话标题
 * @param list 会话列表
 */
function handleSessionsLoaded(list: ChatSessionItem[]): void {
  const matched = list.find(item => item.spaceId === currentSpaceId.value)
  currentTitle.value = matched ? (matched.title || '新对话') : '新对话'
}

onBeforeUnmount(() => {
  if (refreshTimer) {
    clearTimeout(refreshTimer)
  }
})

/**
 * 加载可用语言模型，按健康与权重排序后默认选中第一个
 */
function loadModels(): void {
  const query = { type: 1, status: 1, page: false }
  pageModelListAPI(query).then(res => {
    if (!isOk(res)) {
      return
    }
    // 列表行 id 由后端主键保证非空，断言收窄供下拉取值
    const rows = (res.data.rows || []) as ModelOption[]
    rows.sort(compareModelPriority)
    modelList.value = rows
    if (modelList.value.length) {
      selectedModelId.value = modelList.value[0]?.id ?? null
    } else {
      return;
    }
    sessionPaneRef.value?.loadFirst()
  })
}

/**
 * 默认模型优先级与后端 ModelFactory 选取规则保持一致：健康优先、权重降序、id降序
 * @param left 左模型
 * @param right 右模型
 */
function compareModelPriority(left: ModelOption, right: ModelOption): number {
  const leftHealthy = left.healthStatus !== 2
  const rightHealthy = right.healthStatus !== 2
  if (leftHealthy !== rightHealthy) {
    return leftHealthy ? -1 : 1
  }
  const leftWeight = left.weight ?? 100
  const rightWeight = right.weight ?? 100
  if (leftWeight !== rightWeight) {
    return rightWeight - leftWeight
  }
  return (right.id ?? 0) - (left.id ?? 0)
}

/**
 * 获取当前选中的模型
 */
function getCurrentModel(): ModelOption | undefined {
  return modelList.value.find(item => item.id === selectedModelId.value)
}

/**
 * 模型下拉展示文案：厂商-模型
 * @param model 模型
 */
function modelOptionLabel(model: ModelRow): string {
  return model.providerName ? model.providerName + '·' + model.name : model.name ?? ''
}

/**
 * 开启草稿会话，不落库，发出首条消息时再创建空间
 */
function startDraftSession(): void {
  draftSeq += 1
  const model = getCurrentModel()
  currentTitle.value = '新对话'
  currentTarget.value = {
    id: selectedModelId.value,
    name: model ? model.name : 'AI 助手',
    chatSpaceId: null,
    sessionKey: 'draft-' + draftSeq
  }
}

/**
 * 新建对话
 */
function handleNewSession(): void {
  startDraftSession()
}

/**
 * 切换会话
 */
function handleSelectSession(session: ChatSessionItem): void {
  selectedModelId.value = session.receiverId ?? null
  const model = getCurrentModel()
  currentTitle.value = session.title || '新对话'
  currentTarget.value = {
    id: session.receiverId,
    name: model ? model.name : session.receiverName,
    chatSpaceId: session.spaceId,
    sessionKey: session.spaceId
  }
}

/**
 * 懒创建会话空间，返回空间id
 */
function createSpaceForChat(): Promise<number | null> {
  const modelId = currentTarget.value.id || selectedModelId.value
  const data = { receiverId: modelId ?? undefined }
  return createAiChatSpaceAPI(data).then(res => {
    if (!isOk(res)) {
      return null
    }
    const spaceId = res.data.spaceId ?? null
    currentTarget.value.chatSpaceId = spaceId
    // 延迟刷新列表，等待服务端回填会话标题
    scheduleRefresh()
    return spaceId
  })
}

/**
 * 防抖刷新会话列表
 */
function scheduleRefresh(): void {
  if (refreshTimer) {
    clearTimeout(refreshTimer)
  }
  refreshTimer = setTimeout(() => {
    sessionPaneRef.value?.refresh()
  }, SESSION_REFRESH_DELAY)
}

/**
 * 收到对方消息时刷新会话列表，同步最新的标题与最近消息
 */
function handleMessageReceived(chatMsg: { id?: number }): void {
  if (chatMsg.id === undefined) {
    return
  }
  scheduleRefresh()
}

/**
 * 切换模型，草稿态仅切换后续使用的模型，已有会话则开启新会话
 */
function handleModelChange(modelId: number): void {
  if (!currentSpaceId.value) {
    const model = getCurrentModel()
    currentTarget.value.id = modelId
    currentTarget.value.name = model ? model.name : 'AI 助手'
    return
  }
  startDraftSession()
  ElMessage.info('已切换到新会话')
}

</script>

<style scoped lang="scss">
.aichat-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
}

.aichat-body {
  display: flex;
  align-items: stretch;
  gap: $spacing-lg;
  flex: 1;
  min-height: 0;
}

.chat-pane {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.header-select {
  width: 260px;
  margin-left: $spacing-xs;

  :deep(.el-input__wrapper),
  :deep(.el-select__wrapper) {
    border-radius: 20px;
    box-shadow: 0 0 0 1px $border-color-light inset;
    background-color: $bg-page;
    padding: 0 $spacing-md;
  }

  :deep(.el-input__wrapper.is-focus),
  :deep(.el-select__wrapper.is-focused) {
    box-shadow: 0 0 0 1px $border-color-light inset;
  }
}

.chat-panel-title-icon {
  font-size: 24px;
  color: $color-primary;
  position: relative;
  top: 2px;
}

.chat-panel-title {
  margin-left: $spacing-xs;
  font-size: 16px;
  font-weight: 600;
  color: $color-text-primary;
}

.chat-welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: $spacing-sm;
  min-height: 360px;
  padding: $spacing-xl 0;
}

.chat-welcome-icon {
  font-size: 80px;
  color: $color-primary;
  opacity: 0.85;
}

.chat-welcome-title {
  font-size: 18px;
  font-weight: 600;
  color: $color-text-primary;
}

.chat-welcome-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}
</style>
