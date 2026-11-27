import axios from 'axios'
import {toast} from "uview-plus";
import store from '@/store'

// 小程序与 App 无 XMLHttpRequest，请求一律走 uni.request
function joinUrl(baseURL, url) {
    if (!baseURL) {
        return url;
    }
    if (/^([a-z][a-z\d+\-.]*:)?\/\//i.test(url)) {
        return url;
    }
    return baseURL.replace(/\/+$/, '') + '/' + url.replace(/^\/+/, '');
}

// params 一律拼到查询串，与 PC 端 POST 也用 params 的约定保持一致
function appendParams(url, params) {
    if (!params) {
        return url;
    }
    const pairs = [];
    Object.keys(params).forEach(key => {
        const value = params[key];
        if (value === undefined || value === null) {
            return;
        }
        if (Array.isArray(value)) {
            value.forEach(item => pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(item)));
            return;
        }
        const encoded = typeof value === 'object' ? JSON.stringify(value) : value;
        pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(encoded));
    });
    if (!pairs.length) {
        return url;
    }
    return url + (url.indexOf('?') === -1 ? '?' : '&') + pairs.join('&');
}

// axios 1.x 的 headers 是 AxiosHeaders 实例，须转普通对象才能交给 uni.request
function toPlainHeaders(headers) {
    if (!headers) {
        return {};
    }
    return typeof headers.toJSON === 'function' ? headers.toJSON() : headers;
}

function uniAdapter(config) {
    return new Promise((resolve, reject) => {
        uni.request({
            url: appendParams(joinUrl(config.baseURL, config.url), config.params),
            method: (config.method || 'get').toUpperCase(),
            header: toPlainHeaders(config.headers),
            data: config.data,
            timeout: config.timeout,
            success: res => resolve({
                data: res.data,
                status: res.statusCode,
                statusText: res.errMsg || '',
                headers: res.header || {},
                config: config,
                request: null
            }),
            fail: err => reject(new axios.AxiosError(err.errMsg || '网络请求失败', 'ERRNETWORK', config, null))
        });
    });
}

const service = axios.create({
    baseURL: process.env.BASE_HTTP_API,
    timeout: 1000 * 60,
    adapter: uniAdapter,
})

// 请求拦截器
service.interceptors.request.use(
    config => {
        // 添加请求头等前置处理
        config.headers['Authorization'] = store.getters['user/getToken'];
        // 如果存在params，处理它
        if (config.params) {
            // 使用Object.keys遍历对象属性并过滤掉undefined和null的值
            config.params = Object.keys(config.params)
                .filter(key => config.params[key] !== undefined && config.params[key] !== null)
                .reduce((obj, key) => {
                    obj[key] = config.params[key];
                    return obj;
                }, {});
        }
        return config
    },
    error => {
        // 请求错误处理
        toast(error);
        return Promise.reject(error)
    }
)

// 响应拦截器
service.interceptors.response.use(
    response => {
        // 响应后处理
        if (response.status === 200 && response.data.code === 200) {
            return Promise.resolve(response.data)
        } else {
            if (response.data.code === 601) {
                uni.reLaunch({
                    url: '/pages/login'
                });
            } else {
                toast(response.data.message);
                return Promise.resolve(response.data)
            }
        }
    },
    error => {
        toast(error);
        return Promise.reject(error)
    }
)

export default service
