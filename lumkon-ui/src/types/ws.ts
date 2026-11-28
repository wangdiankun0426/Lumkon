/**
 * Chat WebSocket 协议类型（PC 端）
 * 帧形状按后端 DataContentVO/MsgActionEnum（lumkon-common）、推送构造点
 * （lumkon-web ChatWebSocketEndpoint 与 lumkon-chat ChatMsgServiceImpl）与
 * components/Chat/index.vue 实际收发消费点核对定义，不收录未消费的字段
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ChatMsgAttRow, ChatMsgRow } from '@/api/chat/msg';

/**
 * 消息动作，对齐后端 MsgActionEnum，仅登记 PC 端收发实际消费的值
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
   * 3 送达签收，收到带服务端id的对方消息即回发，与是否正在查看该会话无关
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
} as const;

/**
 * 出站图片附件，url 仅本端乐观消息的 blob 预览地址；
 * 后端 ChatMsg 实体无 images 字段，服务端反序列化后忽略，实际图片走顶层 imageIds
 */
export interface WsSendImageAtt {
  /**
   * 附件id
   */
  objId?: number;

  /**
   * 本地预览地址，仅发送侧乐观展示用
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
 * 出站帧，对应 setOnopenMessage/doSend/setOnmessageMessage 各发送点的 JSON 结构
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
 * 入站聊天消息负载，对应后端 ChatMsg 实体序列化结果；
 * 落库后的完整消息带 id，流式分片不带 id，message 为增量片段或全量答案
 */
export type WsRecvChatMsg = ChatMsgRow;

/**
 * 入站帧，对应后端 DataContentVO；
 * 仅思考帧 action=6，工具帧与完整消息帧不携带 action，其他终端回推的用户消息携带 action=2
 */
export interface WsRecvFrame {
  /**
   * 动作类型，仅思考帧用 6 判别，其余消费点不读取
   */
  action?: number;

  /**
   * 聊天消息负载，服务端推送帧均携带
   */
  chatMsg: WsRecvChatMsg;

  /**
   * RAG参考文档附件列表，AI完整回复帧携带
   */
  references?: ChatMsgAttRow[];

  /**
   * 图片附件id列表，实时帧只带id不带images，消费点补齐后供气泡渲染
   */
  imageIds?: number[];

  /**
   * 工作流实例附件列表，AI完整回复帧携带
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
