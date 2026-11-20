import request from '@/api/request'

/**
 * 分页查询评测集列表
 * @param {Object} query 查询条件
 * @returns {Promise}
 */
export function pageEvalSetListAPI(query) {
    return request({
        url: '/kb/eval/pageList',
        method: 'get',
        params: query
    })
}

/**
 * 查询评测集详情
 * @param {Object} query { id }
 * @returns {Promise}
 */
export function queryEvalSetDetailAPI(query) {
    return request({
        url: '/kb/eval/detail',
        method: 'get',
        params: query
    })
}

/**
 * 创建评测集
 * @param {Object} data 评测集信息
 * @returns {Promise}
 */
export function createEvalSetAPI(data) {
    return request({
        url: '/kb/eval/create',
        method: 'post',
        params: data
    })
}

/**
 * 修改评测集
 * @param {Object} data 评测集信息
 * @returns {Promise}
 */
export function updateEvalSetAPI(data) {
    return request({
        url: '/kb/eval/update',
        method: 'post',
        params: data
    })
}

/**
 * 删除评测集
 * @param {Object} data { id }
 * @returns {Promise}
 */
export function deleteEvalSetAPI(data) {
    return request({
        url: '/kb/eval/delete',
        method: 'post',
        params: data
    })
}

/**
 * 全量保存评测题目，列表可能超8KB走body
 * @param {Object} data { setId, items }
 * @returns {Promise}
 */
export function saveEvalItemsAPI(data) {
    return request({
        url: '/kb/eval/saveItems',
        method: 'post',
        data
    })
}

/**
 * 发起检索评估
 * @param {Object} data { setId }
 * @returns {Promise}
 */
export function runEvalAPI(data) {
    return request({
        url: '/kb/eval/run',
        method: 'post',
        params: data
    })
}

/**
 * 分页查询评测运行列表
 * @param {Object} query 查询条件
 * @returns {Promise}
 */
export function pageEvalRunListAPI(query) {
    return request({
        url: '/kb/eval/run/pageList',
        method: 'get',
        params: query
    })
}

/**
 * 查询评测运行详情
 * @param {Object} query { id }
 * @returns {Promise}
 */
export function queryEvalRunDetailAPI(query) {
    return request({
        url: '/kb/eval/run/detail',
        method: 'get',
        params: query
    })
}