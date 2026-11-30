/**
 * 聊天消息历史加载与图片地址解析组合
 * 列表行在 api 层 ChatMsgRow 基础上扩展前端本地字段（未读起点、思考态、blob 预览地址），不改 api 文件
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { ref, nextTick } from 'vue'
import type { Ref } from 'vue'
import type { ScrollbarInstance } from 'element-plus'
import { getNoReadMsgListAPI, pageMsgListAPI } from '@/api/chat/msg'
import type { ChatMsgAttRow, ChatMsgPageQuery, ChatMsgRow } from '@/api/chat/msg'
import { downloadAttachmentAPI } from '@/api/dms/attachment'
import { isOk } from '@/types/api'

// 每页加载的历史消息条数
const PAGE_SIZE = 20
// 距顶部小于该距离时触发加载更早的历史
const LOAD_TOP_OFFSET = 40

/**
 * 消息图片附件，url 为本端乐观消息的 blob 预览地址，历史图片由下载后填充缓存而非回填字段
 */
export type ChatUiImage = ChatMsgAttRow & {
  /**
   * 本地 blob 预览地址
   */
  url?: string;
}

/**
 * 会话列表消息行，服务端字段加前端本地扩展字段
 */
export type ChatUiMessage = Omit<ChatMsgRow, 'images'> & {
  /**
   * 未读起点标记，模板据此展示「以下是最新消息」分隔线
   */
  unreadStart?: boolean;

  /**
   * 思考占位态，本地占位气泡等待服务端首个响应
   */
  thinkingPending?: boolean;

  /**
   * 思考过程流式累加内容
   */
  thinkingContent?: string;

  /**
   * 思考是否结束
   */
  thinkingDone?: boolean;

  /**
   * 思考区是否折叠
   */
  thinkingCollapsed?: boolean;

  /**
   * 图片附件列表，乐观消息携带本地预览地址
   */
  images?: ChatUiImage[];
}

/**
 * el-scrollbar 滚动事件负载，仅取定位所需字段
 */
export interface ChatScrollPayload {
  /**
   * 距顶部距离
   */
  scrollTop: number;

  /**
   * 距左侧距离
   */
  scrollLeft: number;
}

/**
 * 聊天消息加载
 * 首屏取未读消息（服务端同时标记已读），向上滚动按页加载更早的历史
 * 服务端按 id 倒序返回，统一转成正序（旧 -> 新）使用，历史页插到列表头部
 * @param spaceId 会话空间 id，ref 或 computed
 * @param scrollbarRef el-scrollbar 实例 ref
 * @param filter 历史查询的额外检索条件，ref 对象（如 { createdStartTime, createdEndTime }）
 * @returns 列表状态与操作方法
 */
export function useChatHistory(
  spaceId: Ref<number | null | undefined>,
  scrollbarRef: Ref<ScrollbarInstance | null>,
  filter?: Ref<ChatMsgPageQuery | null | undefined>
) {
  // 消息列表，按时间正序
  const list = ref<ChatUiMessage[]>([])
  // 是否正在加载历史
  const loading = ref<boolean>(false)
  // 是否还有更早的历史
  const hasMore = ref<boolean>(true)
  // 已加载到的历史页码
  let pageNo = 0

  /**
   * 取未读消息作为首屏
   * @returns 加载完成的 Promise
   */
  function loadUnread(): Promise<void> {
    if (!spaceId.value) {
      return Promise.resolve()
    }
    return getNoReadMsgListAPI({ spaceId: spaceId.value }).then(res => {
      // 原逻辑保留 data 判空守护，异常空包时不动已有列表
      if (!isOk(res) || !res.data) {
        return
      }
      const rows: ChatUiMessage[] = toAsc(res.data)
      // 标记未读起点，模板据此展示「以下是最新消息」分隔线
      const first = rows[0]
      if (first) {
        first.unreadStart = true
      }
      list.value = rows
    })
  }

  /**
   * 加载更早的一页历史，插到列表头部
   * @returns 加载完成的 Promise
   */
  function loadMore(): Promise<void> {
    if (loading.value || !hasMore.value || !spaceId.value) {
      return Promise.resolve()
    }
    loading.value = true
    const nextPage = pageNo + 1
    const query: ChatMsgPageQuery = {
      ...(filter ? filter.value : null),
      spaceId: spaceId.value,
      pageNo: nextPage,
      pageSize: PAGE_SIZE
    }
    return pageMsgListAPI(query).then(res => {
      if (!isOk(res)) {
        return
      }
      const rows: ChatUiMessage[] = toAsc(res.data && res.data.rows)
      pageNo = nextPage
      hasMore.value = rows.length >= PAGE_SIZE
      list.value = mergeOlder(rows, list.value)
    }).finally(() => {
      loading.value = false
    })
  }

  /**
   * 滚动到顶部附近时加载更早的历史，加载后还原视口位置，避免内容顶跑
   * 内容高度变化会让浏览器把 scrollTop 归零并派发滚动事件，这类事件不加载，否则未上拉就会把历史拉完
   * @param payload el-scrollbar 滚动事件参数 { scrollLeft, scrollTop }
   */
  function onScroll(payload: ChatScrollPayload | null | undefined): void {
    if (!payload || payload.scrollTop > LOAD_TOP_OFFSET || loading.value || !hasMore.value || !isScrollable()) {
      return
    }
    const wrap = wrapEl()
    if (!wrap) {
      return
    }
    // 记录距底部的距离，加载后按新的内容高度还原
    const bottomOffset = wrap.scrollHeight - wrap.scrollTop
    loadMore().then(() => nextTick(() => {
      wrap.scrollTop = wrap.scrollHeight - bottomOffset
    }))
  }

  /**
   * 消息区内容是否已能滚动
   * @returns 是否可滚动
   */
  function isScrollable(): boolean {
    const wrap = wrapEl()
    return !!wrap && wrap.scrollHeight > wrap.clientHeight
  }

  /**
   * 滚动到底部，直接跳转不做平滑动画，避免动画途中经过顶部触发加载历史
   */
  function scrollToBottom(): void {
    nextTick(() => {
      const scrollbar = scrollbarRef.value
      if (!scrollbar || !scrollbar.wrapRef) {
        return
      }
      scrollbar.update()
      scrollbar.scrollTo({ top: scrollbar.wrapRef.scrollHeight })
    })
  }

  /**
   * 重置为未加载状态
   */
  function reset(): void {
    list.value = []
    loading.value = false
    hasMore.value = true
    pageNo = 0
  }

  /**
   * 获取滚动容器
   * @returns 滚动容器元素
   */
  function wrapEl(): HTMLElement | undefined {
    const scrollbar = scrollbarRef.value
    return scrollbar ? scrollbar.wrapRef : undefined
  }

  return { list, loading, hasMore, loadUnread, loadMore, onScroll, isScrollable, scrollToBottom, reset }
}

/**
 * 聊天图片地址解析
 * 乐观消息自带本地objectURL，历史消息按附件id下载后缓存，供聊天框与聊天记录共用
 * @returns 图片地址解析与缓存释放方法
 */
export function useChatImages() {
  const imageUrlCache = ref<Record<number, string>>({})
  const pendingImageIds = new Set<number>()

  /**
   * 解析消息图片地址，历史图片首次解析时异步拉取附件
   * @param img 消息图片附件
   * @returns 图片地址，附件未就绪时为空串
   */
  function resolveImageUrl(img: ChatUiImage): string {
    if (img.url) {
      return img.url
    }
    const objId = img.objId
    if (objId === undefined) {
      return ''
    }
    const cached = imageUrlCache.value[objId]
    if (cached) {
      return cached
    }
    if (!pendingImageIds.has(objId)) {
      pendingImageIds.add(objId)
      downloadAttachmentAPI({ id: objId }).then(blob => {
        // 系统下载统一返回octet-stream且失败时为空流，按大小判断能否渲染
        if (blob && blob.size > 0) {
          imageUrlCache.value[objId] = URL.createObjectURL(blob)
        } else {
          pendingImageIds.delete(objId)
        }
      }).catch(() => {
        pendingImageIds.delete(objId)
      })
    }
    return ''
  }

  /**
   * 释放已缓存的图片地址
   */
  function dispose(): void {
    Object.values(imageUrlCache.value).forEach(url => URL.revokeObjectURL(url))
    imageUrlCache.value = {}
    pendingImageIds.clear()
  }

  return { resolveImageUrl, dispose }
}

/**
 * 服务端按 id 倒序返回，转为正序
 * @param rows 消息列表
 * @returns 正序列表
 */
function toAsc<T extends ChatMsgRow>(rows: T[] | null | undefined): T[] {
  return (rows || []).slice().sort((a, b) => Number(a.id) - Number(b.id))
}

/**
 * 把更早的历史页并到列表头部，按 id 去重（历史页可能与本轮已加载的消息重叠）
 * @param rows 历史页消息
 * @param current 已加载列表
 * @returns 合并后的列表
 */
function mergeOlder(rows: ChatUiMessage[], current: ChatUiMessage[]): ChatUiMessage[] {
  const loadedIds = new Set<ChatUiMessage['id']>()
  current.forEach(item => {
    if (item.id !== undefined) {
      loadedIds.add(item.id)
    }
  })
  const older = rows.filter(item => !loadedIds.has(item.id))
  return older.concat(current)
}
