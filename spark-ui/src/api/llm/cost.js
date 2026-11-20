import request from '@/api/request.js'

/**
 * 查询成本总计
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryCostSummaryAPI(query) {
    return request({
        url: '/llm/modelCost/summary',
        method: 'get',
        params: query
    })
}

/**
 * 按日期查询成本趋势
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryCostTrendAPI(query) {
    return request({
        url: '/llm/modelCost/trend',
        method: 'get',
        params: query
    })
}

/**
 * 按维度统计成本
 * @param query 查询参数
 * @returns {Promise<AxiosResponse<any>>}
 */
export function queryCostStatsAPI(query) {
    return request({
        url: '/llm/modelCost/stats',
        method: 'get',
        params: query
    })
}
