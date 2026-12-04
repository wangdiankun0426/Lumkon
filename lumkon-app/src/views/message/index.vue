<template>
  <view
      class="message-container safe-area-page"
      :class="themeClass"
  >
    <PageHeader
        title="消息"
        @back="handleBack"
    />

    <!-- 筛选标签：只看已读/未读，数量与列表都由接口按同一条 SQL 条件返回 -->
    <view class="msg-filter">
      <view
          v-for="chip in filterChips"
          :key="chip.key"
          class="filter-chip"
          :class="{ 'is-on': chip.key === filterType }"
          @click="handleFilterChange(chip.key)"
      >
        <text class="filter-chip__text">{{ chip.label }}</text>
        <text
            v-if="chip.count > 0"
            class="filter-chip__count"
        >{{ chip.count }}</text>
      </view>
    </view>

    <!-- 消息列表 -->
    <scroll-view
        class="message-list"
        scroll-y
        @scrolltolower="loadMoreMessages"
    >
      <!-- 加载中 -->
      <view
          v-if="loading && messageList.length === 0"
          class="loading-box"
      >
        <up-loading-icon text="加载中..."/>
      </view>

      <!-- 空状态 -->
      <view
          v-else-if="messageList.length === 0"
          class="empty-box"
      >
        <up-empty
            :text="emptyText"
            icon="chat-fill"
        />
      </view>

      <!-- 消息卡片 -->
      <template v-else>
        <view
            class="message-card"
            :class="{'is-unread': item.readFlag === 0}"
            v-for="item in messageList"
            :key="item.id"
            @click="handleMsgClick(item)"
        >
          <view class="card-top">
            <view
                class="type-pill"
                :class="'pill-' + pillKey(item.type)"
            >
              <view class="pill-dot"></view>
              <text class="pill-text">{{ typeText(item.type) }}</text>
            </view>
            <text class="card-title">{{ item.title }}</text>
            <text class="card-time">{{ shortTime(item.createdDt) }}</text>
          </view>
          <text class="card-content">{{ item.content }}</text>
          <view
              v-if="isFlowMessage(item)"
              class="card-foot"
          >
            <text class="link-text">详情</text>
            <up-icon
                name="arrow-right"
                size="11"
                :color="linkColor"
            />
          </view>
        </view>
        <up-loadmore
            :status="loadStatus"
            class="list-loadmore"
        />
      </template>
    </scroll-view>
  </view>
</template>
<script setup lang="ts">
import {ref, computed} from "vue";
import {onShow} from "@dcloudio/uni-app";
import {useTheme} from "@/utils/useTheme";
import {getInfoColor} from "@/utils/themeUtil";
import PageHeader from "@/components/PageHeader/index.vue";
import {
  pageMyMessageListAPI,
  queryMyMessageCountAPI,
  readMessageAPI
} from "@/api/sys/message";
import type {MessageRow, MessageCountResult} from "@/api/sys/message";
import {isOk} from "@/types/api";

/**
 * 消息筛选标识，与接口 filterType 取值一致
 */
type MessageFilterType = 'all' | 'unread' | 'read'

/**
 * 列表加载状态，透传给 up-loadmore
 */
type LoadStatus = 'loadmore' | 'loading' | 'nomore'

/**
 * 列表查询参数，filterType 追加后按引用传给分页接口
 */
interface MessageListQuery {
  /**
   * 页码
   */
  pageNo: number;

  /**
   * 每页条数
   */
  pageSize: number;

  /**
   * 筛选标识
   */
  filterType?: MessageFilterType;
}

/**
 * 列表筛选标签项
 */
interface FilterChip {
  /**
   * 筛选标识
   */
  key: MessageFilterType;

  /**
   * 标签文案
   */
  label: string;

  /**
   * 对应分类的条数
   */
  count: number;
}

const {isDark, themeClass} = useTheme();

const linkColor = computed(() => getInfoColor(isDark.value));

const messageList = ref<MessageRow[]>([]);
const loading = ref(true);
const query = ref<MessageListQuery>({
  pageNo: 1,
  pageSize: 15
});
const total = ref(0);
const loadedCount = ref(0);
const loadStatus = ref<LoadStatus>('loadmore');

const countInfo = ref<MessageCountResult>({total: 0, unread: 0, readCount: 0});
const filterType = ref<MessageFilterType>('all');

const filterChips = computed<FilterChip[]>(() => [
  {key: 'all', label: '全部', count: countInfo.value.total || 0},
  {key: 'unread', label: '未读', count: countInfo.value.unread || 0},
  {key: 'read', label: '已读', count: countInfo.value.readCount || 0}
]);

const emptyText = computed(() => {
  if (filterType.value === 'unread') {
    return '没有未读消息';
  }
  if (filterType.value === 'read') {
    return '没有已读消息';
  }
  return '暂无消息';
});

// 流程类消息类型，命中才可跳详情；数组元素含 undefined 分支以便直接按 item.type 检索
const flowMsgTypes: (number | undefined)[] = [2, 3, 4, 5];
const flowDetailTypeMap: Record<number, number> = {2: 3, 3: 1, 4: 1, 5: 3};
const msgTypeText: Record<number, string> = {1: '登录', 2: '待办', 3: '完结', 4: '驳回', 5: '催办', 6: '系统'};
const msgTypePill: Record<number, string> = {1: 'info', 2: 'todo', 3: 'done', 4: 'reject', 5: 'urge', 6: 'system'};

onShow(() => {
  getMyMessageList();
  getMessageCount();
});

/**
 * 返回上一页
 */
function handleBack(): void {
  uni.navigateBack();
}

/**
 * 拉取分类计数
 */
function getMessageCount(): void {
  queryMyMessageCountAPI().then(res => {
    if (isOk(res) && res.data) {
      countInfo.value = res.data;
    }
  });
}

/**
 * 获取用户消息列表，筛选条件交给接口处理
 */
function getMyMessageList(): void {
  loading.value = true;
  loadStatus.value = 'loading';
  query.value.pageNo = 1;
  query.value.filterType = filterType.value;
  pageMyMessageListAPI(query.value).then(res => {
    if (!isOk(res) || !res.data) {
      loadStatus.value = 'nomore';
      return;
    }
    const rows = res.data.rows || [];
    messageList.value = rows;
    total.value = res.data.total || 0;
    loadedCount.value = rows.length;
    loadStatus.value = loadedCount.value >= total.value ? 'nomore' : 'loadmore';
  }).finally(() => {
    loading.value = false;
  });
}

/**
 * 触底加载更多消息
 */
function loadMoreMessages(): void {
  if (loading.value || loadStatus.value === 'nomore') {
    return;
  }
  query.value.pageNo++;
  loading.value = true;
  loadStatus.value = 'loading';
  pageMyMessageListAPI(query.value).then(res => {
    if (isOk(res) && res.data) {
      const rows = res.data.rows || [];
      messageList.value = messageList.value.concat(rows);
      loadedCount.value += rows.length;
      loadStatus.value = loadedCount.value >= total.value ? 'nomore' : 'loadmore';
    } else {
      loadStatus.value = 'nomore';
    }
  }).finally(() => {
    loading.value = false;
  });
}

/**
 * 切换筛选标签：重置分页后重新请求，未读数量同步刷新
 * @param key 筛选标识
 */
function handleFilterChange(key: MessageFilterType): void {
  if (key === filterType.value) {
    return;
  }
  filterType.value = key;
  getMyMessageList();
  getMessageCount();
}

/**
 * 是否为流程类消息
 * @param item 消息行数据
 * @returns 是否可跳流程详情
 */
function isFlowMessage(item: MessageRow): boolean {
  return flowMsgTypes.indexOf(item.type) !== -1 && item.refId !== undefined && item.refId !== null;
}

/**
 * 消息类型名称
 * @param type 类型
 * @returns 展示文案
 */
function typeText(type?: number): string {
  // 未知键取默认文案，键型收口为 number
  return msgTypeText[type as number] || '消息';
}

/**
 * 状态胶囊配色
 * @param type 类型
 * @returns 胶囊类名后缀
 */
function pillKey(type?: number): string {
  // 未知键取默认胶囊，键型收口为 number
  return msgTypePill[type as number] || 'system';
}

/**
 * 列表里的时间：当天只显示时分，昨天显示「昨天」，更早显示月日
 * @param value 服务端时间
 * @returns 展示文案
 */
function shortTime(value?: string): string {
  if (!value) {
    return '';
  }
  const date = new Date(String(value).replace(/-/g, '/'));
  if (isNaN(date.getTime())) {
    return String(value).slice(0, 10);
  }
  const now = new Date();
  const pad = (n: number): string => (n < 10 ? '0' + n : '' + n);
  if (date.toDateString() === now.toDateString()) {
    return pad(date.getHours()) + ':' + pad(date.getMinutes());
  }
  const yesterday = new Date(now.getTime() - 24 * 60 * 60 * 1000);
  if (date.toDateString() === yesterday.toDateString()) {
    return '昨天';
  }
  return pad(date.getMonth() + 1) + '-' + pad(date.getDate());
}

/**
 * 点击消息：先落库已读，再按需跳转流程详情
 * @param item 消息行数据
 */
function handleMsgClick(item: MessageRow): void {
  if (item.readFlag === 0) {
    item.readFlag = 1;
    readMessageAPI({id: item.id}).then(() => getMessageCount());
  }
  if (!isFlowMessage(item)) {
    return;
  }
  // 工作流实例 id 尾段是 18，与 flowable 流程实例区分跳转
  if (Number(item.refId) % 100 === 18) {
    uni.navigateTo({
      url: '/pages/llm/wfInstanceDetail?id=' + item.refId
    });
    return;
  }
  uni.navigateTo({
    // 流程类消息已在上一步校验，类型键必为已登记值
    url: '/pages/flow/instanceDetail?id=' + item.refId + '&type=' + flowDetailTypeMap[item.type as number]
  });
}
</script>
<style scoped lang="scss">
.message-container {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  background-color: $app-bg-page;
}

.msg-filter {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 10px 14px 4px;
  background-color: $app-bg-page;
}

.filter-chip {
  display: flex;
  align-items: center;
  gap: 4px;
  height: 30px;
  padding: 0 12px;
  border-radius: 10px;
  background-color: $app-bg-card;
  border: 1px solid $app-border-light;
  transition: background 0.2s ease, box-shadow 0.2s ease;

  .filter-chip__text {
    font-size: 12.5px;
    color: $app-text-secondary;
    font-weight: 500;
  }

  .filter-chip__count {
    font-size: 11px;
    color: $app-text-tertiary;
    font-weight: 600;
  }
}

.filter-chip.is-on {
  background-image: $app-gradient-fill;
  border-color: transparent;
  box-shadow: $app-shadow-brand;

  .filter-chip__text,
  .filter-chip__count {
    color: $app-fill-tx;
    font-weight: 700;
  }
}

.message-list {
  width: 100%;
  padding: 2px 14px 0;
  flex: 1;
  min-height: 0;
  box-sizing: border-box;
  overflow-y: auto;
}

.list-loadmore {
  padding-bottom: 30px;
}

.loading-box, .empty-box {
  display: flex;
  justify-content: center;
  align-items: center;
  padding-top: 120px;
}

.message-card {
  position: relative;
  background-color: $app-bg-card;
  border: 1px solid $app-border-light;
  border-radius: 14px;
  padding: 13px 14px 11px;
  margin-bottom: 10px;
  box-shadow: $app-shadow-card;

  &:active {
    background-color: $app-bg-hover;
  }
}

.message-card.is-unread::before {
  content: '';
  position: absolute;
  left: 0;
  top: 16px;
  bottom: 16px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background-image: $app-gradient-fill;
}

.card-top {
  display: flex;
  align-items: center;
  gap: 7px;
}

.type-pill {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 3px;
  height: 20px;
  padding: 0 7px;
  border-radius: 6px;
}

.pill-dot {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background-color: currentColor;
}

.pill-text {
  font-size: 10.5px;
  font-weight: 600;
  line-height: 1;
}

.pill-todo {
  color: $app-text-info;
  background-color: $app-bg-info;
}

.pill-urge {
  color: $app-text-warning;
  background-color: $app-bg-warning;
}

.pill-reject {
  color: $app-text-error;
  background-color: $app-bg-error;
}

.pill-done {
  color: $app-text-success;
  background-color: $app-bg-success;
}

.pill-info {
  color: $app-text-info;
  background-color: $app-bg-info;
}

.pill-system {
  color: $app-text-purple;
  background-color: $app-bg-purple;
}

.card-title {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: $app-text-primary;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.card-time {
  flex-shrink: 0;
  font-size: 11.5px;
  color: $app-text-tertiary;
}

.card-content {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.62;
  color: $app-text-secondary;
  word-break: break-all;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 2px;
  margin-top: 6px;

  .link-text {
    font-size: 12px;
    font-weight: 600;
    color: $app-text-info;
  }
}
</style>
