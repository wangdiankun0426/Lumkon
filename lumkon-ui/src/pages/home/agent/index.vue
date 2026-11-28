<template>
  <div class="app-container agent-container">
    <div class="agent-body">
      <!-- 左侧会话记录 -->
      <session-pane
          ref="sessionPaneRef"
          :space-type="CHAT_SPACE_TYPE_AGENT"
          :new-disabled="!agentList.length"
          :active-space-id="currentSpaceId"
          @select="handleSelectSession"
          @new="handleNewSession"
          @loaded="handleSessionsLoaded"
      />

      <!-- 右侧聊天区 -->
      <div class="chat-pane">
        <chat
            :target="currentTarget"
            target-type="agent"
            :lock-while-streaming="true"
            :max-length="2000"
            placeholder="给智能体发送消息，回车发送，Shift + 回车换行"
            :space-creator="createSpaceForChat"
            @message-received="handleMessageReceived"
        >
          <template #header-left>
            <el-icon class="chat-panel-title-icon"><Agent /></el-icon>
            <el-select
                v-model="selectedAgentId"
                placeholder="请选择智能体"
                class="header-select"
                :disabled="!agentList.length"
                @change="handleAgentChange"
            >
              <el-option
                  v-for="agent in agentList"
                  :key="agent.id"
                  :label="agent.name"
                  :value="agent.id"
              />
            </el-select>
          </template>
          <template #empty>
            <div class="chat-welcome">
              <el-icon class="chat-welcome-icon"><Agent /></el-icon>
              <div class="chat-welcome-title">有什么可以帮你的？</div>
              <div class="chat-welcome-subtitle">点击左上角选择智能体后输入问题，即可开始对话</div>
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
import { pageAgentListAPI, type AgentRow } from '@/api/llm/agent'
import { createAiChatSpaceAPI } from '@/api/chat/space'
import { isOk } from '@/types/api'
import SessionPane from '@/components/Chat/sessionPane.vue'
import Chat from '@/components/Chat/index.vue'
import Agent from "@/assets/icons/agent.vue";

// 会话列表刷新延迟，等待服务端回填会话标题
const SESSION_REFRESH_DELAY = 800
// 会话类型，对应后端 ChatSpaceTypeEnum 的取值
const CHAT_SPACE_TYPE_AGENT = 3

/**
 * 聊天目标，草稿态无 chatSpaceId
 */
interface ChatTarget {
  /**
   * 智能体id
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
   * 接收方智能体id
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
 * 智能体选项行，后端列表行 id 恒有值
 */
interface AgentOption extends AgentRow {
  /**
   * 智能体id
   */
  id: number;
}

const agentList = ref<AgentOption[]>([])
const selectedAgentId = ref<number | null>(null)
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
  loadAgents()
})

onBeforeUnmount(() => {
  if (refreshTimer) {
    clearTimeout(refreshTimer)
  }
})

/**
 * 加载可用智能体，默认选中第一个，随后加载会话记录
 */
function loadAgents(): void {
  const query = { status: 1, page: false }
  pageAgentListAPI(query).then(res => {
    if (!isOk(res)) {
      return
    }
    // 列表行 id 由后端主键保证非空，断言收窄供下拉取值
    agentList.value = (res.data.rows || []) as AgentOption[]
    if (agentList.value.length) {
      selectedAgentId.value = agentList.value[0]?.id ?? null
    } else {
      return;
    }
    sessionPaneRef.value?.loadFirst()
  })
}

/**
 * 会话列表加载完成后同步当前会话标题
 * @param list 会话列表
 */
function handleSessionsLoaded(list: ChatSessionItem[]): void {
  const matched = list.find(item => item.spaceId === currentSpaceId.value)
  currentTitle.value = matched ? (matched.title || '新对话') : '新对话'
}

/**
 * 获取当前选中的智能体
 */
function getCurrentAgent(): AgentOption | undefined {
  return agentList.value.find(item => item.id === selectedAgentId.value)
}

/**
 * 开启草稿会话，不落库，发出首条消息时再创建空间
 */
function startDraftSession(): void {
  draftSeq += 1
  const agent = getCurrentAgent()
  currentTitle.value = '新对话'
  currentTarget.value = {
    id: selectedAgentId.value,
    name: agent ? agent.name : '智能体',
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
  selectedAgentId.value = session.receiverId ?? null
  const agent = getCurrentAgent()
  currentTitle.value = session.title || '新对话'
  currentTarget.value = {
    id: session.receiverId,
    name: agent ? agent.name : session.receiverName,
    chatSpaceId: session.spaceId,
    sessionKey: session.spaceId
  }
}

/**
 * 懒创建会话空间，返回空间id
 */
function createSpaceForChat(): Promise<number | null> {
  const agentId = currentTarget.value.id || selectedAgentId.value
  const data = { receiverId: agentId ?? undefined }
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
 * 切换智能体，草稿态仅切换后续使用的智能体，已有会话则开启新会话
 */
function handleAgentChange(agentId: number): void {
  if (!currentSpaceId.value) {
    const agent = getCurrentAgent()
    currentTarget.value.id = agentId
    currentTarget.value.name = agent ? agent.name : '智能体'
    return
  }
  startDraftSession()
  ElMessage.info('已切换到新会话')
}
</script>

<style scoped lang="scss">
.agent-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 60px);
}

.agent-body {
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
  width: 220px;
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
  color: $agent-theme-purple;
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
  color: $agent-theme-purple;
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
