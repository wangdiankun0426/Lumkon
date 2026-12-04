<template>
  <div class="chat-panel">
    <!-- 标题栏 -->
    <div class="chat-panel-header">
      <slot name="header-left">
        <el-icon class="chat-panel-header-icon">
          <ChatDotRound />
        </el-icon>
        <span v-if="target && target.id">{{ target.name }}</span>
        <span
            v-else
            class="chat-panel-header-tip"
        >请选择聊天对象</span>
      </slot>
      <div class="chat-panel-header-right">
        <slot name="header-right"></slot>
        <el-tooltip
            v-if="activeSpaceId"
            content="聊天记录"
            placement="bottom"
        >
          <span
              class="toolbar-btn"
              @click="openChatMessage"
          >
            <el-icon><MoreFilled /></el-icon>
          </span>
        </el-tooltip>
      </div>
    </div>

    <!-- 消息区 -->
    <el-scrollbar
        ref="scrollbarRef"
        class="chat-body"
        always
        @scroll="onScroll"
    >
      <div
          v-if="historyLoading"
          class="chat-tip chat-history-loading"
      >正在加载历史消息...</div>
      <slot
          v-if="!chatMessageList.length"
          name="empty"
      >
        <el-divider border-style="dashed">
          <span class="chat-tip">暂无最新消息</span>
        </el-divider>
      </slot>
      <div
          v-for="(chatMsg, idx) in chatMessageList"
          :key="idx"
          class="chat-item"
          :class="{ 'chat-item-self': chatMsg.senderId === userInfo.id }"
      >
        <el-divider
            v-if="chatMsg.unreadStart"
            class="chat-unread-divider"
            border-style="dashed"
        >
          <span class="chat-tip">以下是最新消息</span>
        </el-divider>
        <!-- 消息头部 -->
        <div class="chat-header">
          <user-avatar
              v-if="chatMsg.senderId === userInfo.id || targetType === 'user'"
              :user-id="chatMsg.senderId"
              :size="28"
          />
          <div
              v-else
              class="chat-avatar chat-avatar-ai"
              :class="'chat-avatar-' + targetType"
          >
            <el-icon>
              <MagicStick v-if="targetType === 'agent'" />
              <Cpu v-else />
            </el-icon>
          </div>
          <span class="chat-time">
            {{ chatMsg.createdDt }}
          </span>
        </div>
        <!-- 我方消息内容 -->
        <div
            v-if="chatMsg.senderId === userInfo.id"
            class="chat-bubble-wrap"
        >
          <!-- 悬浮工具条 -->
          <div
              v-if="!parseSticker(chatMsg.message)"
              class="chat-bubble-toolbar"
          >
            <el-tooltip
                content="复制"
                placement="top"
            >
              <span
                  class="toolbar-btn"
                  @click="copyMessage(chatMsg.message)"
              >
                <el-icon><CopyDocument /></el-icon>
              </span>
            </el-tooltip>
          </div>
          <div
              class="chat-bubble chat-bubble-user"
              :class="{ 'chat-bubble-sticker': parseSticker(chatMsg.message) }"
          >
            <div
                v-if="chatMsg.images && chatMsg.images.length"
                class="chat-images"
            >
              <template
                  v-for="img in chatMsg.images"
                  :key="img.objId"
              >
                <img
                    v-if="resolveImageUrl(img)"
                    class="chat-image"
                    :src="resolveImageUrl(img)"
                    alt="图片消息"
                />
              </template>
            </div>
            <span
                v-if="parseSticker(chatMsg.message)"
                class="chat-sticker"
            >{{ parseSticker(chatMsg.message) }}</span>
            <v-md-preview
                v-else
                class="chat-msg"
                :text="chatMsg.message"
            />
          </div>
        </div>
        <!-- 对方消息内容 -->
        <div
            v-else
            class="chat-bubble-wrap"
        >
          <!-- 悬浮工具条 -->
          <div
              v-if="chatMsg.message && !parseSticker(chatMsg.message)"
              class="chat-bubble-toolbar"
          >
            <el-tooltip
                content="复制"
                placement="top"
            >
              <span
                  class="toolbar-btn"
                  @click="copyMessage(chatMsg.message)"
              >
                <el-icon><CopyDocument /></el-icon>
              </span>
            </el-tooltip>
            <el-tooltip
                v-if="aiChat && chatMsg.traceId"
                content="查看链路"
                placement="top"
            >
              <span
                  v-hasPermi="['llm:trace:query']"
                  class="toolbar-btn"
                  @click="openTraceDetail(chatMsg)"
              >
                <el-icon><Connection /></el-icon>
              </span>
            </el-tooltip>
          </div>
          <div
              class="chat-bubble chat-bubble-agent"
              :class="{ 'chat-bubble-sticker': parseSticker(chatMsg.message), 'chat-bubble-error': chatMsg.errorType }"
          >
            <!-- 思考内容：占位期间只有状态，服务端推送思考过程后展示在状态下方，回复结束自动折叠 -->
            <template v-if="chatMsg.thinkingContent || chatMsg.thinkingPending">
              <div
                  class="thinking-header"
                  :class="{ 'thinking-toggle': chatMsg.thinkingContent }"
                  @click="toggleThinking(chatMsg)"
              >
                <el-icon
                    v-if="!chatMsg.thinkingDone"
                    class="thinking-loading"
                ><Loading /></el-icon>
                <span class="thinking-label">{{ thinkingLabel(chatMsg) }}</span>
                <el-icon
                    v-if="chatMsg.thinkingContent"
                    class="thinking-arrow"
                    :class="{ 'thinking-arrow-open': !chatMsg.thinkingCollapsed }"
                ><ArrowRight /></el-icon>
              </div>
              <div
                  v-if="chatMsg.thinkingContent && !chatMsg.thinkingCollapsed"
                  class="thinking-content"
              >{{ chatMsg.thinkingContent }}</div>
            </template>
            <!-- 正式内容：统一走Markdown，贴纸消息渲染为大表情 -->
            <template v-if="chatMsg.message">
              <div
                  v-if="chatMsg.thinkingContent"
                  class="thinking-divider"
              ></div>
              <span
                  v-if="parseSticker(chatMsg.message)"
                  class="chat-sticker"
              >{{ parseSticker(chatMsg.message) }}</span>
              <v-md-preview
                  v-else
                  class="chat-msg"
                  :text="chatMsg.message"
              />
            </template>
            <!-- 引用 -->
            <llm-references
                v-if="targetType === 'agent' && chatMsg.references && chatMsg.references.length"
                :references="chatMsg.references"
            />
            <workflow-instance-list
                v-if="targetType === 'agent' && chatMsg.workflowInstances && chatMsg.workflowInstances.length"
                :instances="chatMsg.workflowInstances"
            />
            <!-- 失败重试 -->
            <div
                v-if="canRetry(chatMsg)"
                class="chat-error-actions"
            >
              <span
                  class="chat-retry-btn"
                  @click="handleRetry(chatMsg)"
              >
                <el-icon><RefreshRight /></el-icon>
                <span>重试</span>
              </span>
            </div>
          </div>
        </div>
      </div>
    </el-scrollbar>

    <!-- 输入区：回车发送、Shift + 回车换行 -->
    <div class="chat-footer">
      <div
          v-if="selectedImages.length"
          class="chat-image-strip"
      >
        <div
            v-for="img in selectedImages"
            :key="img.objId"
            class="chat-image-thumb"
        >
          <img
              :src="img.url"
              alt="已选图片"
          />
          <span
              class="chat-image-remove"
              @click="removeSelectedImage(img)"
          >
            <el-icon><Close /></el-icon>
          </span>
        </div>
      </div>
      <input
          ref="imageInputRef"
          type="file"
          accept=".jpg,.jpeg,.png"
          multiple
          class="chat-image-input"
          @change="handleImagePick"
      />
      <div
          class="chat-input-box"
          :class="{ 'chat-input-box-toolbar': enableEmoji || aiChat, 'chat-input-box-disabled': inputDisabled }"
      >
        <el-input
            ref="inputRef"
            v-model="message"
            :rows="4"
            type="textarea"
            :maxlength="maxLength"
            show-word-limit
            :placeholder="inputPlaceholder"
            :disabled="inputDisabled"
            @keydown.enter="handleEnter"
        />
        <div
            v-if="enableEmoji || aiChat"
            class="chat-input-toolbar"
        >
          <el-popover
              v-if="enableEmoji"
              v-model:visible="emojiVisible"
              placement="top-start"
              trigger="click"
              :width="352"
          >
            <template #reference>
              <span
                  class="toolbar-btn chat-emoji-btn"
                  :class="{ 'toolbar-btn-disabled': inputDisabled }"
              >
                <el-icon><EmojiIcon /></el-icon>
              </span>
            </template>
            <emoji-picker
                @select="insertEmoji"
                @sticker="sendSticker"
            />
          </el-popover>
          <el-tooltip
              v-if="aiChat"
              content="发送图片"
              placement="top"
          >
            <span
                class="toolbar-btn chat-emoji-btn"
                :class="{ 'toolbar-btn-disabled': inputDisabled || imageUploading }"
                @click="pickImages"
            >
              <el-icon><Picture /></el-icon>
            </span>
          </el-tooltip>
        </div>
      </div>
    </div>

    <!-- 聊天记录 -->
    <chat-msg-record
        v-model="recordDrawer"
        :title="recordTitle"
        :space-id="activeSpaceId"
        :target-type="targetType"
    />

    <!-- 调用链路明细 -->
    <trace-detail-drawer
        v-model="traceDrawerVisible"
        :trace-id="activeTraceId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick, onMounted, onBeforeUnmount } from 'vue'
import type { InputInstance, ScrollbarInstance } from 'element-plus'
import router from '@/router/index'
import { ElMessage } from 'element-plus'
import { MagicStick, Cpu, ChatDotRound, CopyDocument, Loading, ArrowRight, Clock, MoreFilled, Connection, RefreshRight, Picture, Close } from '@element-plus/icons-vue'
import { createChatSpaceAPI } from '@/api/chat/space'
import type { ChatSpaceCreateParams } from '@/api/chat/space'
import { retryMsgAPI } from '@/api/chat/msg'
import type { ChatMsgAttRow } from '@/api/chat/msg'
import { uploadFileAPI } from '@/api/dms/dms'
import { getCurrentDate } from '@/utils/dateUtil'
import { parseAs } from '@/utils/json'
import { isOk } from '@/types/api'
import { useChatHistory, useChatImages } from '@/components/Chat/chatMessage'
import type { ChatUiMessage } from '@/components/Chat/chatMessage'
import { parseSticker, buildStickerMessage } from '@/components/Chat/emojiData'
import { WS_ACTION, isWsFrame } from '@/types/ws'
import type { WsRecvChatMsg, WsSendChatMsg, WsSendFrame } from '@/types/ws'
import { useGetter } from '@/store/typed'
import UserAvatar from '@/components/UserAvatar/index.vue'
import ChatMsgRecord from '@/components/Chat/chatMsgRecord.vue'
import LlmReferences from '@/components/Chat/llmReferences.vue'
import WorkflowInstanceList from '@/components/Chat/workflowInstanceList.vue'
import EmojiPicker from '@/components/Chat/emojiPicker.vue'
import EmojiIcon from '@/assets/icons/emoji.vue'
import TraceDetailDrawer from '@/components/Trace/TraceDetailDrawer.vue'

/**
 * 聊天对象，父页 contact 传 ChatUserRow、agent/aichat 传本页同款局部结构
 */
interface ChatTargetLike {
  /**
   * 对象id
   */
  id?: number | null;

  /**
   * 显示名称
   */
  name?: string;

  /**
   * 会话空间id
   */
  chatSpaceId?: number | null;

  /**
   * 会话身份键
   */
  sessionKey?: string | number;
}

/**
 * 待发送图片附件，上传成功后附件id必有值，url 为本地 blob 预览地址
 */
interface ChatPendingImage {
  /**
   * 附件id
   */
  objId: number;

  /**
   * 本地预览地址
   */
  url: string;
}

const props = withDefaults(defineProps<{
  // 聊天对象 { id, name, chatSpaceId, sessionKey }
  target?: ChatTargetLike;
  // 对方类型：agent=智能体，model=模型，user=用户
  targetType?: 'agent' | 'model' | 'user';
  // 懒创建会话：非空时由父组件负责创建空间并返回 spaceId
  spaceCreator?: (() => Promise<number | null>) | null;
  // 流式回复期间锁定发送，避免两条回复交叉拼接
  lockWhileStreaming?: boolean;
  // 输入内容长度上限
  maxLength?: number;
  // 输入框占位文案
  placeholder?: string;
  // 是否启用表情面板（emoji + 贴纸），AI会话不启用
  enableEmoji?: boolean;
}>(), {
  target: () => ({}),
  targetType: 'agent',
  spaceCreator: null,
  lockWhileStreaming: false,
  maxLength: 200,
  placeholder: '请输入聊天内容，回车发送，Shift + 回车换行',
  enableEmoji: false
})

const emit = defineEmits<{
  // 收到对方消息时触发，父组件用于更新用户列表未读数
  (e: 'message-received', chatMsg: WsRecvChatMsg): void;
  // 聊天空间创建成功时触发，payload: { targetId, spaceId, sessionKey }
  (e: 'space-created', payload: { targetId?: number; spaceId?: number; sessionKey?: string | number }): void;
}>()

const userInfoGetter = useGetter('user/getUserInfo')
const tokenGetter = useGetter('user/getToken')
// 组件内仅消费用户id，未登录场景按空对象处理
const userInfo = computed(() => userInfoGetter.value || { id: undefined })

const websocket = ref<WebSocket | null>(null)
// websocket 是否已连接，断开与重连期间为false，用于锁定输入框
const connected = ref<boolean>(false)
const message = ref<string>('')
const inputRef = ref<InputInstance | null>(null)
const emojiVisible = ref<boolean>(false)
const scrollbarRef = ref<ScrollbarInstance | null>(null)
const recordDrawer = ref<boolean>(false)
const recordTitle = ref<string>('')
const traceDrawerVisible = ref<boolean>(false)
const activeTraceId = ref<string>('')
const activeSpaceId = ref<number | null>((props.target && props.target.chatSpaceId) || null)
const sending = ref<boolean>(false)
// 重试中的回复气泡，可能位于列表中部，帧路由优先按它定位
const retryingReply = ref<ChatUiMessage | null>(null)

// 可重试错误分类，后端枚举强制判定，此处仅控按钮显隐
const RETRYABLE_ERROR_TYPES: string[] = ['RATE_LIMIT', 'TIMEOUT', 'SERVER', 'NETWORK']

// 图片输入限制，与后端守护一致
const MAX_IMAGE_COUNT = 3
const MAX_IMAGE_SIZE = 5 * 1024 * 1024
const IMAGE_MIME_TYPES: string[] = ['image/jpeg', 'image/png']

const selectedImages = ref<ChatPendingImage[]>([])
const imageUploading = ref<boolean>(false)
const imageInputRef = ref<HTMLInputElement | null>(null)
const { resolveImageUrl, dispose: disposeImageUrls } = useChatImages()

// 消息列表与历史分页加载
const {
  list: chatMessageList,
  loading: historyLoading,
  loadUnread,
  loadMore,
  onScroll,
  isScrollable,
  scrollToBottom,
  reset: resetHistory
} = useChatHistory(activeSpaceId, scrollbarRef)

// 组件是否已销毁，避免销毁后触发 onclose 自动重连
let destroyed = false

const currentTargetId = computed(() => props.target && props.target.id)

// 是否为AI会话：AI会话一个会话一个空间，按spaceId过滤消息；用户会话按发送人过滤
const aiChat = computed<boolean>(() => props.targetType !== 'user')

/**
 * 会话身份键，AI会话由父组件提供稳定的 sessionKey，其余沿用对象id
 */
function targetKey(): string {
  const target: ChatTargetLike = props.target || {}
  if (target.sessionKey) {
    return 'k:' + target.sessionKey
  }
  return 'i:' + (target.id || '')
}

// 已加载的会话身份键
let lastLoadedKey = targetKey()

/**
 * 空间id变化只同步，不重新加载，避免懒创建回填时清空刚发出的提问
 */
watch(() => props.target && props.target.chatSpaceId, (val: number | null | undefined) => {
  activeSpaceId.value = val || null
})

/**
 * 会话身份变化时重新初始化当前对话
 */
watch(() => [props.target && props.target.id, props.target && props.target.sessionKey], () => {
  const key = targetKey()
  if (key === lastLoadedKey) {
    return
  }
  lastLoadedKey = key
  activeSpaceId.value = (props.target && props.target.chatSpaceId) || null
  initChat()
})

onMounted(() => {
  initWebsocket()
  if (currentTargetId.value) {
    initChat()
  }
})

onBeforeUnmount(() => {
  destroyed = true
  clearSelectedImages()
  disposeImageUrls()
  if (websocket.value) {
    // 先清空回调再 close，避免异步 close 事件触发时 websocket.value 已为 null
    websocket.value.onclose = null
    websocket.value.onerror = null
    websocket.value.onmessage = null
    websocket.value.onopen = null
    websocket.value.close()
    websocket.value = null
  }
})

/**
 * 初始化当前对话
 */
function initChat(): void {
  clearSelectedImages()
  resetHistory()
  ensureChatSpace()
}

/**
 * 触发图片选择
 */
function pickImages(): void {
  if (inputDisabled.value || imageUploading.value) {
    return
  }
  imageInputRef.value?.click()
}

/**
 * 处理选中的图片：前端先校验格式大小数量，逐张上传后挂入待发送缩略图
 * @param e 文件选择事件
 */
async function handleImagePick(e: Event): Promise<void> {
  // 文件选择事件的目标恒为该 input 元素，断言收窄取 files
  const input = e.target as HTMLInputElement
  const files = Array.from(input.files || [])
  input.value = ''
  if (!files.length) {
    return
  }
  const validFiles: File[] = []
  for (const file of files) {
    if (!IMAGE_MIME_TYPES.includes(file.type)) {
      ElMessage.warning('仅支持 jpg、jpeg、png 格式图片')
      continue
    }
    if (file.size > MAX_IMAGE_SIZE) {
      ElMessage.warning('单张图片不能超过5MB')
      continue
    }
    validFiles.push(file)
  }
  if (selectedImages.value.length + validFiles.length > MAX_IMAGE_COUNT) {
    ElMessage.warning('每条消息最多发送3张图片')
    return
  }
  imageUploading.value = true
  try {
    for (const file of validFiles) {
      const res = await uploadFileAPI(file)
      if (!isOk(res)) {
        continue
      }
      // 上传成功返回的附件id由后端主键保证非空，断言为待发送图片必填
      const objId = res.data.id as number
      selectedImages.value.push({ objId, url: URL.createObjectURL(file) })
    }
  } finally {
    imageUploading.value = false
  }
}

/**
 * 移除待发送图片
 * @param img 已选图片
 */
function removeSelectedImage(img: ChatPendingImage): void {
  const index = selectedImages.value.indexOf(img)
  if (index >= 0) {
    selectedImages.value.splice(index, 1)
  }
  URL.revokeObjectURL(img.url)
}

/**
 * 清空待发送图片并释放本地预览地址
 */
function clearSelectedImages(): void {
  selectedImages.value.forEach(img => URL.revokeObjectURL(img.url))
  selectedImages.value = []
}

/**
 * 确保聊天空间已创建，存在则加载历史消息
 */
function ensureChatSpace(): void {
  if (activeSpaceId.value) {
    loadChatMessageList()
    return
  }
  // 懒创建模式：空间由父组件在首条消息发出时创建
  if (props.spaceCreator) {
    return
  }
  const data: ChatSpaceCreateParams = {
    senderId: userInfo.value.id,
    receiverId: props.target.id ?? undefined
  }
  createChatSpaceAPI(data).then(res => {
    if (!isOk(res)) {
      return
    }
    emit('space-created', {
      targetId: props.target.id ?? undefined,
      spaceId: res.data.spaceId,
      sessionKey: props.target.sessionKey
    })
  })
}

/**
 * 加载当前会话的首屏消息：未读消息 + 内容不足一屏时补一页种子，更早的历史由滚动到顶部时按页加载
 */
function loadChatMessageList(): void {
  loadUnread()
    .then(() => nextTick())
    .then(() => {
      // 只补一页，避免未滚动就把历史全部拉出来
      if (chatMessageList.value.length && isScrollable()) {
        return
      }
      return loadMore()
    })
    .then(scrollToBottom)
}

/**
 * 判断消息是否属于当前会话
 * 自己账号发出的消息按接收人判断（多端登录时服务端会回推），对方消息按发送人判断
 */
function isCurrentSpaceMsg(chatMsg: WsRecvChatMsg): boolean {
  if (!aiChat.value) {
    if (chatMsg.senderId === userInfo.value.id) {
      return currentTargetId.value === chatMsg.receiverId
    }
    return currentTargetId.value === chatMsg.senderId
  }
  if (!chatMsg.spaceId) {
    return false
  }
  return chatMsg.spaceId === activeSpaceId.value
}

/**
 * 输入框回车：回车直接发送，Shift + 回车换行
 * @param evt 键盘事件，el-input 上抛类型含通用 Event，回车恒为键盘事件
 */
function handleEnter(evt: Event | KeyboardEvent): void {
  if (!(evt instanceof KeyboardEvent)) {
    return
  }
  const e = evt
  // 中文输入法组词过程中的回车是「选词确认」，不能当作发送
  if (e.isComposing || e.keyCode === 229) {
    return
  }
  // Shift + 回车保留换行
  if (e.shiftKey) {
    return
  }
  e.preventDefault()
  sendMessage()
}

/**
 * 发送输入框内容
 */
function sendMessage(): void {
  const content = message.value.trim()
  if (!content) {
    return
  }
  doSend(content).then((sent: boolean) => {
    if (sent) {
      message.value = ''
    }
  })
}

/**
 * 发送贴纸：点击即发出一条贴纸消息并关闭表情面板
 * @param sticker 贴纸表情
 */
function sendSticker(sticker: string): void {
  emojiVisible.value = false
  doSend(buildStickerMessage(sticker))
}

/**
 * 发送聊天内容
 * @param content 消息内容
 * @returns 是否发送成功
 */
async function doSend(content: string): Promise<boolean> {
  // 会话创建中或回复期间不允许重复发送
  if (sending.value || replyLocked.value) {
    return false
  }
  // 懒创建：首条消息发出前先创建空间
  if (!activeSpaceId.value) {
    if (!props.spaceCreator) {
      return false
    }
    sending.value = true
    const spaceId = await props.spaceCreator()
    sending.value = false
    if (!spaceId) {
      return false
    }
    activeSpaceId.value = spaceId
  }
  const chatMsg: ChatUiMessage = {
    spaceId: activeSpaceId.value ?? undefined,
    senderId: userInfo.value.id,
    receiverId: props.target.id ?? undefined,
    message: content,
    createdDt: getCurrentDate()
  }
  const dataContent: WsSendFrame = { action: WS_ACTION.msg, chatMsg: chatMsg }
  if (aiChat.value && selectedImages.value.length) {
    chatMsg.images = selectedImages.value.map(img => ({ objId: img.objId, url: img.url }))
    dataContent.imageIds = selectedImages.value.map(img => img.objId)
  }
  websocket.value?.send(JSON.stringify(dataContent))
  chatMessageList.value.push(chatMsg)
  selectedImages.value = []
  // AI首响有延迟，本地先挂一个占位气泡，服务端首个思考/回复消息会复用它
  if (aiChat.value) {
    createReply({
      spaceId: activeSpaceId.value ?? undefined,
      senderId: props.target.id ?? undefined,
      receiverId: userInfo.value.id
    }, true)
  }
  scrollToBottom()
  return true
}

/**
 * 在输入框光标处插入 emoji，插入后光标移到表情之后
 * @param emoji 表情字符
 */
function insertEmoji(emoji: string): void {
  const textarea = inputRef.value?.textarea
  if (!textarea) {
    return
  }
  const start = textarea.selectionStart ?? 0
  const end = textarea.selectionEnd ?? 0
  message.value = message.value.slice(0, start) + emoji + message.value.slice(end)
  nextTick(() => {
    const caret = start + emoji.length
    textarea.focus()
    textarea.setSelectionRange(caret, caret)
  })
}

/**
 * 打开聊天记录
 */
function openChatMessage(): void {
  if (!activeSpaceId.value) {
    return
  }
  recordTitle.value = '与 ' + (props.target.name ?? '') + ' 的聊天记录'
  recordDrawer.value = true
}

/**
 * 打开AI回复的调用链路明细
 * @param chatMsg 消息
 */
function openTraceDetail(chatMsg: ChatUiMessage): void {
  activeTraceId.value = chatMsg.traceId ?? ''
  traceDrawerVisible.value = true
}

/**
 * 复制消息内容到剪贴板
 */
function copyMessage(text?: string): void {
  if (!text) {
    return
  }
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(() => {
      ElMessage.success('已复制')
    }).catch(() => {
      ElMessage.warning('复制失败 请手动选择文本复制')
    })
    return
  }
  const textarea = document.createElement('textarea')
  textarea.value = text
  textarea.style.position = 'fixed'
  textarea.style.opacity = '0'
  document.body.appendChild(textarea)
  textarea.select()
  try {
    document.execCommand('copy')
    ElMessage.success('已复制')
  } catch {
    ElMessage.warning('复制失败 请手动选择文本复制')
  }
  document.body.removeChild(textarea)
}

/**
 * 初始化 websocket
 */
function initWebsocket(): void {
  if (!('WebSocket' in window)) {
    ElMessage.error('当前浏览器 不支持聊天通信协议')
    return
  }
  if (websocket.value) {
    websocket.value.close()
    websocket.value = null
  }
  const token = tokenGetter.value
  if (!token) {
    return
  }
  const wsBaseUrl = process.env.BASE_HTTP_API.replace(/^http:/, 'ws:').replace(/^https:/, 'wss:')
  websocket.value = new WebSocket(`${wsBaseUrl}/ws/chat?sessionId=${token}`)
  websocket.value.onerror = setErrorMessage
  websocket.value.onopen = setOnopenMessage
  websocket.value.onmessage = setOnmessageMessage
  websocket.value.onclose = setOncloseMessage
}

/**
 * 连接错误时回调
 */
function setErrorMessage(): void {
  console.log('webSocket connection error, readyState: ' + (websocket.value?.readyState ?? ''))
  // 连接不可用，锁定输入框等待重连
  connected.value = false
}

/**
 * 连接成功时回调
 */
function setOnopenMessage(): void {
  console.log('webSocket connected, readyState: ' + (websocket.value?.readyState ?? ''))
  // 连接可用，解锁输入框
  connected.value = true
  const chatMsg: WsSendChatMsg = { senderId: userInfo.value.id }
  const dataContent: WsSendFrame = { action: WS_ACTION.connect, chatMsg: chatMsg }
  websocket.value?.send(JSON.stringify(dataContent))
}

/**
 * 获取进行中的AI回复气泡
 * 服务端落库后的消息一定带id，用户自己发的消息senderId为自己，两者都不算进行中
 * @returns 进行中的气泡，没有则返回null
 */
function ongoingReply(): ChatUiMessage | null {
  if (retryingReply.value) {
    return retryingReply.value
  }
  if (!chatMessageList.value.length) {
    return null
  }
  const lastMsg = chatMessageList.value[chatMessageList.value.length - 1]
  if (!lastMsg || lastMsg.id !== undefined || lastMsg.senderId === userInfo.value.id) {
    return null
  }
  return lastMsg
}

/**
 * 判断失败消息是否可重试
 * @param chatMsg 消息
 * @returns 可重试返回true
 */
function canRetry(chatMsg: ChatUiMessage): boolean {
  return !!chatMsg.errorType && RETRYABLE_ERROR_TYPES.includes(chatMsg.errorType)
}

/**
 * 重试失败消息：乐观转换为等待气泡并发起HTTP重试，流式回复仍走WS推送
 * @param chatMsg 失败消息
 */
function handleRetry(chatMsg: ChatUiMessage): void {
  if (!connected.value) {
    ElMessage.warning('连接服务器中 请稍候')
    return
  }
  if (streaming.value || sending.value) {
    ElMessage.warning('正在回复中 请稍候')
    return
  }
  const snapshot = {
    id: chatMsg.id,
    message: chatMsg.message,
    errorType: chatMsg.errorType,
    traceId: chatMsg.traceId,
    references: chatMsg.references,
    workflowInstances: chatMsg.workflowInstances
  }
  chatMsg.id = undefined
  chatMsg.message = ''
  chatMsg.errorType = undefined
  chatMsg.traceId = undefined
  chatMsg.references = undefined
  chatMsg.workflowInstances = undefined
  chatMsg.thinkingPending = true
  chatMsg.thinkingContent = ''
  chatMsg.thinkingDone = false
  chatMsg.thinkingCollapsed = false
  retryingReply.value = chatMsg
  const restore = (): void => {
    // 完整帧已接管气泡时不还原，避免覆盖新回复
    if (retryingReply.value !== chatMsg) {
      return
    }
    retryingReply.value = null
    chatMsg.id = snapshot.id
    chatMsg.message = snapshot.message
    chatMsg.errorType = snapshot.errorType
    chatMsg.traceId = snapshot.traceId
    chatMsg.references = snapshot.references
    chatMsg.workflowInstances = snapshot.workflowInstances
    chatMsg.thinkingPending = false
    chatMsg.thinkingDone = true
  }
  retryMsgAPI({ id: snapshot.id }).then(res => {
    if (!res || res.code !== 200) {
      restore()
    }
  }).catch(() => {
    restore()
  })
}

// 是否正在回复中
const streaming = computed<boolean>(() => !!ongoingReply())

// 回复期间锁定输入框，禁用并切换占位文案
const replyLocked = computed<boolean>(() => props.lockWhileStreaming && streaming.value)

// 未选择聊天对象、连接不可用或回复中，均禁止输入
const inputDisabled = computed<boolean>(() => !(props.target && props.target.id) || !connected.value || replyLocked.value)

// 回复结束解锁后自动聚焦，可直接继续提问
watch(inputDisabled, (disabled: boolean) => {
  if (!disabled) {
    nextTick(() => inputRef.value && inputRef.value.focus())
  }
})

// 连接不可用时优先提示重连，其次提示回复中
const inputPlaceholder = computed<string>(() => {
  if (!connected.value) {
    return '连接服务器中...'
  }
  return replyLocked.value ? '正在回复中 请稍候' : props.placeholder
})

/**
 * 思考区状态文案，智能体区分思考中与思考完成，模型只有等待回复
 * @param chatMsg 消息
 * @returns 状态文案
 */
function thinkingLabel(chatMsg: ChatUiMessage): string {
  if (props.targetType !== 'agent') {
    return '正在回复...'
  }
  return chatMsg.thinkingDone ? '思考完成' : '思考中...'
}

/**
 * 新建AI回复气泡，思考内容与正式内容分两段展示
 * @param chatMsg 服务端消息
 * @param pending 是否为本地占位气泡，等待服务端首个响应
 * @returns 新建的气泡
 */
function createReply(chatMsg: WsRecvChatMsg, pending?: boolean): ChatUiMessage {
  const reply: ChatUiMessage = {
    spaceId: chatMsg.spaceId,
    senderId: chatMsg.senderId,
    receiverId: chatMsg.receiverId,
    createdDt: chatMsg.createdDt || getCurrentDate(),
    thinkingPending: !!pending,
    thinkingContent: '',
    thinkingDone: !pending,
    thinkingCollapsed: false,
    message: '',
    references: undefined,
    workflowInstances: undefined,
    traceId: chatMsg.traceId || undefined,
    errorType: chatMsg.errorType || undefined
  }
  chatMessageList.value.push(reply)
  return reply
}

/**
 * 处理思考状态消息，思考内容追加到当前回复气泡
 * @param chatMsg 服务端消息
 */
function handleThinking(chatMsg: WsRecvChatMsg): void {
  const reply = ongoingReply() || createReply(chatMsg)
  // 思考消息先于正式内容到达，思考尚未结束，展开思考过程
  reply.thinkingDone = false
  reply.thinkingCollapsed = false
  reply.thinkingContent = (reply.thinkingContent ?? '') + (chatMsg.message ?? '')
  scrollToBottom()
}

/**
 * 折叠/展开思考内容
 * @param chatMsg 消息
 */
function toggleThinking(chatMsg: ChatUiMessage): void {
  if (!chatMsg.thinkingContent) {
    return
  }
  chatMsg.thinkingCollapsed = !chatMsg.thinkingCollapsed
}

/**
 * 处理回复内容，流式分片逐块累加，完整消息直接覆盖，避免同一段内容重复展示
 * @param chatMsg 服务端消息
 * @param references RAG参考文档
 */
function handleReply(chatMsg: WsRecvChatMsg, references?: ChatMsgAttRow[]): void {
  const isComplete = chatMsg.id !== undefined
  const reply = ongoingReply() || createReply(chatMsg)
  // 收到正式内容即视为思考结束，思考区保持展开，完整消息到达后再折叠
  reply.thinkingDone = true
  reply.thinkingPending = false
  if (isComplete) {
    reply.thinkingCollapsed = true
    reply.id = chatMsg.id
    reply.traceId = chatMsg.traceId || reply.traceId
    reply.errorType = chatMsg.errorType || undefined
    // 完整消息携带全量答案，覆盖已累加的分片
    if (chatMsg.message) {
      reply.message = chatMsg.message
    }
    if (chatMsg.images && chatMsg.images.length) {
      reply.images = chatMsg.images
    }
    if (chatMsg.workflowInstances && chatMsg.workflowInstances.length) {
      reply.workflowInstances = chatMsg.workflowInstances
    }
    if (retryingReply.value === reply) {
      retryingReply.value = null
    }
    // 其他终端仍留着同id旧失败气泡，完整帧到达后移除
    const dupIndex = chatMessageList.value.findIndex(item => item !== reply && item.id === chatMsg.id)
    if (dupIndex >= 0) {
      chatMessageList.value.splice(dupIndex, 1)
    }
  } else {
    reply.message = (reply.message ?? '') + (chatMsg.message ?? '')
  }
  if (references && references.length) {
    reply.references = references
  }
  scrollToBottom()
}

/**
 * 处理自己账号发出的消息：本端乐观插入后服务端回推的、或其他终端发出后广播过来的
 * 本端乐观插入的那条没有服务端id，按发送人+接收人+内容从列表尾部找最近一条未落库的回填id，找不到则直接追加
 * @param chatMsg 服务端消息
 */
function adoptSelfMsg(chatMsg: WsRecvChatMsg): void {
  // 自己发的消息一定是落库后的完整消息
  if (chatMsg.id === undefined) {
    return
  }
  // 同一条消息重复到达时按id去重
  if (chatMessageList.value.some(item => item.id === chatMsg.id)) {
    return
  }
  for (let i = chatMessageList.value.length - 1; i >= 0; i--) {
    const item = chatMessageList.value[i]
    // 只认尚未落库的本地乐观消息
    if (!item || item.id !== undefined || item.senderId !== chatMsg.senderId
        || item.receiverId !== chatMsg.receiverId || item.message !== chatMsg.message) {
      continue
    }
    // 回填服务端id，后续按id去重与历史合并都依赖它；createdDt保留本地时间
    item.id = chatMsg.id
    return
  }
  // 本地没有乐观副本，说明是其他终端发出的，追加展示
  chatMessageList.value.push(chatMsg)
  scrollToBottom()
}

/**
 * 收到消息时回调
 */
function setOnmessageMessage(event: MessageEvent): void {
  const parse = parseAs<unknown>(event.data)
  if (!isWsFrame(parse)) {
    return
  }
  const chatMsg = parse.chatMsg
  // 实时帧只携带imageIds，历史列表才由后端补images，这里补齐供气泡渲染
  if (parse.imageIds && parse.imageIds.length && !chatMsg.images) {
    chatMsg.images = parse.imageIds.map(objId => ({ objId }))
  }
  if (parse.workflowInstances && parse.workflowInstances.length) {
    chatMsg.workflowInstances = parse.workflowInstances
  }
  // 自己账号发出的消息由其他端广播而来，不需要签收与已读
  const selfMsg = chatMsg.senderId === userInfo.value.id
  // 带id的是落库后的完整消息，推送到当前端即表示已送达，用户是否正在看这个会话不影响签收
  if (!selfMsg && chatMsg.id !== undefined) {
    const dataContent: WsSendFrame = { action: WS_ACTION.sign, chatMsg: chatMsg }
    websocket.value?.send(JSON.stringify(dataContent))
  }
  // 仅处理当前会话的消息
  if (!isCurrentSpaceMsg(chatMsg)) {
    return
  }
  // 自己账号发出的消息：多端同步回推，只做去重或追加，不走签收、已读与AI回复拼接
  if (selfMsg) {
    adoptSelfMsg(chatMsg)
    return
  }
  // 思考状态消息
  if (parse.action === WS_ACTION.thinking) {
    handleThinking(chatMsg)
    return
  }
  // 带id的完整消息已展示在当前会话，用户看到了内容，回发已读
  if (chatMsg.id !== undefined) {
    const readFrame: WsSendFrame = { action: WS_ACTION.read, chatMsg: { id: chatMsg.id } }
    websocket.value?.send(JSON.stringify(readFrame))
    // 通知父组件：收到对方消息，父组件用于刷新会话列表
    emit('message-received', chatMsg)
  }
  handleReply(chatMsg, parse.references)
}

/**
 * 收尾进行中的AI回复气泡，避免一直停在思考中
 */
function finalizePendingReply(): void {
  const reply = ongoingReply()
  if (reply) {
    reply.thinkingDone = true
    reply.thinkingPending = false
    reply.thinkingCollapsed = true
  }
  retryingReply.value = null
}

/**
 * 连接关闭时回调，组件未销毁时自动重连
 */
function setOncloseMessage(event: CloseEvent): void {
  console.log('webSocket closed, readyState: ' + (websocket.value?.readyState ?? ''))
  // 未授权关闭码表示登录失效，停止重连并跳转登录
  if (event && event.code === 4401) {
    destroyed = true
    connected.value = false
    ElMessage.warning('登录已失效，请重新登录')
    router.push('/login')
    return
  }
  // 连接不可用，锁定输入框等待重连
  connected.value = false
  if (destroyed) {
    return
  }
  // 连接断开后本次回复不会再送达，收尾进行中的气泡
  finalizePendingReply()
  initWebsocket()
}
</script>

<style scoped lang="scss">
@use "@/components/Chat/chatMarkdown" as chatMd;

.chat-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding-left: $spacing-md;
  overflow: hidden;
  box-sizing: border-box;
}

.chat-panel-header {
  display: flex;
  align-items: center;
  gap: $spacing-xs;
  font-size: 16px;
  margin-bottom: $spacing-md;
}

.chat-panel-header-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: $spacing-sm;

  .toolbar-btn {
    border: none;
  }
}

.chat-panel-header-icon {
  font-size: 22px;
  position: relative;
  top: 2px;
}

.chat-panel-header-tip {
  font-size: 12px;
  color: $color-text-placeholder;
}

.chat-body {
  flex: 1;
  min-height: 0;
  background-color: $bg-page;
  border: 1px solid $border-color;
  border-radius: $border-radius-md;
  margin-bottom: $spacing-md;
  overflow: hidden;
}

.chat-tip {
  font-size: 12px;
  color: $color-text-placeholder;
}

.chat-history-loading {
  padding: $spacing-sm;
  text-align: center;
}

/* 未读起点分隔线：撑满消息行宽 */
.chat-unread-divider {
  align-self: stretch;
  margin: 0 0 $spacing-xs;
}

.chat-item {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  margin: $spacing-md $spacing-sm;
  align-items: flex-start;
  padding: 0 $spacing-sm;
}

.chat-item-self {
  align-items: flex-end;
  padding: 0 $spacing-sm;
}

.chat-header {
  display: flex;
  align-items: center;
  gap: $spacing-xs;
}

.chat-item-self .chat-header {
  flex-direction: row-reverse;
}

.chat-avatar {
  flex-shrink: 0;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;

  .el-icon {
    font-size: 16px;
  }
}

.chat-avatar-ai {
  color: $color-text-white;
}

.chat-avatar-agent {
  background-color: $agent-theme-purple;
}

.chat-avatar-model {
  background-color: $agent-theme-cyan;
}

.chat-time {
  color: $color-text-placeholder;
  font-size: 12px;
}

.chat-bubble-wrap {
  position: relative;
}

.chat-item-self .chat-bubble-wrap {
  max-width: 80%;
}

.chat-bubble {
  padding: $spacing-sm $spacing-md;
  border-radius: $border-radius-md;
  word-break: break-word;
}

.chat-bubble-toolbar {
  position: absolute;
  right: 0;
  top: 100%;
  padding-top: $spacing-xs;
  display: flex;
  gap: $spacing-xs;
  opacity: 0;
  pointer-events: none;
  transition: opacity $transition-fast;
}

.chat-bubble-wrap:hover .chat-bubble-toolbar {
  opacity: 1;
  pointer-events: auto;
}

.toolbar-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 25px;
  height: 25px;
  border-radius: $border-radius-sm;
  background-color: $bg-card;
  border: 1px solid $border-color;
  color: $color-text-secondary;
  cursor: pointer;
  transition: $transition-fast;

  &:hover {
    color: $color-primary;
    border-color: $color-primary;
  }

  .el-icon {
    font-size: 16px;
  }
}

.chat-bubble-agent {
  background-color: $bg-card;
  color: $color-text-primary;
  box-shadow: 0 1px 2px $overlay-black-weak;
}

// 失败气泡淡红底红描边，与正常回复区分
.chat-bubble-error {
  background-color: $el-color-danger-light-9;
  border: 1px solid $el-color-danger;
}

.chat-error-actions {
  margin-top: $spacing-xs;
}

.chat-retry-btn {
  display: inline-flex;
  align-items: center;
  gap: $spacing-xs;
  font-size: 12px;
  color: $el-color-danger;
  cursor: pointer;

  &:hover {
    opacity: 0.8;
  }

  .el-icon {
    font-size: 14px;
  }
}

.thinking-header {
  display: flex;
  align-items: center;
  gap: $spacing-xs;
}

.thinking-toggle {
  cursor: pointer;
}

.thinking-arrow {
  font-size: 12px;
  color: $color-text-placeholder;
  transition: transform $transition-fast;
}

.thinking-arrow-open {
  transform: rotate(90deg);
}

.thinking-label {
  font-size: 12px;
  color: $color-text-secondary;
}

.thinking-loading {
  font-size: 14px;
  color: $agent-theme-orange;
}

.thinking-content {
  margin-top: $spacing-xs;
  padding-top: $spacing-xs;
  border-top: 1px dashed $border-color;
  font-size: 12px;
  color: $color-text-secondary;
  line-height: $line-height-compact;
  white-space: pre-line;
}

.thinking-divider {
  height: 1px;
  background-color: $border-color-light;
  margin: $spacing-sm 0;
}

.chat-bubble-user {
  background-color: $color-primary;
  color: $color-text-white;
}

.chat-msg {
  font-size: 14px;
  font-weight: 500;
  overflow-wrap: break-word;
  line-height: $line-height-base;
  user-select: text;
}

.chat-footer {
  flex-shrink: 0;
}

.chat-input-box {
  position: relative;
  border: 1px solid $color-primary;
  border-radius: $border-radius-md;
  background-color: $bg-card;
  transition: $transition-fast;

  :deep(.el-textarea__inner) {
    box-shadow: none;
    resize: none;
    background-color: transparent;
    padding: $spacing-sm;
  }

  :deep(.el-textarea.is-disabled .el-textarea__inner) {
    box-shadow: none;
    background-color: transparent;
  }
}

.chat-input-box-toolbar {
  :deep(.el-textarea__inner) {
    padding-bottom: 30px;
  }
}

.chat-input-box-disabled {
  background-color: $el-disabled-bg-color;
  cursor: not-allowed;
}

.chat-input-toolbar {
  position: absolute;
  left: $spacing-sm;
  bottom: $spacing-xs;
  display: flex;
  gap: $spacing-xs;
}

.chat-emoji-btn {
  width: auto;
  height: auto;
  border: none;
  background-color: transparent;

  &:hover {
    border-color: transparent;
  }

  .el-icon {
    font-size: 20px;
  }
}

.toolbar-btn-disabled {
  opacity: 0.4;
  cursor: not-allowed;
  pointer-events: none;
}

.chat-image-input {
  display: none;
}

.chat-image-strip {
  display: flex;
  gap: $spacing-xs;
  margin-bottom: $spacing-xs;
}

.chat-image-thumb {
  position: relative;
  width: 56px;
  height: 56px;
  border: 1px solid $border-color;
  border-radius: $border-radius-sm;
  overflow: hidden;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.chat-image-remove {
  position: absolute;
  top: 2px;
  right: 2px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background-color: $bg-card;
  border: 1px solid $border-color;
  color: $color-text-secondary;
  cursor: pointer;

  .el-icon {
    font-size: 12px;
  }
}

.chat-images {
  display: flex;
  flex-wrap: wrap;
  gap: $spacing-xs;
  margin-bottom: $spacing-xs;
}

.chat-image {
  max-width: 180px;
  max-height: 180px;
  border-radius: $border-radius-sm;
  object-fit: cover;
}

.chat-bubble-sticker {
  padding: 0;
  background-color: transparent;
  box-shadow: none;
}

.chat-sticker {
  font-size: 64px;
  line-height: 1.2;
  user-select: none;
}

::v-deep(.github-markdown-body) {
  @include chatMd.chat-markdown;
}
</style>
