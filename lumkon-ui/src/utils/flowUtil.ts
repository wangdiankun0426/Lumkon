/**
 * 流程列表展示工具
 * 统一紧急程度与流程类型的标签配色，保证各工作台页面视觉一致
 *
 * @author wangdiankun
 * @since 2026-12-02
 */

/**
 * el-tag 支持的语义类型
 */
export type FlowTagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

/**
 * 紧急程度标签配色：一般中性、重要警示、紧急危险
 * @param levelName 紧急程度名称
 * @returns el-tag 语义类型
 */
export function levelTagType(levelName?: string): FlowTagType {
  if (levelName === '紧急') {
    return 'danger';
  }
  if (levelName === '重要') {
    return 'warning';
  }
  return 'info';
}

/**
 * 流程类型标签配色：知识库归档流程用成功色，其余类型用信息色
 * @param typeName 流程类型名称
 * @returns el-tag 语义类型
 */
export function typeTagType(typeName?: string): FlowTagType {
  if (typeName === '知识库归档流程') {
    return 'success';
  }
  return 'primary';
}