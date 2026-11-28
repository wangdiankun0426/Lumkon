<template>
  <el-select
      v-model="innerValue"
      :multiple="multiple"
      :disabled="disabled"
      :placeholder="placeholder"
      :clearable="clearable"
      :size="size"
      :collapse-tags="collapseTags"
      :fit-input-width="fitInputWidth"
      :loading="loading && userList.length === 0"
      :popper-class="popperClass"
      @change="handleChange"
      @visible-change="handleVisibleChange"
  >
    <el-option
        v-for="user in optionList"
        :key="user.id"
        :label="user.name"
        :value="user.id"
    />
    <template #header>
      <el-input
          v-model="query.name"
          placeholder="请输入用户名称搜索"
          clearable
          v-debounce-input:500="handleSearch"
          @clear="handleSearch"
      />
    </template>
  </el-select>
</template>

<script setup lang="ts">
import { computed, getCurrentInstance, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { pageUserListAPI } from '@/api/manage/sys/user'
import type { UserQuery, UserRow } from '@/api/manage/sys/user'
import { isOk } from '@/types/api'

defineOptions({ name: 'selectUser' })

// 选中值，单选为单个 id，多选为 id 数组，与 el-select 值域对齐
type SelectedValue = number | string | Array<number | string> | null

interface Props {
  /**
   * 多选绑 ID 数组；单选绑单个 ID
   */
  modelValue?: SelectedValue

  /**
   * 是否多选
   */
  multiple?: boolean

  /**
   * 整体禁用
   */
  disabled?: boolean

  /**
   * 占位文案
   */
  placeholder?: string

  /**
   * 是否可清空
   */
  clearable?: boolean

  /**
   * 透传 el-select size，取值为 EP size 字面量联合
   */
  size?: '' | 'small' | 'default' | 'large'

  /**
   * 多选时是否折叠 tag
   */
  collapseTags?: boolean

  /**
   * 下拉宽度跟随输入框
   */
  fitInputWidth?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: null,
  multiple: false,
  disabled: false,
  placeholder: '请选择用户',
  clearable: true,
  size: '',
  collapseTags: false,
  fitInputWidth: true
})

const emit = defineEmits<{
  /**
   * 同步选中值
   */
  'update:modelValue': [value: SelectedValue]

  /**
   * 同步选中名称，多选为名称数组、单选为名称串
   */
  'update:showValue': [value: string | string[]]

  /**
   * 选中值变化
   */
  change: [value: SelectedValue]
}>()

// 下拉选项行，含已加载用户与补齐名称的已选用户
interface UserOption {
  /**
   * 用户id
   */
  id: number | string

  /**
   * 用户名称
   */
  name?: string
}

// 每个实例独立的下拉类名，用于定位滚动容器
const popperClass = `select-user-popper-${getCurrentInstance()?.uid}`
// 下拉滚动容器
let scrollWrap: HTMLElement | null = null

// 已加载的用户数据
const userList = ref<UserRow[]>([])
// 已选用户名称缓存，用于回显未加载到的已选用户
const selectedUserMap = ref<Record<string, string>>({})
// 分页与搜索条件
const query = ref<UserQuery>({ pageNo: 1, pageSize: 20, name: undefined })
const total = ref<number>(0)
const loading = ref<boolean>(false)

// el-select 内部值，由 props.modelValue 同步
const innerValue = ref<SelectedValue>(
    props.multiple
      ? (Array.isArray(props.modelValue) ? [...props.modelValue] : [])
      : props.modelValue
)

// 是否还有未加载的用户
const hasMore = computed<boolean>(() => userList.value.length < total.value)

// 下拉选项 = 已加载用户 + 未加载到的已选用户
const optionList = computed<UserOption[]>(() => {
  const list: UserOption[] = [...userList.value]
  const existIds = new Set<number | string>(list.map(user => user.id))
  getSelectedIds(props.modelValue).forEach(id => {
    if (!existIds.has(id) && selectedUserMap.value[id]) {
      list.push({ id, name: selectedUserMap.value[id] })
    }
  })
  return list
})

// 同步外部传入的 modelValue
watch(() => props.modelValue, (val) => {
  if (props.multiple) {
    innerValue.value = Array.isArray(val) ? [...val] : []
  } else {
    innerValue.value = val
  }
  syncSelectedUserNames(val)
}, { deep: true })

onMounted(() => {
  loadUserList()
  syncSelectedUserNames(props.modelValue)
})

onBeforeUnmount(() => {
  unbindScroll()
})

/**
 * 归一化选中值为 ID 数组
 * @param val 选中的用户 ID 或 ID 数组
 * @returns ID 数组
 */
function getSelectedIds(val: SelectedValue): Array<number | string> {
  const ids = Array.isArray(val) ? val : [val]
  return ids.filter((id): id is number | string => id != null && id !== '')
}

/**
 * 分页查询用户列表
 * @param append 是否追加到已有数据之后，滚动加载时为 true
 */
function loadUserList(append: boolean = false): void {
  if (append && loading.value) {
    return
  }
  loading.value = true
  pageUserListAPI(query.value).then(res => {
    if (!isOk(res)) {
      return
    }
    const rows = res.data.rows || []
    userList.value = append ? [...userList.value, ...rows] : rows
    total.value = res.data.total
    cacheUserNames(userList.value)
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 缓存用户名称，供已选回显与 showValue 使用
 * @param users 用户列表
 */
function cacheUserNames(users: UserRow[]): void {
  users.forEach(user => {
    selectedUserMap.value[user.id] = user.name ?? ''
  })
}

/**
 * 补齐已选用户的名称，避免未加载到的已选用户回显为 ID
 * @param val 当前选中的用户 ID 或 ID 数组
 */
function syncSelectedUserNames(val: SelectedValue): void {
  const missingIds = getSelectedIds(val).filter(id => selectedUserMap.value[id] == null)
  if (missingIds.length === 0) {
    return
  }
  pageUserListAPI({ ids: missingIds.join(','), page: false }).then(res => {
    if (!isOk(res)) {
      return
    }
    cacheUserNames(res.data.rows || [])
  })
}

/**
 * 名称搜索，重置到第一页
 */
function handleSearch(): void {
  query.value.name = query.value.name || undefined
  query.value.pageNo = 1
  loadUserList()
}

/**
 * 下拉展开时绑定滚动监听，用于滚动到底部加载下一页
 * @param visible 下拉是否展开
 */
function handleVisibleChange(visible: boolean): void {
  if (!visible) {
    return
  }
  nextTick(() => {
    // 下拉内容由 teleport 渲染，需通过类名定位内部滚动容器
    const wrap = document.querySelector<HTMLElement>(`.${popperClass} .el-scrollbar__wrap`)
    if (!wrap) {
      return
    }
    unbindScroll()
    scrollWrap = wrap
    wrap.addEventListener('scroll', handleScroll)
  })
}

/**
 * 滚动到底部时加载下一页
 * @param event 滚动事件
 */
function handleScroll(event: Event): void {
  if (!hasMore.value || loading.value) {
    return
  }
  // 滚动容器固定为触发元素，取几何属性需断言为 HTMLElement
  const { scrollTop, scrollHeight, clientHeight } = event.target as HTMLElement
  if (scrollHeight - scrollTop - clientHeight > 20) {
    return
  }
  query.value.pageNo = (query.value.pageNo ?? 1) + 1
  loadUserList(true)
}

/**
 * 解绑下拉滚动监听
 */
function unbindScroll(): void {
  if (scrollWrap) {
    scrollWrap.removeEventListener('scroll', handleScroll)
    scrollWrap = null
  }
}

/**
 * 根据 ID 数组反查名称数组
 * @param ids 用户 ID 数组
 * @returns 名称数组
 */
function getNamesByIds(ids: Array<number | string>): string[] {
  return ids.map(id => selectedUserMap.value[id]).filter((name): name is string => Boolean(name))
}

// 选项变化时同步外部 v-model 与 showValue
function handleChange(val: SelectedValue): void {
  emit('update:modelValue', val)
  if (props.multiple) {
    emit('update:showValue', Array.isArray(val) ? getNamesByIds(val) : [])
  } else {
    const name = val === null || Array.isArray(val) ? undefined : selectedUserMap.value[val]
    emit('update:showValue', name || '')
  }
  emit('change', val)
}

// 对外暴露重新加载用户列表的方法
defineExpose({
  reload(): void {
    query.value.pageNo = 1
    loadUserList()
  }
})
</script>

<style scoped lang="scss">
</style>
