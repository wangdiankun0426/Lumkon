/**
 * Chat WebSocket 协议类型
 * 帧形状按后端 DataContentVO/MsgActionEnum 与 views/chat/index.vue 收发消费点核对定义，不收录未消费的字段
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ChatMsgRow, ChatMsgAttRow } from '@/api/chat/msg';

/**
 * 消息动作，对齐后端 MsgActionEnum，仅登记移动端收发实际消费的值
 */
export const WS_ACTION = {
  /**
   * 1 连接握手，onopen 后携带本人id发送一次
   */
  connect: 1,

  /**
   * 2 聊天消息，用户发送消息内容
   */
  msg: 2,

  /**
   * 3 送达签收，收到带服务端id的对方消息即回发
   */
  sign: 3,

  /**
   * 4 已读，带id消息正在当前会话展示时回发
   */
  read: 4,

  /**
   * 6 AI思考态，流式思考分片帧
   */
  thinking: 6
} as const

/**
 * 出站图片附件，历史图片不带url，本地乐观消息临时路径发送时携带
 */
export interface WsSendImageAtt {
  /**
   * 附件id
   */
  objId: number;

  /**
   * 本地临时路径，仅发送侧乐观展示用
   */
  url?: string;
}

/**
 * 出站帧聊天负载，按各发送点实际写入的字段定义，签收帧整体转发入站负载
 */
export interface WsSendChatMsg {
  /**
   * 消息id，仅已读帧携带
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
   * 创建时间，本地乐观消息由发送端生成
   */
  createdDt?: string;

  /**
   * 图片附件列表，仅AI会话发送时携带
   */
  images?: WsSendImageAtt[];
}

/**
 * 出站帧，对应 sendWebSocketData 的入参形状
 */
export interface WsSendFrame {
  /**
   * 动作类型，取值见 WS_ACTION
   */
  action: number;

  /**
   * 聊天消息负载
   */
  chatMsg?: WsSendChatMsg;

  /**
   * 图片附件id列表，携带图片的消息发送时附带
   */
  imageIds?: number[];
}

/**
 * 入站聊天消息负载，服务端落库消息带id，流式分片不带id，故id与message收窄为可选
 */
export type WsRecvChatMsg = Omit<ChatMsgRow, 'id' | 'message'> & {
  /**
   * 消息id，落库后的完整消息才携带
   */
  id?: number;

  /**
   * 消息内容，思考分片与流式回复为增量片段
   */
  message?: string;
}

/**
 * 入站帧，对应后端 DataContentVO，所有推送帧均携带 chatMsg
 */
export interface WsRecvFrame {
  /**
   * 动作类型，仅思考帧用 6 判别，其余消费点不读取
   */
  action?: number;

  /**
   * 聊天消息负载
   */
  chatMsg: WsRecvChatMsg;

  /**
   * RAG参考文档附件列表，移动端当前未消费
   */
  references?: ChatMsgAttRow[];

  /**
   * 图片附件id列表，实时帧只带id不带images
   */
  imageIds?: number[];

  /**
   * 工作流实例附件列表
   */
  workflowInstances?: ChatMsgAttRow[];
}

/**
 * 判定解析结果是否为合法入站帧，协议外或形状异常的JSON按无效处理
 * @param value JSON.parse 的结果
 * @returns 是否为入站帧
 */
export function isWsFrame(value: unknown): value is WsRecvFrame {
  if (typeof value !== 'object' || value === null || Array.isArray(value)) {
    return false;
  }
  const frame = value as Record<string, unknown>;
  return typeof frame.chatMsg === 'object' && frame.chatMsg !== null;
}

/**
 * 消息帧事件，只声明消费字段
 */
export interface WsMessageEvent {
  /**
   * 帧文本内容
   */
  data: string;
}

/**
 * 连接关闭事件，4401 表示登录失效
 */
export interface WsCloseEvent {
  /**
   * 关闭码
   */
  code?: number;
}

/**
 * 小程序 SocketTask 包装出的 WebSocket 形状
 * 包装对象的 onXxx 经 Object.defineProperty 定义为只读setter，赋值实际落入内部 _onXxx 槽
 */
export interface PseudoSocket {
  /**
   * 连接状态，取值对齐 WebSocket readyState
   */
  readyState: number;

  /**
   * 发送文本帧
   * @param data 帧文本
   */
  send(data: string): void;

  /**
   * 关闭连接
   */
  close(): void;

  /**
   * 连接建立回调
   */
  onopen: ((event?: unknown) => void) | null;

  /**
   * 收到帧回调
   */
  onmessage: ((event: WsMessageEvent) => void) | null;

  /**
   * 连接错误回调
   */
  onerror: ((event?: unknown) => void) | null;

  /**
   * 连接关闭回调
   */
  onclose: ((event?: WsCloseEvent) => void) | null;
}

/**
 * 聊天连接统一形状，H5 为原生 WebSocket，小程序为 SocketTask 包装对象
 */
export type SocketLike = WebSocket | PseudoSocket;

/**
 * wx.connectSocket 入参最小形状
 */
export interface WxConnectSocketOptions {
  /**
   * 连接地址
   */
  url: string;

  /**
   * 请求头
   */
  header?: Record<string, string>;
}

/**
 * 微信小程序 SocketTask 事件消费形状，@dcloudio/types 未提供 wx 全局类型，仅声明本页用到的能力
 */
export interface WxSocketTask {
  /**
   * 注册连接建立回调
   * @param callback 回调
   */
  onOpen(callback: (event?: unknown) => void): void;

  /**
   * 注册收到帧回调
   * @param callback 回调
   */
  onMessage(callback: (event: { data: string }) => void): void;

  /**
   * 注册连接错误回调
   * @param callback 回调
   */
  onError(callback: (event?: unknown) => void): void;

  /**
   * 注册连接关闭回调
   * @param callback 回调
   */
  onClose(callback: (event?: { code?: number }) => void): void;

  /**
   * 发送文本帧
   * @param options 帧内容
   */
  send(options: { data: string }): void;

  /**
   * 关闭连接
   */
  close(): void;
}

declare global {
  /**
   * 微信小程序全局对象，@dcloudio/types 未声明，仅补聊天连接消费的最小形状
   */
  const wx: {
    /**
     * 建立 SocketTask，按微信文档必返回任务对象，调用处的判空仅作防御保留
     * @param options 连接参数
     * @returns SocketTask
     */
    connectSocket(options: WxConnectSocketOptions): WxSocketTask;
  };
}
