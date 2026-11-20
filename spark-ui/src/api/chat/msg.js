import request from '@/api/request'

/**
 * 查询未读消息列表
 * @returns {Promise<AxiosResponse<any>>}
 */
export function getNoReadMsgListAPI(query) {
    return request({
        url: '/chat/msg/noReadList',
        method: 'get',
        params: query
    })
}

/**
 * 分页查询消息列表
 * @returns {Promise<AxiosResponse<any>>}
 */
export function pageMsgListAPI(query) {
    return request({
        url: '/chat/msg/pageList',
        method: 'get',
        params: query
    })
}

/**
 * 重试失败消息
 * @param query { id } 失败消息id
 * @returns {Promise<AxiosResponse<any>>}
 */
export function retryMsgAPI(query) {
    return request({
        url: '/chat/msg/retry',
        method: 'post',
        params: query
    })
}