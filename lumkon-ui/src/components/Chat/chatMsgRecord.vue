<template>
  <el-drawer
      v-model="visible"
      :title="title"
      direction="ltr"
      size="80%"
      append-to-body
      class="chat-record-drawer"
      :close-on-click-modal="false"
  >
    <!-- 检索区 -->
    <div class="record-search">
      <el-date-picker
          v-model="dateRange"
          type="daterange"
          value-format="YYYY-MM-DD HH:mm:ss"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          clearable
          style="width: 460px"
          @change="handleSearch"
      />
    </div>
    <el-scrollbar
        ref="scrollbarRef"
        class="record-body"
        always
        @scroll="onScroll"
    >
      <div
          v-if="historyLoading"
          class="record-loading"
      >正在加载历史消息...</div>
      <div class="chat-list">
        <div
            v-for="chatMsg in chatHisMsgs"
            :key="chatMsg.id"
            class="chat-item"
            :class="{ 'chat-item-self': chatMsg.senderId === userInfo.id }"
        >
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
            <span class="record-time">{{ chatMsg.createdDt }}</span>
          </div>
          <!-- 消息内容 -->
          <div
              class="chat-bubble"
              :class="[chatMsg.senderId === userInfo.id ? 'chat-bubble-user' : 'chat-bubble-agent',
                       { 'chat-bubble-sticker': parseSticker(chatMsg.message) }]"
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
            <!-- 消息内容统一走Markdown，贴纸消息渲染为大表情 -->
            <span
                v-if="parseSticker(chatMsg.message)"
                class="chat-sticker"
            >{{ parseSticker(chatMsg.message) }}</span>
            <v-md-preview
                v-else
                class="chat-msg"
                :text="chatMsg.message || ''"
            />
            <llm-references
                v-if="targetType === 'agent' && chatMsg.references && chatMsg.references.length"
                :references="chatMsg.references"
            />
            <workflow-instance-list
                v-if="targetType === 'agent' && chatMsg.workflowInstances && chatMsg.workflowInstances.length"
                :instances="chatMsg.workflowInstances"
            />
          </div>
        </div>
      </div>
    </el-scrollbar>
  </el-drawer>
</template>

<script setup lang="ts">
import { ref, computed, watch, onBeforeUnmount } from 'vue'
import type { ScrollbarInstance } from 'element-plus'
import { MagicStick, Cpu } from '@element-plus/icons-vue'
import { useChatHistory, useChatImages } from '@/components/Chat/chatMessage'
import { parseSticker } from '@/components/Chat/emojiData'
import UserAvatar from '@/components/UserAvatar/index.vue'
import LlmReferences from '@/components/Chat/llmReferences.vue'
import WorkflowInstanceList from '@/components/Chat/workflowInstanceList.vue'
import { useGetter } from '@/store/typed'
import type { ChatMsgPageQuery } from '@/api/chat/msg'

const props = withDefaults(defineProps<{
  /** 聊天记录抽屉是否可见 */
  modelValue?: boolean;
  /** 抽屉标题 */
  title?: string;
  /** 会话空间 id，查看该空间的聊天记录 */
  spaceId?: string | number | null;
  // 对方类型：agent=智能体，model=模型，user=用户，决定对方头像展示形式
  targetType?: 'agent' | 'model' | 'user';
}>(), {
  modelValue: false,
  title: '聊天记录',
  spaceId: null,
  targetType: 'agent'
})
const emit = defineEmits<{
  (e: 'update:modelValue', visible: boolean): void;
}>()

const userInfoGetter = useGetter('user/getUserInfo')
// 抽屉内仅消费用户id，未登录场景按空对象处理
const userInfo = computed(() => userInfoGetter.value || { id: undefined })

const visible = computed<boolean>({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val)
})

const scrollbarRef = ref<ScrollbarInstance | null>(null)
const { resolveImageUrl, dispose: disposeImageUrls } = useChatImages()
// 检索时间范围 [开始时间, 结束时间]
const dateRange = ref<[string, string] | null>(null)

// 聊天记录列表与历史分页加载（向上滚动加载更早的历史）
// 父组件传入的空间id实际恒为数值，断言收窄供加载组合消费
const spaceIdRef = computed<number | null>(() => props.spaceId as number | null)
// 检索条件，传给分页接口
const historyFilter = computed<ChatMsgPageQuery>(() => {
  if (!dateRange.value || dateRange.value.length !== 2) {
    return {}
  }
  return {
    createdStartTime: dateRange.value[0],
    // 结束日期取当天最后一秒，保证结束当天的消息被包含
    createdEndTime: dateRange.value[1].slice(0, 10) + ' 23:59:59'
  }
})
const {
  list: chatHisMsgs,
  loading: historyLoading,
  loadMore,
  onScroll,
  scrollToBottom,
  reset: resetHistory
} = useChatHistory(spaceIdRef, scrollbarRef, historyFilter)

/**
 * 抽屉打开时按 spaceId 加载聊天记录，检索条件重置
 */
watch(visible, (isOpen: boolean) => {
  if (isOpen && props.spaceId) {
    dateRange.value = null
    loadChatRecords()
  }
})

/**
 * 抽屉已打开时切换 spaceId 重新加载
 */
watch(() => props.spaceId, (newId: string | number | null) => {
  if (visible.value && newId) {
    loadChatRecords()
  }
})

/**
 * 检索条件变化后重新加载聊天记录
 * @param range 所选时间范围，清空时为 null
 */
function handleSearch(range?: [string, string] | null): void {
  dateRange.value = range || null
  loadChatRecords()
}

/**
 * 加载聊天记录：打开时取最新一页，更早的历史由滚动到顶部时按页加载
 */
function loadChatRecords(): void {
  resetHistory()
  loadMore().then(scrollToBottom)
}

onBeforeUnmount(() => disposeImageUrls())
</script>

<style scoped lang="scss">
@use "@/components/Chat/chatMarkdown" as chatMd;

:deep(.el-drawer__body) {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0;
}

.record-search {
  flex-shrink: 0;
  padding: $spacing-md $spacing-md 0;
}

.record-body {
  flex: 1;
  min-height: 0;
  height: calc(100vh - 160px);
  margin: $spacing-md;
  border: 1px solid $border-color;
  border-radius: $border-radius-md;
  padding: $spacing-sm $spacing-xs;
  background-color: $bg-page;
}

.record-loading {
  padding: $spacing-sm;
  text-align: center;
  font-size: 12px;
  color: $color-text-placeholder;
}

.chat-list {
  display: flex;
  flex-direction: column;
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
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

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

.record-time {
  color: $color-text-placeholder;
  font-size: 12px;
}

.chat-bubble {
  max-width: 80%;
  padding: $spacing-sm $spacing-md;
  border-radius: $border-radius-md;
  word-break: break-word;
}

.chat-bubble-agent {
  background-color: $bg-card;
  color: $color-text-primary;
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
  white-space: pre-line;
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
  font-size: 48px;
  line-height: 1.2;
  user-select: none;
}

::v-deep(.github-markdown-body) {
  @include chatMd.chat-markdown;
}
</style>
