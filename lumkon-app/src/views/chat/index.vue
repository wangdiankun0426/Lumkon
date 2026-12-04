<template>
  <view
      class="chat-container safe-area-page"
      :class="themeClass"
  >
    <!-- 标题栏，更多按钮与胶囊挤位走 below 模式 -->
    <PageHeader
        :title="target && target.id ? (target.name ?? '') : '请选择聊天对象'"
        :tip="!(target && target.id)"
        below
        :below-gap="4"
        @back="goBack"
    >
      <template #extra>
        <view
            v-if="target && target.chatSpaceId"
            @click="openChatDetail"
        >
          <up-icon
              name="more-dot-fill"
              size="20"
              :color="headerIconColor"
          ></up-icon>
        </view>
      </template>
    </PageHeader>

    <!-- 消息区 -->
    <scroll-view
        scroll-y="true"
        class="chat-body"
        :scroll-top="scrollTop"
        :scroll-into-view="scrollIntoView"
        @scroll="onScroll"
    >
      <view
          v-if="historyLoading"
          class="chat-tip chat-history-loading"
      >正在加载历史消息...</view>
      <view
          v-if="!chatMessageList.length"
          class="chat-divider"
      >
        <text class="chat-tip">暂无最新消息</text>
      </view>

      <view
          v-for="(chatMsg, idx) in chatMessageList"
          :key="idx"
          :id="chatMsg.id === undefined ? '' : 'msg-' + chatMsg.id"
          class="chat-item"
          :class="{ 'chat-item-self': chatMsg.senderId === userInfo.id }"
      >
        <!-- 未读消息起点，向上加载的历史在该分隔线上方 -->
        <view
            v-if="chatMsg.unreadStart"
            class="chat-divider chat-unread-divider"
        >
          <text class="chat-tip">以下是最新消息</text>
        </view>
        <!-- 消息行：头像在气泡外侧，时间与气泡放同一列 -->
        <view class="chat-row">
          <view class="chat-avatar">
            <user-avatar
                v-if="chatMsg.senderId === userInfo.id"
                type="user"
                shape="rounded"
                :userId="chatMsg.senderId"
                :name="userInfo.name"
                :size="32"
            />
            <template v-else>
              <user-avatar
                  v-if="targetType === 'user'"
                  type="user"
                  shape="rounded"
                  :userId="chatMsg.senderId"
                  :name="target.name"
                  :size="32"
              />
              <user-avatar
                  v-else
                  :type="targetType"
                  shape="rounded"
                  show-icon
                  :size="32"
              />
            </template>
          </view>

          <view class="chat-main">
            <view class="chat-time">{{ chatMsg.createdDt }}</view>
            <view class="chat-msg-content">
              <!-- 自己发出的消息 -->
              <view
                  v-if="chatMsg.senderId === userInfo.id"
                  class="chat-bubble chat-bubble-user"
                  :class="parseSticker(chatMsg.message) ? 'chat-bubble-sticker' : 'markdown-body'"
              >
                <view
                    v-if="chatMsg.images && chatMsg.images.length"
                    class="chat-images"
                >
                  <template
                      v-for="img in chatMsg.images"
                      :key="img.objId"
                  >
                    <image
                        v-if="resolveImageUrl(img)"
                        :src="resolveImageUrl(img)"
                        mode="widthFix"
                        class="chat-image"
                        @click="handlePreviewImage(img)"
                    />
                  </template>
                </view>
                <text
                    v-if="parseSticker(chatMsg.message)"
                    class="chat-sticker"
                >{{ parseSticker(chatMsg.message) }}</text>
                <up-parse
                    v-else
                    :content="renderMarkdown(chatMsg.message)"
                    :tag-style="mdTagStyle"
                ></up-parse>
              </view>

              <!-- 对方消息 -->
              <view
                  v-else
                  class="chat-bubble chat-bubble-agent"
                  :class="{ 'chat-bubble-sticker': parseSticker(chatMsg.message), 'chat-bubble-error': chatMsg.errorType }"
              >
                <!-- 思考内容：占位期间只有状态，服务端推送思考过程后展示在状态下方，思考结束自动折叠 -->
                <template v-if="chatMsg.thinkingContent || chatMsg.thinkingPending">
                  <view
                      class="thinking-header"
                      @click="toggleThinking(chatMsg)"
                  >
                    <view
                        v-if="!chatMsg.thinkingDone"
                        class="thinking-loading"
                    >
                      <up-icon
                          name="reload"
                          size="14"
                          :color="thinkingLoadingColor"
                      ></up-icon>
                    </view>
                    <text class="thinking-label">{{ thinkingLabel(chatMsg) }}</text>
                    <up-icon
                        v-if="chatMsg.thinkingContent"
                        name="arrow-right"
                        size="12"
                        :color="thinkingArrowColor"
                        :class="{ 'thinking-arrow-open': !chatMsg.thinkingCollapsed }"
                    ></up-icon>
                  </view>
                  <view
                      v-if="chatMsg.thinkingContent && !chatMsg.thinkingCollapsed"
                      class="thinking-content"
                  >{{ chatMsg.thinkingContent }}</view>
                </template>
                <!-- 正式内容：统一走Markdown，贴纸消息渲染为大表情 -->
                <template v-if="chatMsg.message">
                  <view
                      v-if="chatMsg.thinkingContent"
                      class="thinking-divider"
                  ></view>
                  <text
                      v-if="parseSticker(chatMsg.message)"
                      class="chat-sticker"
                  >{{ parseSticker(chatMsg.message) }}</text>
                  <view
                      v-else
                      class="markdown-body"
                  >
                    <up-parse
                        :content="renderMarkdown(chatMsg.message)"
                        :tag-style="mdTagStyle"
                    ></up-parse>
                  </view>
                </template>
                <WorkflowInstanceList
                    v-if="targetType === 'agent' && chatMsg.workflowInstances && chatMsg.workflowInstances.length"
                    :instances="chatMsg.workflowInstances"
                />
                <!-- 失败重试 -->
                <view
                    v-if="canRetry(chatMsg)"
                    class="chat-error-actions"
                    @click="handleRetry(chatMsg)"
                >
                  <up-icon
                      name="reload"
                      size="14"
                      :color="retryIconColor"
                  ></up-icon>
                  <text class="chat-retry-text">重试</text>
                </view>
              </view>
            </view>
          </view>
        </view>
      </view>
      <!-- 底部垫高：小程序 scroll-view 自身的 padding-bottom 不计入可滚动范围，须用占位 view 把最后一条消息顶出固定输入栏 -->
      <view :style="{ height: spacerHeight + 'px' }"></view>
    </scroll-view>

    <!-- 输入区：胶囊输入框 + 右侧圆形发送键 -->
    <view class="chat-footer">
      <view
          v-if="selectedImages.length"
          class="chat-image-strip"
      >
        <view
            v-for="(img, idx) in selectedImages"
            :key="img.objId"
            class="chat-image-thumb"
        >
          <image
              :src="img.url"
              mode="aspectFill"
              class="chat-image-thumb-img"
          />
          <view
              class="chat-image-remove"
              @click="removeSelectedImage(idx)"
          >
            <up-icon
                name="close-circle-fill"
                size="16"
                :color="imageRemoveColor"
            ></up-icon>
          </view>
        </view>
      </view>
      <view class="input-row">
        <view
            class="input-wrapper"
            :class="{ 'input-wrapper-disabled': inputDisabled }">
        <input
            v-model="message"
            :maxlength="200"
            :disabled="inputDisabled"
            :placeholder="inputPlaceholder"
            confirm-type="send"
            :confirm-hold="true"
            class="chat-input"
            @confirm="handleConfirm"
            @focus="handleInputFocus"
        />
        <view
            v-if="emojiEnabled"
            class="emoji-btn"
            :class="{ 'emoji-btn-disabled': inputDisabled }"
            @click="toggleEmojiPanel"
        >
          <view class="emoji-face">
            <view class="emoji-eye emoji-eye-left"></view>
            <view class="emoji-eye emoji-eye-right"></view>
            <view class="emoji-mouth"></view>
          </view>
        </view>
        <view
            v-if="targetType !== 'user'"
            class="image-btn"
            :class="{ 'image-btn-disabled': inputDisabled || imageUploading }"
            @click="pickImages"
        >
          <up-icon
              name="photo"
              size="19"
              :color="imageBtnColor"
          ></up-icon>
        </view>
        </view>

        <view
            class="send-btn"
            :class="{ 'is-off': !canSend }"
            @click="sendMessage"
        >
          <up-icon
              name="arrow-upward"
              size="19"
              :color="sendIconColor"
          />
        </view>
      </view>

      <emoji-picker
          v-if="emojiVisible"
          @select="insertEmoji"
          @sticker="sendSticker"
      />
    </view>

  </view>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick, onMounted, onUnmounted, getCurrentInstance } from "vue"
import type { ComponentInternalInstance, ComponentPublicInstance, Ref } from "vue"
import { onShow } from "@dcloudio/uni-app"
import PageHeader from "@/components/PageHeader/index.vue"
import { createChatSpaceAPI, createAiChatSpaceAPI } from "@/api/chat/space"
import type { ChatSpaceCreateResult } from "@/api/chat/space"
import { retryMsgAPI } from "@/api/chat/msg"
import type { ChatMsgAttRow } from "@/api/chat/msg"
import { uploadChatImageAPI, downloadChatImageAPI } from "@/api/chat/image"
import type { DmsUploadResult } from "@/api/chat/image"
import { renderMarkdown, getMdTagStyle } from "@/utils/markdownUtil"
import { parseAs } from "@/utils/json"
import { useChatHistory } from "@/views/chat/chatMessage"
import { parseSticker, buildStickerMessage } from "@/views/chat/emojiData"
import { useTheme } from "@/utils/useTheme"
import { getOnFillColor, getHeaderIconColor, getWarningColor, getTertiaryColor, getErrorColor, getSecondaryColor } from "@/utils/themeUtil"
import UserAvatar from "@/components/UserAvatar/index.vue"
import EmojiPicker from "@/views/chat/emojiPicker.vue"
import WorkflowInstanceList from "@/components/WorkflowInstanceList/index.vue"
import { useGetter, getTyped } from "@/store/typed"
import type { UserInfo } from "@/types/user"
import type { ApiResult } from "@/types/api"
import { isOk } from "@/types/api"
import { WS_ACTION, isWsFrame } from "@/types/ws"
import type {
  PseudoSocket,
  SocketLike,
  WsCloseEvent,
  WsMessageEvent,
  WsRecvChatMsg,
  WsRecvFrame,
  WsSendChatMsg,
  WsSendFrame,
  WxSocketTask
} from "@/types/ws"

/**
 * 聊天目标，由上一页事件通道带入、本页消费的字段
 */
type ChatTarget = {
  /**
   * 目标id，用户/智能体/模型主键
   */
  id?: number;

  /**
   * 目标名称
   */
  name?: string;

  /**
   * 会话空间id，创建会话成功后回填
   */
  chatSpaceId?: number;
}

/**
 * 聊天对象类型，决定头像与输入区差异
 */
type ChatTargetType = 'user' | 'agent' | 'model'

/**
 * 待发送图片，objId 上传后回填，url 为本地临时路径
 */
type SelectedImage = {
  /**
   * 附件id
   */
  objId: number;

  /**
   * 本地临时路径
   */
  url: string;
}

/**
 * 选图返回的临时文件，仅消费校验与上传字段
 */
type ImageTempFile = {
  /**
   * 本地临时路径
   */
  path: string;

  /**
   * 文件字节数
   */
  size: number;
}

/**
 * 气泡渲染的图片附件，url 仅本地乐观消息携带
 */
type ChatUiImageAtt = {
  /**
   * 附件id
   */
  objId: number;

  /**
   * 附件名称
   */
  objName?: string;

  /**
   * 可渲染地址
   */
  url?: string;
}

/**
 * 本页消息列表行，覆盖服务端历史行、本地乐观消息与回复气泡
 */
type ChatUiMessage = {
  /**
   * 消息id，本地乐观消息与进行中气泡未落库无id
   */
  id?: number;

  /**
   * 会话空间id
   */
  spaceId?: number;

  /**
   * 发送人id
   */
  senderId?: number;

  /**
   * 接收人id
   */
  receiverId?: number;

  /**
   * 消息内容
   */
  message?: string;

  /**
   * 创建时间
   */
  createdDt?: string;

  /**
   * 失败错误分类
   */
  errorType?: string | null;

  /**
   * 图片附件列表
   */
  images?: ChatUiImageAtt[] | null;

  /**
   * 工作流实例附件列表
   */
  workflowInstances?: ChatMsgAttRow[] | null;

  /**
   * RAG参考附件，移动端保留字段不渲染
   */
  references?: ChatMsgAttRow[] | null;

  /**
   * 未读起点标记
   */
  unreadStart?: boolean;

  /**
   * 等待服务端首个响应的占位标记
   */
  thinkingPending?: boolean;

  /**
   * 思考过程内容
   */
  thinkingContent?: string;

  /**
   * 思考是否结束
   */
  thinkingDone?: boolean;

  /**
   * 思考过程是否折叠
   */
  thinkingCollapsed?: boolean;
}

/**
 * 进行中的回复气泡，本地创建时思考态字段已全部初始化
 */
type ChatReplyBubble = ChatUiMessage & {
  /**
   * 消息内容，回复分片累加目标
   */
  message: string;

  /**
   * 等待服务端首个响应的占位标记
   */
  thinkingPending: boolean;

  /**
   * 思考过程内容，流式分片累加
   */
  thinkingContent: string;

  /**
   * 思考是否结束
   */
  thinkingDone: boolean;

  /**
   * 思考过程是否折叠
   */
  thinkingCollapsed: boolean;
}

/**
 * 上一页事件通道带入的目标配置
 */
type EventChannelTarget = {
  /**
   * 聊天目标
   */
  target: ChatTarget;

  /**
   * 目标类型
   */
  targetType: ChatTargetType;
}

/**
 * 页面事件通道，仅与打开方通信时使用
 */
interface ChatEventChannel {
  /**
   * 监听打开方事件
   */
  on?: (event: string, callback: (data: unknown) => void) => void;

  /**
   * 向打开方发送事件
   */
  emit?: (event: string, data?: Record<string, unknown>) => void;
}

/**
 * 页面代理的事件通道能力，@dcloudio/types 未声明
 */
interface ChatPageProxy {
  /**
   * 获取打开当前页的事件通道
   */
  getOpenerEventChannel?: () => ChatEventChannel;
}

/**
 * 输入框确认事件，仅消费最终输入值
 */
type InputConfirmEvent = {
  /**
   * 事件详情
   */
  detail?: {
    /**
     * 输入框当前值
     */
    value?: string;
  };
}

/**
 * 小程序 SocketTask 包装对象，回调经 defineProperty 的 setter 落入 _onXxx 槽
 */
interface MpSocketWrapper extends PseudoSocket {
  /**
   * 原始 SocketTask 引用
   */
  _task: WxSocketTask;

  /**
   * onopen 回调槽
   */
  _onopen: ((event?: unknown) => void) | null;

  /**
   * onmessage 回调槽
   */
  _onmessage: ((event: WsMessageEvent) => void) | null;

  /**
   * onerror 回调槽
   */
  _onerror: ((event?: unknown) => void) | null;

  /**
   * onclose 回调槽
   */
  _onclose: ((event?: WsCloseEvent) => void) | null;

  /**
   * 按 '_'+键名 写入回调槽，保留原动态挂法
   */
  setProp: (prop: string, fn: unknown) => void;
}

// proxy 未声明 getOpenerEventChannel，按页面事件通道消费形状收口
const { proxy } = getCurrentInstance() as ComponentInternalInstance
const pageProxy = proxy as ComponentPublicInstance & ChatPageProxy
const { isDark, themeClass } = useTheme()

// uview 图标 color 只收实色，按皮肤给值
const headerIconColor = computed(() => getHeaderIconColor(isDark.value))
const sendIconColor = computed(() => getOnFillColor(isDark.value))
const thinkingLoadingColor = computed(() => getWarningColor(isDark.value))
const thinkingArrowColor = computed(() => getTertiaryColor(isDark.value))
const retryIconColor = computed(() => getErrorColor(isDark.value))
const imageBtnColor = computed(() => getSecondaryColor(isDark.value))
const imageRemoveColor = computed(() => getTertiaryColor(isDark.value))
const message = ref("")

// 富文本内联样式随皮肤切换，代码块与小标签才有足够对比度
const mdTagStyle = computed(() => getMdTagStyle(isDark.value))

const websocket = ref<SocketLike | null>(null)
// 连接是否可用，断开与重连期间为false，用于锁定输入框
const connected = ref(false)
// 重试中的回复气泡，可能位于列表中部，帧路由优先按它定位
const retryingReply = ref<ChatReplyBubble | null>(null)

// 可重试错误分类，后端枚举强制判定，此处仅控按钮显隐
const RETRYABLE_ERROR_TYPES: string[] = ['RATE_LIMIT', 'TIMEOUT', 'SERVER', 'NETWORK']
// getter 未登录为 null，原代码以空对象兜底，类型按 UserInfo 收口且判空逻辑不变
const userGetter = useGetter('user/getUserInfo')
const userInfo = computed<UserInfo>(() => (userGetter.value || {}) as UserInfo)
const target = ref<ChatTarget>({})
const targetType = ref<ChatTargetType>('agent')
const currentTargetId = computed(() => target.value && target.value.id)

// 重连间隔，连接断开后按此间隔持续尝试重连
const RECONNECT_DELAY = 3000
// 重连定时器
let reconnectTimer: ReturnType<typeof setTimeout> | null = null
// 页面是否已卸载，卸载后不再重连
let destroyed = false

// 未选择聊天对象或连接不可用时禁止输入
const inputDisabled = computed(() => !currentTargetId.value || !connected.value)
// 断开与重连期间给出提示文案
const inputPlaceholder = computed(() => {
  if (!connected.value) {
    return '连接服务器中...'
  }
  return targetType.value === 'user' ? '请输入聊天内容' : '有问题，随时问我…'
})

// 有内容且连接正常时才允许点发送
const canSend = computed(() => !inputDisabled.value && !!message.value.trim())

const emojiVisible = ref(false)
// 仅IM会话启用表情功能，AI会话不启用
const emojiEnabled = computed(() => targetType.value === 'user')

// 图片输入仅AI会话开放，单条消息最多3张、单张不超过5MB
const MAX_IMAGE_COUNT = 3
const MAX_IMAGE_SIZE = 5 * 1024 * 1024
const selectedImages = ref<SelectedImage[]>([])
const imageUploading = ref(false)
// 历史图片按附件id懒加载，临时路径会话级缓存防重复下载
const imageUrlCache = ref<Record<number, string>>({})
const pendingImageIds = new Set<number>()
// 消息区底部垫高，按输入栏实测高度取值，兼容 iOS 安全区与表情面板展开后的高度变化
const spacerHeight = ref(80)

watch(emojiVisible, () => {
  updateSpacerHeight()
})

watch(selectedImages, () => {
  updateSpacerHeight()
}, { deep: true })

// 消息列表与历史分页加载
const spaceIdRef = computed(() => target.value && target.value.chatSpaceId)
const {
  list: historyList,
  loading: historyLoading,
  scrollTop,
  scrollIntoView,
  loadUnread,
  onScroll,
  scrollToBottom,
  reset: resetHistory
} = useChatHistory(spaceIdRef)
// 行对象与列表同一引用，chatMessage.ts 的 ChatMessageRow 为带索引签名的宽类型，按本页消费形状收口
const chatMessageList = historyList as Ref<ChatUiMessage[]>

// 防止重复初始化
const userInfoLoaded = ref(false)
const eventChannelInited = ref(false)
const chatIniting = ref(false)

onShow(() => {
  // 页面从后台返回时，检查 WebSocket 是否需要重连
  if (!websocket.value || websocket.value.readyState === 3) {
    initWebsocket()
  }
})

onMounted(() => {
  initEventChannel()
  updateSpacerHeight()
  initUserInfo().then(() => {
    initWebsocket()
    if (currentTargetId.value) {
      initChat()
    }
  })
})

onUnmounted(() => {
  closeWebsocket()
})

function initEventChannel(): void {
  if (eventChannelInited.value) return
  eventChannelInited.value = true
  try {
    const eventChannel = pageProxy.getOpenerEventChannel && pageProxy.getOpenerEventChannel()
    if (eventChannel && eventChannel.on) {
      eventChannel.on('setTarget', (data: unknown) => {
        // 通道数据由通讯录/AI页传入，按本页消费字段收口
        const payload = data as EventChannelTarget
        target.value = payload.target
        targetType.value = payload.targetType
        if (currentTargetId.value) {
          initChat()
        }
      })
    }
  } catch (e) {
    console.error('initEventChannel failed', e)
  }
}

watch(currentTargetId, (newId, oldId) => {
  if (newId && newId !== oldId) {
    initChat()
  }
})

function initUserInfo(): Promise<unknown> {
  if (userInfoLoaded.value && userInfo.value.id) {
    return Promise.resolve()
  }
  // 用户信息在登录时已存入 store，直接从 getter 获取即可
  userInfoLoaded.value = true
  return Promise.resolve(userInfo.value)
}

function initChat(): void {
  if (chatIniting.value) return
  chatIniting.value = true
  clearSelectedImages()
  resetHistory()
  ensureChatSpace().finally(() => {
    chatIniting.value = false
  })
}

function ensureChatSpace(): Promise<unknown> {
  if (target.value.chatSpaceId) {
    return loadNoReadMessageList()
  }
  if (!userInfo.value.id) {
    return initUserInfo().then(() => {
      return createChatSpace()
    })
  }
  return createChatSpace()
}

/**
 * 创建会话空间
 */
function createChatSpace(): Promise<unknown> {
  if (targetType.value === 'user') {
    return createChatSpaceAPI({
      senderId: userInfo.value.id,
      receiverId: target.value.id
    }).then(handleSpaceCreated)
  }
  return createAiChatSpaceAPI({
    receiverId: target.value.id
  }).then(handleSpaceCreated)
}

/**
 * 会话创建成功后的公共处理：回填 spaceId、通知上一页、加载消息
 * @param res 创建接口响应
 * @returns 首屏消息加载结果，未成功时无
 */
function handleSpaceCreated(res: ApiResult<ChatSpaceCreateResult> | undefined): Promise<void> | undefined {
  if (!isOk(res)) {
    return
  }
  target.value.chatSpaceId = res.data.spaceId
  try {
    const eventChannel = pageProxy.getOpenerEventChannel && pageProxy.getOpenerEventChannel()
    if (eventChannel && eventChannel.emit) {
      eventChannel.emit('space-created', {
        targetId: target.value.id,
        spaceId: res.data.spaceId
      })
    }
  } catch (e) {
    console.error('emit space-created failed', e)
  }
  return loadNoReadMessageList()
}

/**
 * 加载首屏消息：未读消息 + 条数不足一页时补一页种子，更早的历史由滚动到顶部时按页加载
 * @returns 加载完成的 Promise
 */
function loadNoReadMessageList(): Promise<void> {
  if (!target.value.chatSpaceId) return Promise.resolve()
  return loadUnread().then(scrollToBottom)
}

/**
 * 键盘「发送」/回车 提交
 * 小程序端 confirm 事件会带回最终输入值，优先取用，避免与 v-model 的同步时序打架
 * @param e 事件对象
 */
function handleConfirm(e: InputConfirmEvent): void {
  const value = e && e.detail ? e.detail.value : undefined
  if (typeof value === 'string') {
    message.value = value
  }
  sendMessage()
}

function sendMessage(): void {
  if (inputDisabled.value) {
    return
  }
  if (!message.value || !message.value.trim()) {
    return
  }
  if (sendContent(message.value.trim())) {
    message.value = ''
  }
}

/**
 * 发送聊天内容
 * @param content 消息内容
 * @returns 是否发送成功
 */
function sendContent(content: string): boolean {
  if (!websocket.value || websocket.value.readyState !== 1) {
    uni.showToast({ title: '连接未就绪', icon: 'none' })
    return false
  }

  const chatMsg: WsSendChatMsg = {
    spaceId: target.value.chatSpaceId,
    senderId: userInfo.value.id,
    receiverId: target.value.id,
    message: content,
    createdDt: getCurrentDate()
  }
  const dataContent: WsSendFrame = { action: WS_ACTION.msg, chatMsg: chatMsg }
  if (targetType.value !== 'user' && selectedImages.value.length) {
    chatMsg.images = selectedImages.value.map(img => ({ objId: img.objId, url: img.url }))
    dataContent.imageIds = selectedImages.value.map(img => img.objId)
  }
  sendWebSocketData(dataContent)
  chatMessageList.value.push(chatMsg)
  selectedImages.value = []
  // AI首响有延迟，本地先挂一个占位气泡，服务端首个思考/回复消息会复用它
  if (targetType.value !== 'user') {
    createReply({
      spaceId: target.value.chatSpaceId,
      senderId: target.value.id,
      receiverId: userInfo.value.id
    }, true)
  }

  scrollToBottom()
  return true
}

/**
 * 展开/收起表情面板，展开时收起键盘避免两者同时占位
 */
function toggleEmojiPanel(): void {
  if (inputDisabled.value) {
    return
  }
  emojiVisible.value = !emojiVisible.value
  if (emojiVisible.value) {
    uni.hideKeyboard()
  }
}

/**
 * 输入框聚焦时收起表情面板，避免与键盘同时占位
 */
function handleInputFocus(): void {
  emojiVisible.value = false
}

/**
 * 实测输入栏渲染高度作为消息区底部垫高，写死值盖不住 iOS 安全区下的输入栏
 */
function updateSpacerHeight(): void {
  nextTick(() => {
    uni.createSelectorQuery()
      .select('.chat-footer')
      .boundingClientRect(rect => {
        // 回调形参声明为 NodeInfo | NodeInfo[]，单节点查询取非数组分支
        const box = Array.isArray(rect) ? rect[0] : rect
        if (box && box.height) {
          spacerHeight.value = Math.ceil(box.height) + 8
        }
      })
      .exec()
  })
}

/**
 * 在输入框光标处插入 emoji；小程序无法操作输入框光标，追加到末尾
 * @param emoji 表情字符
 */
function insertEmoji(emoji: string): void {
  // #ifdef H5
  // H5 分支输入框此刻必已渲染，选择器结果按原生输入框收口；未选中时 selectionStart 为 null，取 0 与 JS 强转结果一致
  const input = document.querySelector('.input-wrapper input') as HTMLInputElement
  const start = input.selectionStart ?? 0
  const end = input.selectionEnd ?? 0
  message.value = message.value.slice(0, start) + emoji + message.value.slice(end)
  nextTick(() => {
    const caret = start + emoji.length
    input.focus()
    input.setSelectionRange(caret, caret)
  })
  // #endif
  // #ifdef MP-WEIXIN
  message.value += emoji
  // #endif
}

/**
 * 发送贴纸：点击即发出一条贴纸消息并关闭表情面板
 * @param sticker 贴纸表情
 */
function sendSticker(sticker: string): void {
  emojiVisible.value = false
  sendContent(buildStickerMessage(sticker))
}

/**
 * 选择图片，剩余可选数量按已选张数收敛
 */
function pickImages(): void {
  if (inputDisabled.value || imageUploading.value) {
    return
  }
  const remaining = MAX_IMAGE_COUNT - selectedImages.value.length
  if (remaining <= 0) {
    uni.showToast({ title: '最多发送3张图片', icon: 'none' })
    return
  }
  uni.chooseImage({
    count: remaining,
    sizeType: ['compressed'],
    success: (res) => {
      // 类型声明为单对象与数组的联合，实际始终返回数组，按临时文件形状收口
      handleImagePick((res.tempFiles || []) as unknown as ImageTempFile[])
    }
  })
}

/**
 * 校验大小后逐张上传，失败的跳过并提示
 * @param tempFiles 选中的图片临时文件
 */
async function handleImagePick(tempFiles: ImageTempFile[]): Promise<void> {
  const remaining = MAX_IMAGE_COUNT - selectedImages.value.length
  const files = tempFiles.slice(0, remaining)
  imageUploading.value = true
  for (const file of files) {
    if (file.size > MAX_IMAGE_SIZE) {
      uni.showToast({ title: '单张图片不能超过5MB', icon: 'none' })
      continue
    }
    try {
      const res = await uploadChatImageAPI(file.path)
      selectedImages.value.push({ objId: res.data.id, url: file.path })
    } catch (e) {
      // 上传失败时 reject 的是后端信封，取其提示，无 message 时用兜底文案
      const tip = (e as ApiResult<DmsUploadResult> | null)?.message || '图片上传失败'
      uni.showToast({ title: tip, icon: 'none' })
    }
  }
  imageUploading.value = false
}

/**
 * 移除已选图片
 * @param idx 下标
 */
function removeSelectedImage(idx: number): void {
  selectedImages.value.splice(idx, 1)
}

function clearSelectedImages(): void {
  selectedImages.value = []
}

/**
 * 解析图片渲染地址，本地临时路径直用，历史附件懒加载下载并缓存
 * @param img 图片附件
 * @returns 可渲染地址，未就绪返回空串
 */
function resolveImageUrl(img: ChatUiImageAtt): string {
  if (img.url) {
    return img.url
  }
  const cached = imageUrlCache.value[img.objId]
  if (cached) {
    return cached
  }
  if (!pendingImageIds.has(img.objId)) {
    pendingImageIds.add(img.objId)
    downloadChatImageAPI(img.objId).then(path => {
      imageUrlCache.value[img.objId] = path
    }).catch(() => {
      pendingImageIds.delete(img.objId)
    })
  }
  return ''
}

/**
 * 点击图片全屏预览
 * @param img 图片附件
 */
function handlePreviewImage(img: ChatUiImageAtt): void {
  const url = resolveImageUrl(img)
  if (!url) {
    return
  }
  uni.previewImage({ urls: [url] })
}

function createPlatformSocket(): SocketLike | null {
  const token = getTyped('user/getToken')
  let wsUrl = process.env.BASE_HTTP_API + '/ws/chat?sessionId=' + token;
  wsUrl = wsUrl.replace(/^http:/, 'ws:').replace(/^https:/, 'wss:')
  // #ifdef H5
  return new WebSocket(wsUrl)
  // #endif
  // #ifdef MP-WEIXIN
  const task = wx.connectSocket({ url: wsUrl, header: { 'content-type': 'application/json', 'Authorization': token } })
  if (!task) {
    console.error('connectSocket returned empty task')
    return null
  }
  // 保留原 defineProperty 动态挂法：onXxx 为只写 setter，赋值落入 _onXxx 槽，SocketTask 事件再触发槽回调
  const wrapper: MpSocketWrapper = {
    _task: task,
    readyState: 0,
    onopen: null,
    onmessage: null,
    onerror: null,
    onclose: null,
    _onopen: null,
    _onmessage: null,
    _onerror: null,
    _onclose: null,
    setProp: (prop: string, fn: unknown): void => {
      // 按 '_'+键名 动态写入 _onXxx 槽，收口为字典写入
      (wrapper as unknown as Record<string, unknown>)['_' + prop] = fn
    },
    send: (data: string): void => {
      task.send({ data })
    },
    close: (): void => {
      task.close()
    }
  }
  task.onOpen(() => { wrapper.readyState = 1; wrapper._onopen && wrapper._onopen() })
  task.onMessage((res) => { wrapper._onmessage && wrapper._onmessage({ data: res.data }) })
  task.onError((err) => { wrapper._onerror && wrapper._onerror(err) })
  task.onClose((res) => { wrapper.readyState = 3; wrapper._onclose && wrapper._onclose({ code: res && res.code }) })
  Object.defineProperty(wrapper, 'onopen', { set: (fn: ((event?: unknown) => void) | null) => { wrapper._onopen = fn } })
  Object.defineProperty(wrapper, 'onmessage', { set: (fn: ((event: WsMessageEvent) => void) | null) => { wrapper._onmessage = fn } })
  Object.defineProperty(wrapper, 'onerror', { set: (fn: ((event?: unknown) => void) | null) => { wrapper._onerror = fn } })
  Object.defineProperty(wrapper, 'onclose', { set: (fn: ((event?: WsCloseEvent) => void) | null) => { wrapper._onclose = fn } })
  return wrapper
  // #endif
}

/**
 * 初始化 websocket，已有未关闭的连接时不重复创建
 */
function initWebsocket(): void {
  clearReconnectTimer()
  if (destroyed) return
  // 连接存在且未关闭，含建立中状态，直接复用
  if (websocket.value && websocket.value.readyState !== 3) {
    return
  }
  websocket.value = createPlatformSocket()
  if (!websocket.value) {
    scheduleReconnect()
    return
  }
  // H5 与小程序连接回调签名不同，本页回调与两侧均兼容，赋值处按小程序包装形状收口一次
  const socket = websocket.value as PseudoSocket
  socket.onerror = setErrorMessage
  socket.onopen = setOnopenMessage
  socket.onmessage = setOnmessageMessage
  socket.onclose = setOncloseMessage
}

/**
 * 清理重连定时器
 */
function clearReconnectTimer(): void {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
}

/**
 * 安排一次重连，已有待执行的定时器时不重复安排
 */
function scheduleReconnect(): void {
  if (destroyed || reconnectTimer) {
    return
  }
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    initWebsocket()
  }, RECONNECT_DELAY)
}

function closeWebsocket(): void {
  destroyed = true
  clearReconnectTimer()
  connected.value = false
  if (!websocket.value) return
  websocket.value.onclose = null
  websocket.value.onerror = null
  websocket.value.onmessage = null
  websocket.value.onopen = null
  websocket.value.close()
  websocket.value = null
}

function setErrorMessage(): void {
  console.log('webSocket error')
  connected.value = false
  // 当前连接已不可用却可能不触发 onclose，置空引用保证重连时能重新创建
  websocket.value = null
  scheduleReconnect()
}

function setOnopenMessage(): void {
  console.log('webSocket open')
  // 连接可用，解锁输入框
  connected.value = true
  clearReconnectTimer()
  if (!userInfo.value.id) return
  const chatMsg: WsSendChatMsg = { senderId: userInfo.value.id }
  const dataContent: WsSendFrame = { action: WS_ACTION.connect, chatMsg: chatMsg }
  sendWebSocketData(dataContent)
}

function sendWebSocketData(data: WsSendFrame): void {
  if (!websocket.value) return
  const dataStr = JSON.stringify(data)
  websocket.value.send(dataStr)
}

/**
 * 获取进行中的AI回复气泡
 * 服务端落库后的消息一定带id，用户自己发的消息senderId为自己，两者都不算进行中
 * @returns 进行中的气泡，没有则返回null
 */
function ongoingReply(): ChatReplyBubble | null {
  if (retryingReply.value) {
    return retryingReply.value
  }
  if (!chatMessageList.value.length) {
    return null
  }
  // 上一步已判空，列表尾部元素必存在
  const lastMsg = chatMessageList.value[chatMessageList.value.length - 1] as ChatUiMessage
  if (lastMsg.id !== undefined || lastMsg.senderId === userInfo.value.id) {
    return null
  }
  // 无服务端id且非本人发出的进行中气泡只可能是本地创建的回复，思考态字段已初始化
  return lastMsg as ChatReplyBubble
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
    uni.showToast({ title: '连接服务器中 请稍候', icon: 'none' })
    return
  }
  if (ongoingReply()) {
    uni.showToast({ title: '正在回复中 请稍候', icon: 'none' })
    return
  }
  const snapshot = {
    id: chatMsg.id,
    message: chatMsg.message,
    errorType: chatMsg.errorType,
    workflowInstances: chatMsg.workflowInstances
  }
  chatMsg.id = undefined
  chatMsg.message = ''
  chatMsg.errorType = null
  chatMsg.workflowInstances = null
  chatMsg.thinkingPending = true
  chatMsg.thinkingContent = ''
  chatMsg.thinkingDone = false
  chatMsg.thinkingCollapsed = false
  // 上方已补齐思考态字段，按进行中气泡形状收口
  retryingReply.value = chatMsg as ChatReplyBubble
  const restore = (): void => {
    // 完整帧已接管气泡时不还原，避免覆盖新回复
    if (retryingReply.value !== chatMsg) {
      return
    }
    retryingReply.value = null
    chatMsg.id = snapshot.id
    chatMsg.message = snapshot.message
    chatMsg.errorType = snapshot.errorType
    chatMsg.workflowInstances = snapshot.workflowInstances
    chatMsg.thinkingPending = false
    chatMsg.thinkingDone = true
  }
  retryMsgAPI({ id: snapshot.id }).then(res => {
    if (!isOk(res)) {
      restore()
    }
  }).catch(() => {
    restore()
  })
}

/**
 * 思考区状态文案，智能体区分思考中与思考完成，模型只有等待回复
 * @param chatMsg 消息
 * @returns 状态文案
 */
function thinkingLabel(chatMsg: ChatUiMessage): string {
  if (targetType.value !== 'agent') {
    return '正在回复...'
  }
  return chatMsg.thinkingDone ? '思考完成' : '思考中...'
}

/**
 * 新建AI回复气泡，思考内容与正式内容分两段展示
 * @param chatMsg 服务端消息或本地占位字段
 * @param pending 是否为本地占位气泡，等待服务端首个响应
 * @returns 新建的气泡
 */
function createReply(chatMsg: Partial<WsRecvChatMsg>, pending?: boolean): ChatReplyBubble {
  const reply: ChatReplyBubble = {
    spaceId: chatMsg.spaceId,
    senderId: chatMsg.senderId,
    receiverId: chatMsg.receiverId,
    createdDt: chatMsg.createdDt || getCurrentDate(),
    thinkingPending: !!pending,
    thinkingContent: '',
    thinkingDone: !pending,
    thinkingCollapsed: false,
    message: '',
    references: null,
    workflowInstances: null,
    errorType: chatMsg.errorType || null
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
  reply.thinkingContent += chatMsg.message || ''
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
 */
function handleReply(chatMsg: WsRecvChatMsg): void {
  const isComplete = chatMsg.id !== undefined
  const reply = ongoingReply() || createReply(chatMsg)
  // 收到正式内容即视为思考结束，清除占位状态并自动折叠思考过程
  reply.thinkingDone = true
  reply.thinkingPending = false
  reply.thinkingCollapsed = true
  if (isComplete) {
    reply.id = chatMsg.id
    reply.errorType = chatMsg.errorType || null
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
    reply.message += chatMsg.message || ''
  }
  scrollToBottom()
}

/**
 * 是否为当前会话的消息
 * 自己账号发出的消息按接收人判断，多端登录时服务端会回推；对方消息按发送人判断
 * @param chatMsg 服务端消息
 * @returns 是否属于当前会话
 */
function isCurrentChatMsg(chatMsg: WsRecvChatMsg): boolean {
  if (chatMsg.senderId === userInfo.value.id) {
    return currentTargetId.value === chatMsg.receiverId
  }
  return currentTargetId.value === chatMsg.senderId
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
    // 循环边界保证索引在列表范围内
    const item = chatMessageList.value[i] as ChatUiMessage
    // 只认尚未落库的本地乐观消息
    if (item.id !== undefined || item.senderId !== chatMsg.senderId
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

function setOnmessageMessage(event: WsMessageEvent): void {
  let frame: WsRecvFrame | null = null
  try {
    const parsed: unknown = parseAs<unknown>(event.data)
    // 协议外帧原先会在后续取值时抛错，此处显式忽略
    frame = isWsFrame(parsed) ? parsed : null
  } catch (e) {
    console.error('parse ws frame failed', e)
    return
  }
  if (!frame) {
    return
  }
  const chatMsg = frame.chatMsg
  // 实时帧只携带imageIds，历史列表才由后端补images，这里补齐供气泡渲染
  if (frame.imageIds && frame.imageIds.length && !chatMsg.images) {
    chatMsg.images = frame.imageIds.map(objId => ({ objId }))
  }
  if (frame.workflowInstances && frame.workflowInstances.length) {
    chatMsg.workflowInstances = frame.workflowInstances
  }
  // 自己账号发出的消息由其他端广播而来，不需要签收与已读
  const selfMsg = chatMsg.senderId === userInfo.value.id
  // 带id的是落库后的完整消息，推送到当前端即表示已送达，用户是否正在看这个会话不影响签收
  if (!selfMsg && chatMsg.id !== undefined) {
    const dataContent: WsSendFrame = { action: WS_ACTION.sign, chatMsg: chatMsg }
    sendWebSocketData(dataContent)
  }
  // 仅处理当前会话的消息
  if (!isCurrentChatMsg(chatMsg)) {
    return
  }
  // 自己账号发出的消息：多端同步回推，只做去重或追加，不走签收、已读与AI回复拼接
  if (selfMsg) {
    adoptSelfMsg(chatMsg)
    return
  }
  // 思考状态消息
  if (frame.action === WS_ACTION.thinking) {
    handleThinking(chatMsg)
    return
  }
  // 带id的完整消息已展示在当前会话，用户看到了内容，回发已读
  if (chatMsg.id !== undefined) {
    sendWebSocketData({ action: WS_ACTION.read, chatMsg: { id: chatMsg.id } })
  }
  handleReply(chatMsg)
}

/**
 * 收尾进行中的AI回复气泡，避免一直停在思考中
 */
function finalizePendingReply(): void {
  const reply = ongoingReply()
  if (reply) {
    reply.thinkingDone = true
    reply.thinkingPending = false
  }
  retryingReply.value = null
}

/**
 * 连接关闭时回调，页面未卸载时持续尝试重连
 * @param event 关闭事件
 */
function setOncloseMessage(event?: WsCloseEvent): void {
  // 未授权关闭码表示登录失效，停止重连并跳转登录
  if (event && event.code === 4401) {
    destroyed = true
    clearReconnectTimer()
    connected.value = false
    uni.reLaunch({ url: '/pages/login' })
    return
  }
  // 已存在新连接时，忽略旧连接的关闭事件
  if (websocket.value && websocket.value.readyState !== 3) {
    return
  }
  console.log('webSocket close')
  // 连接已断开，置空引用，重连时才能重新创建
  websocket.value = null
  connected.value = false
  // 连接断开后本次回复不会再送达，收尾进行中的气泡
  finalizePendingReply()
  scheduleReconnect()
}

function getCurrentDate(): string {
  const now = new Date()
  const year = now.getFullYear()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  const hour = String(now.getHours()).padStart(2, '0')
  const minute = String(now.getMinutes()).padStart(2, '0')
  const second = String(now.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

function goBack(): void {
  uni.navigateBack()
}

/**
 * 打开聊天详情
 */
function openChatDetail(): void {
  if (!target.value.chatSpaceId) {
    return
  }
  uni.navigateTo({
    url: '/views/chat/chatDetail?spaceId=' + target.value.chatSpaceId +
        '&targetType=' + targetType.value +
        '&targetName=' + encodeURIComponent(target.value.name || '') +
        '&title=' + encodeURIComponent(target.value.name || '聊天记录')
  })
}
</script>

<style scoped lang="scss">
.chat-container {
  display: flex;
  flex-direction: column;
  height: 100vh;
  box-sizing: border-box;
  background-color: $app-chat-bg;
  overflow: hidden;
}

.chat-body {
  flex: 1;
  padding: 8px 0 0;
  min-height: 0;
}

.chat-divider {
  display: flex;
  justify-content: center;
  margin: 8px 0;
}

.chat-unread-divider {
  align-self: stretch;
}

.chat-history-loading {
  text-align: center;
  padding: 8px 0;
}

.chat-tip {
  font-size: 12px;
  color: $app-text-secondary;
  padding: 4px 12px;
  background-color: $app-bg-sub;
  border-radius: 100px;
}

.chat-item {
  display: flex;
  flex-direction: column;
  padding: 7px 14px;
}

.chat-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
}

.chat-item-self .chat-row {
  flex-direction: row-reverse;
}

.chat-avatar {
  flex-shrink: 0;
}

.chat-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.chat-item-self .chat-main {
  align-items: flex-end;
}

.chat-time {
  font-size: 10.5px;
  color: $app-text-tertiary;
  margin-bottom: 4px;
}

.chat-msg-content {
  max-width: 80%;
}

.chat-bubble {
  padding: 10px 14px;
  border-radius: 14px;
  word-break: break-word;
  position: relative;
  line-height: 1.55;
}

.chat-bubble-user {
  background-image: $app-gradient-fill;
  color: $app-fill-tx;
  box-shadow: $app-shadow-brand;
}

.chat-bubble-agent {
  background-color: $app-bubble-agent-bg;
  color: $app-bubble-agent-text;
  box-shadow: $app-shadow-card;
}

// 失败气泡淡红底红描边，与正常回复区分
.chat-bubble-error {
  background-color: $app-bg-error;
  border: 1px solid $app-error-border;
}

.chat-error-actions {
  display: flex;
  align-items: center;
  gap: $spacing-xs;
  margin-top: $spacing-xs;
}

.chat-retry-text {
  font-size: $font-size-xs;
  color: $app-text-error;
}

.thinking-header {
  display: flex;
  align-items: center;
  gap: 6px;
}

.thinking-label {
  font-size: 12px;
  color: $app-text-regular;
}

.thinking-arrow-open {
  transform: rotate(90deg);
}

.thinking-loading {
  animation: rotate 1s linear infinite;
}

@keyframes rotate {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.thinking-content {
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px dashed $app-border-light;
  font-size: 12px;
  color: $app-text-regular;
  line-height: 1.6;
  white-space: pre-line;
}

.thinking-divider {
  height: 1px;
  background-color: $app-divide;
  margin: 8px 0;
}

.chat-footer {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: $app-bg-card;
  padding: 8px 12px calc(8px + env(safe-area-inset-bottom));
  border-top: 1px solid $app-border-light;
  z-index: 100;
  box-sizing: border-box;
}

.input-row {
  display: flex;
  align-items: center;
  gap: 9px;
}

.input-wrapper {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  height: 40px;
  padding: 0 14px;
  background-color: $app-bg-sub;
  border-radius: 999px;
}

.send-btn {
  flex-shrink: 0;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background-image: $app-gradient-fill;
  box-shadow: $app-shadow-brand;
  transition: opacity 0.18s ease, transform 0.18s ease;

  &:active {
    transform: scale(0.94);
  }
}

.send-btn.is-off {
  opacity: 0.32;
  box-shadow: none;
}

.input-wrapper-disabled {
  background-color: $app-bg-page;
}

.chat-input {
  flex: 1;
  height: 24px;
  font-size: 15px;
  color: $app-text-primary;
  background-color: transparent;
  border: none;
}

.emoji-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: 8px;
}

.emoji-btn-disabled {
  opacity: 0.4;
}

.emoji-face {
  position: relative;
  width: 18px;
  height: 18px;
  border: 1px solid $app-text-regular;
  border-radius: 50%;
  box-sizing: border-box;
}

.emoji-eye {
  position: absolute;
  top: 5px;
  width: 2px;
  height: 2px;
  border-radius: 50%;
  background-color: $app-text-regular;
}

.emoji-eye-left {
  left: 4px;
}

.emoji-eye-right {
  right: 4px;
}

.emoji-mouth {
  position: absolute;
  left: 50%;
  bottom: 3px;
  width: 8px;
  height: 4px;
  margin-left: -4px;
  border: 1px solid $app-text-regular;
  border-top: none;
  border-bottom-left-radius: 8px;
  border-bottom-right-radius: 8px;
  box-sizing: border-box;
}

.image-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: $spacing-sm;
}

.image-btn-disabled {
  opacity: 0.4;
}

.chat-image-strip {
  display: flex;
  gap: $spacing-sm;
  padding-bottom: $spacing-sm;
}

.chat-image-thumb {
  position: relative;
  width: 56px;
  height: 56px;
}

.chat-image-thumb-img {
  width: 56px;
  height: 56px;
  border-radius: $radius-sm;
  border: 1px solid $app-border-light;
  box-sizing: border-box;
}

.chat-image-remove {
  position: absolute;
  top: -6px;
  right: -6px;
}

.chat-images {
  display: flex;
  flex-wrap: wrap;
  gap: $spacing-xs;
  margin-bottom: $spacing-xs;
}

.chat-image {
  width: 180px;
  max-width: 100%;
  border-radius: $radius-sm;
}

.chat-bubble-sticker {
  padding: 0;
  background-color: transparent;
  box-shadow: none;
}

.chat-sticker {
  font-size: 96rpx;
  line-height: 1.2;
}

.markdown-body {
  font-size: 14px;
  line-height: 1.5;
  word-break: break-word;
}

:deep(.markdown-body) {
  .hljs-keyword { color: #d73a49; }
  .hljs-string { color: #032f62; }
  .hljs-number { color: #005cc5; }
  .hljs-comment { color: #6a737d; font-style: italic; }
  .hljs-function { color: #6f42c1; }
  .hljs-title { color: #6f42c1; }
  .hljs-params { color: #24292e; }
  .hljs-literal { color: #005cc5; }
  .hljs-built_in { color: #e36209; }
  .hljs-operator { color: #d73a49; }
  .hljs-punctuation { color: #24292e; }
  .hljs-property { color: #005cc5; }
  .hljs-variable { color: #e36209; }
  .hljs-attr { color: #6f42c1; }
  .hljs-tag { color: #22863a; }
  .hljs-name { color: #22863a; }
}

.chat-container.theme-dark :deep(.markdown-body) {
  .hljs-keyword { color: #ff7b72; }
  .hljs-string { color: #a5d6ff; }
  .hljs-number { color: #79c0ff; }
  .hljs-comment { color: #8b949e; font-style: italic; }
  .hljs-function { color: #d2a8ff; }
  .hljs-title { color: #d2a8ff; }
  .hljs-params { color: #e6edf3; }
  .hljs-literal { color: #79c0ff; }
  .hljs-built_in { color: #ffa657; }
  .hljs-operator { color: #ff7b72; }
  .hljs-punctuation { color: #e6edf3; }
  .hljs-property { color: #79c0ff; }
  .hljs-variable { color: #ffa657; }
  .hljs-attr { color: #d2a8ff; }
  .hljs-tag { color: #7ee787; }
  .hljs-name { color: #7ee787; }
}
</style>
