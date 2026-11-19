import request from '@/api/request.js'

/**
 * 分页查询调用链路聚合列表
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function pageTraceListAPI(query) {
    return request({
        url: '/llm/trace/pageList',
        method: 'get',
        params: query
    })
}

/**
 * 查询单条链路的全部span明细
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryTraceSpanListAPI(query) {
    return request({
        url: '/llm/trace/spanList',
        method: 'get',
        params: query
    })
}