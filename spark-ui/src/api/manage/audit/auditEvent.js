import request from '@/api/request'

/**
 * 分页查询审计事件
 * @param scope 视图范围
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function pageAuditEventListAPI(scope, query) {
  return request({
    url: `${getAuditPath(scope)}/pageList`,
    method: 'get',
    params: query
  })
}

/**
 * 查询审计事件详情
 * @param scope 视图范围
 * @param eventId 事件标识
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryAuditEventDetailAPI(scope, eventId) {
  return request({
    url: `${getAuditPath(scope)}/detail`,
    method: 'get',
    params: {eventId}
  })
}

/**
 * 查询审计动作目录
 * @param scope 视图范围
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryAuditActionListAPI(scope) {
  return request({
    url: `${getAuditPath(scope)}/actionList`,
    method: 'get'
  })
}

/**
 * 分页查询在线会话
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function pageOnlineSessionListAPI(query) {
  return request({
    url: '/auth/session/pageList',
    method: 'get',
    params: query
  })
}

/**
 * 创建审计导出任务
 * @param scope 视图范围
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function createAuditExportAPI(scope, query) {
  return request({
    url: `${getAuditPath(scope)}/export`,
    method: 'post',
    params: query
  })
}

/**
 * 分页查询审计导出任务
 * @param scope 视图范围
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function pageAuditExportTaskListAPI(scope, query) {
  return request({
    url: `${getAuditPath(scope)}/export/pageList`,
    method: 'get',
    params: query
  })
}

/**
 * 下载审计导出文件
 * @param scope 视图范围
 * @param exportId 导出任务标识
 * @returns {Promise<AxiosResponse<any>>}
 */
export function downloadAuditExportAPI(scope, exportId) {
  return request({
    url: `${getAuditPath(scope)}/export/download`,
    method: 'get',
    params: {exportId},
    responseType: 'blob'
  })
}

/**
 * 按视图范围取审计接口前缀
 * @param scope 视图范围
 * @returns {string}
 */
function getAuditPath(scope) {
  return scope === 'AUTH' ? '/audit/auth' : '/audit/operate'
}
