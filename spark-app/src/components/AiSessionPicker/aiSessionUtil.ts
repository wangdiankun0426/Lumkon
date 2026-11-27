/**
 * AI 会话选择弹层状态组合，首页与 AI 应用页共用
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import {ref} from "vue";
import type {Ref} from "vue";

/**
 * 会话类型，agent=智能体，model=模型
 */
export type AiSessionTargetType = 'agent' | 'model';

/**
 * 弹层当前点击的智能体/模型，仅取弹层用到的字段
 */
export interface AiSessionTarget {
  /**
   * 智能体/模型id
   */
  id?: number | string;

  /**
   * 名称
   */
  name?: string;
}

/**
 * 会话记录列表项，仅取进入对话所需字段
 */
export interface AiSessionItem {
  /**
   * 会话空间id
   */
  spaceId?: number | string | null;
}

/**
 * useAiSessionPicker 返回值
 */
export interface UseAiSessionPickerReturn {
  /**
   * 弹层显隐
   */
  show: Ref<boolean>;

  /**
   * 弹层标题
   */
  title: Ref<string>;

  /**
   * 当前点击的智能体/模型
   */
  target: Ref<AiSessionTarget>;

  /**
   * 会话类型
   */
  targetType: Ref<AiSessionTargetType>;

  /**
   * 打开会话选择弹层
   */
  open: (item: AiSessionTarget, type: AiSessionTargetType) => void;

  /**
   * 选择已有会话进入对话
   */
  handleSelect: (session: AiSessionItem) => void;

  /**
   * 开启新对话
   */
  handleNew: () => void;
}

/**
 * AI会话选择
 * 点击智能体/模型先弹出会话记录
 * 首页与AI应用页共用
 * @returns 弹层状态与操作方法
 */
export function useAiSessionPicker(): UseAiSessionPickerReturn {
  // 弹层显隐
  const show = ref<boolean>(false);
  // 弹层标题
  const title = ref<string>("会话记录");
  // 当前点击的智能体/模型
  const target = ref<AiSessionTarget>({});
  // 会话类型：agent=智能体，model=模型
  const targetType = ref<AiSessionTargetType>("agent");

  /**
   * 打开会话选择弹层
   * @param item 智能体/模型
   * @param type 会话类型：agent=智能体，model=模型
   */
  function open(item: AiSessionTarget, type: AiSessionTargetType): void {
    target.value = item;
    targetType.value = type;
    title.value = (item.name || '会话') + ' · 会话记录';
    show.value = true;
  }

  /**
   * 选择已有会话进入对话
   * @param session 会话
   */
  function handleSelect(session: AiSessionItem): void {
    openChat(session.spaceId);
  }

  /**
   * 开启新对话
   */
  function handleNew(): void {
    openChat(null);
  }

  /**
   * 进入聊天页
   * @param spaceId 已有会话空间id，为空表示开始新对话
   */
  function openChat(spaceId?: number | string | null): void {
    uni.navigateTo({
      url: '/views/chat/index',
      success: function (res) {
        res.eventChannel.emit('setTarget', {
          target: {
            id: target.value.id,
            name: target.value.name,
            chatSpaceId: spaceId || null
          },
          targetType: targetType.value
        });
      }
    });
  }

  return {show, title, target, targetType, open, handleSelect, handleNew};
}
