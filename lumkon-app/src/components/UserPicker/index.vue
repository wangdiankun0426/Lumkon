<template>
  <up-popup
      class="user-picker"
      :show="show"
      mode="bottom"
      round="12"
      @close="handleClose"
  >
    <view class="picker-body">
      <!-- 姓名搜索 -->
      <view class="picker-search">
        <up-search
            v-model="keyword"
            placeholder="搜索姓名"
            :showAction="false"
            :bgColor="searchBgColor"
        />
      </view>

      <!-- 用户列表 -->
      <scroll-view
          class="picker-list"
          scroll-y
          @scrolltolower="handleLoadMore"
      >
        <!-- 加载中 -->
        <view
            v-if="userLoading && userList.length === 0"
            class="picker-tip"
        >
          <up-loading-icon text="加载中..."/>
        </view>

        <!-- 空状态 -->
        <view
            v-else-if="userList.length === 0"
            class="picker-tip"
        >
          <up-empty
              text="暂无用户"
              icon="man-add-fill"
          />
        </view>

        <!-- 用户行 -->
        <template v-else>
          <view
              class="picker-item"
              v-for="user in userList"
              :key="user.id"
              :class="{ 'picker-item--active': selectedIds.includes(user.id) }"
              @click="handleToggleUser(user)"
          >
            <view class="picker-user">
              <user-avatar
                  type="user"
                  :userId="user.id"
                  :name="user.name"
                  :size="36"
              />
              <text class="picker-name">{{ user.name }}</text>
            </view>
            <up-icon
                v-if="selectedIds.includes(user.id)"
                name="checkmark"
                size="16"
                :color="checkColor"
            />
          </view>
          <up-loadmore
              :status="loadStatus"
              class="picker-loadmore"
          />
        </template>
      </scroll-view>

      <up-button
          type="primary"
          text="确定"
          :loading="loading"
          @click="handleConfirm"
      />
    </view>
  </up-popup>
</template>
<script setup lang="ts">
import {computed, ref, watch} from "vue";
import {pageUserListAPI} from "@/api/sys/user";
import type {SysUserRow} from "@/api/sys/user";
import {isOk} from "@/types/api";
import {toast} from "uview-plus";
import {useTheme} from "@/utils/useTheme";
import {getSearchBgColor, getInfoColor} from "@/utils/themeUtil";
import UserAvatar from '@/components/UserAvatar/index.vue'

const {isDark} = useTheme();

const searchBgColor = computed(() => getSearchBgColor(isDark.value));
const checkColor = computed(() => getInfoColor(isDark.value));

// 每页条数
const pageSizeConst = 20;
// 检索防抖时长，单位毫秒
const SEARCH_DELAY = 300;

interface Props {
  /**
   * 是否展示弹层
   */
  show?: boolean

  /**
   * 弹层标题
   */
  title?: string

  /**
   * 是否多选
   */
  multiple?: boolean

  /**
   * 确定按钮加载状态
   */
  loading?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  show: false,
  title: '选择用户',
  multiple: false,
  loading: false
});

const emit = defineEmits<{
  /**
   * 关闭弹层
   */
  'update:show': [value: boolean]

  /**
   * 确认选择，抛出选中的用户列表
   */
  'confirm': [users: SysUserRow[]]
}>();

// 上拉加载状态档位
type LoadStatus = 'loadmore' | 'loading' | 'nomore';

const keyword = ref<string>('');
const userList = ref<SysUserRow[]>([]);
const userLoading = ref<boolean>(false);
const loadStatus = ref<LoadStatus>('loadmore');
const pageNo = ref<number>(1);
const total = ref<number>(0);
const selectedIds = ref<number[]>([]);
// 已选用户对象缓存，id 映射 user，跨页/跨检索保留已选中项
const selectedUserMap = ref<Record<number, SysUserRow>>({});
// 检索防抖定时器
let searchTimer: ReturnType<typeof setTimeout> | null = null;

// 弹层打开时重置选择与检索条件并加载工作台
watch(() => props.show, (value) => {
  if (!value) {
    return;
  }
  keyword.value = '';
  selectedIds.value = [];
  selectedUserMap.value = {};
  resetAndLoad();
});

// 姓名检索防抖走接口
watch(keyword, () => {
  if (!props.show) {
    return;
  }
  if (searchTimer !== null) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(resetAndLoad, SEARCH_DELAY);
});

/**
 * 重置分页并加载第一页
 */
function resetAndLoad() {
  pageNo.value = 1;
  userList.value = [];
  loadStatus.value = 'loadmore';
  handleLoadUserList();
}

/**
 * 分页加载系统用户，按姓名检索
 */
function handleLoadUserList() {
  userLoading.value = true;
  loadStatus.value = 'loading';
  pageUserListAPI({
    page: true,
    pageNo: pageNo.value,
    pageSize: pageSizeConst,
    name: keyword.value.trim() || undefined
  }).then(res => {
    if (isOk(res) && res.data) {
      const rows = res.data.rows || [];
      userList.value = pageNo.value === 1 ? rows : userList.value.concat(rows);
      total.value = res.data.total;
      loadStatus.value = userList.value.length >= total.value ? 'nomore' : 'loadmore';
    } else {
      userList.value = pageNo.value === 1 ? [] : userList.value;
      loadStatus.value = 'nomore';
    }
  }).finally(() => {
    userLoading.value = false;
  });
}

/**
 * 触底加载更多
 */
function handleLoadMore() {
  if (userLoading.value || loadStatus.value === 'nomore') {
    return;
  }
  pageNo.value = pageNo.value + 1;
  handleLoadUserList();
}

/**
 * 已选中的用户对象列表
 */
const selectedUsers = computed(() => {
  return selectedIds.value.map(id => selectedUserMap.value[id]).filter(user => user !== undefined);
});

/**
 * 切换选中用户，单选覆盖、多选增删
 * @param user 用户对象
 */
function handleToggleUser(user: SysUserRow) {
  if (!props.multiple) {
    selectedIds.value = [user.id];
    selectedUserMap.value = {[user.id]: user};
    return;
  }
  const index = selectedIds.value.indexOf(user.id);
  if (index === -1) {
    selectedIds.value.push(user.id);
    selectedUserMap.value[user.id] = user;
  } else {
    selectedIds.value.splice(index, 1);
    delete selectedUserMap.value[user.id];
  }
}

/**
 * 确认选择，向外抛出选中的用户对象
 */
function handleConfirm() {
  if (selectedIds.value.length === 0) {
    toast(props.multiple ? '请选择用户' : '请选择' + props.title.replace('选择', ''));
    return;
  }
  emit('confirm', selectedUsers.value);
}

/**
 * 关闭弹层
 */
function handleClose() {
  emit('update:show', false);
}
</script>
<style scoped lang="scss">
.user-picker {
  flex: none;
}

.picker-loadmore {
  padding-bottom: 12px;
}

.picker-body {
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;

  .picker-search {
    background-color: $app-bg-card;
  }

  .picker-list {
    height: 320px;
  }

  .picker-tip {
    display: flex;
    justify-content: center;
    padding-top: 60px;
  }

  .picker-item {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 10px;
    border-radius: 6px;

    .picker-user {
      display: flex;
      align-items: center;
      gap: 10px;
    }

    .picker-name {
      font-size: 14px;
      color: $app-text-primary;
    }

    &.picker-item--active {
      background-color: $app-primary-light;
    }
  }
}
</style>
