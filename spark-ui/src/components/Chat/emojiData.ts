/**
 * 表情数据与贴纸消息标记工具
 * 贴纸消息以 [sticker:表情] 文本形式存储与传输，渲染时解析为大表情，后端无需改动，与移动端共用同一标记规则
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

// Emoji 列表，插入输入框与文字混排；数量控制在小体量，首次渲染的彩色字体光栅化成本与数量成正比
export const emojiList = [
  '😀', '😄', '😁', '😆', '😅', '🤣', '😂', '🙂', '😉', '😊', '🥰', '😍', '😜', '🤔', '😎', '🥳',
  '👍', '👎', '👌', '✌️', '🤞', '🤘', '👏', '🙌', '🤝', '🙏', '💪', '✊', '👊', '👋', '👆', '👉',
  '🐶', '🐱', '🐭', '🐰', '🦊', '🐻', '🐼', '🐨', '🐯', '🦁', '🐷', '🐸', '🐵', '🐧', '🦄', '🌹',
  '🍎', '🍊', '🍌', '🍉', '🍇', '🍓', '🍑', '🍔', '🍟', '🍕', '🍜', '🍣', '🍰', '🎂', '🍺', '☕',
  '⚽', '🏀', '⚾', '🎾', '🏐', '🎱', '🏓', '🏸', '🏆', '🥇', '🎮', '🎯', '🎲', '🎤', '🎬', '🎧',
  '🚗', '🚌', '🚲', '🚀', '✈️', '🚢', '🗺', '🗽', '🏰', '🎡', '🏖', '🏝', '🏔', '🏕', '🏠', '🌃',
  '⌚', '📱', '💻', '📷', '⏰', '💡', '💰', '💎', '🎁', '🎈', '🎉', '🎊', '🧧', '✉️', '📦', '🔑',
  '❤️', '🧡', '💛', '💚', '💙', '💜', '💔', '💕', '💯', '❗', '❓', '✅', '❌', '⭕', '🚫', '🔥'
] as const

/**
 * Emoji 项类型
 */
export type EmojiItem = (typeof emojiList)[number]

// 大表情贴纸，点击直接发送一条贴纸消息
export const stickerList = ['😂', '🤣', '😊', '😍', '🥰', '😎', '🤔', '😴', '😤', '😭', '🥺', '😱', '🤗', '🥳', '🤯', '😇', '👍', '👏', '🙏', '💪', '🤝', '🫶', '🎉', '🎂', '🎁', '❤️', '💔', '🔥', '✨', '💯', '🌹', '☕'] as const

/**
 * 贴纸项类型
 */
export type StickerItem = (typeof stickerList)[number]

const STICKER_PATTERN = /^\[sticker:([\s\S]+)\]$/

/**
 * 构造贴纸消息文本
 * @param emoji 贴纸表情
 * @returns 贴纸消息文本
 */
export function buildStickerMessage(emoji: string): string {
  return '[sticker:' + emoji + ']'
}

/**
 * 解析贴纸消息，仅整条消息完全匹配贴纸标记时生效
 * @param message 消息文本
 * @returns 贴纸表情，非贴纸消息返回 null
 */
export function parseSticker(message: string | null | undefined): string | null {
  if (!message) {
    return null
  }
  const match = message.match(STICKER_PATTERN)
  if (!match) {
    return null
  }
  return match[1] ?? null
}
