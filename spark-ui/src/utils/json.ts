/**
 * JSON 解析收口，业务代码禁止裸 JSON.parse 后直接取字段
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 反序列化并断言为目标类型
 * @param src JSON 文本
 * @returns 解析结果
 */
export function parseAs<T>(src: string): T {
  return JSON.parse(src) as T;
}

/**
 * 安全反序列化，失败返回 null，用于用户输入与本地缓存等不可信来源
 * @param src JSON 文本
 * @returns 解析结果或 null
 */
export function tryParseAs<T>(src: string | null | undefined): T | null {
  if (!src) {
    return null;
  }
  try {
    return JSON.parse(src) as T;
  } catch (e) {
    return null;
  }
}
