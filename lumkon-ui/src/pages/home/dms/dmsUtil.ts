import { checkPermi } from '@/utils/permissionUtil'

/**
 * 归属对象类型：用户，对齐后端 ObjectTypeEnum
 */
export const BASE_TYPE_USER = 1

/**
 * 归属对象类型：租户，对齐后端 ObjectTypeEnum
 */
export const BASE_TYPE_TENANT = 3

/**
 * 资料库文档权限判断，共享库与个人库统一使用 my 权限
 * @param perm 通用文档管理权限串
 * @returns 是否具备该操作权限
 */
export function hasDmsPermi(perm: string): boolean {
  const parts = perm.split(':')
  const domain = parts[1] ?? ''
  const action = parts[2] ?? ''
  const personalDomain = 'my' + domain.charAt(0).toUpperCase() + domain.slice(1)
  return checkPermi('dms:' + personalDomain + ':' + action)
}

/**
 * 关注时间格式化为 MM-DD HH:mm
 * @param value 关注时间
 * @returns 格式化时间
 */
export function formatFollowTime(value?: string): string {
  if (!value) {
    return ''
  }
  return value.length >= 16 ? value.slice(5, 16) : value
}

/**
 * 日期时间格式化为 yyyy-MM-dd HH:mm
 * @param value 日期时间
 * @returns 格式化时间
 */
export function formatDateTime(value?: string): string {
  if (!value) {
    return ''
  }
  return value.length >= 16 ? value.slice(0, 16) : value
}

/**
 * 关注文档所属来源
 * @param baseType 归属对象类型
 * @returns 来源名称
 */
export function followSourceLabel(baseType?: number): string {
  return baseType === BASE_TYPE_TENANT ? '共享库' : '个人库'
}