/**
 * axios 实例与类型化请求入口
 * 响应拦截器返回整包 ResultData；blob 接口返回 Blob；601 登录过期跳转后无返回值
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import axios from 'axios';
import type { AxiosError, AxiosRequestConfig, AxiosResponse } from 'axios';
import { ElMessage } from 'element-plus';
import store from '@/store';
import router from '@/router';
import type { ApiResult } from '@/types/api';

const service = axios.create({
    baseURL: process.env.BASE_HTTP_API,
    timeout: 1000 * 60,
});

/**
 * 业务请求入口，返回整包信封；601 场景解析为 undefined
 * @param config 请求配置
 * @returns 信封 Promise
 */
export function request<T>(config: AxiosRequestConfig): Promise<ApiResult<T> | undefined> {
    return service(config) as unknown as Promise<ApiResult<T> | undefined>;
}

/**
 * 二进制流请求入口，文件下载场景
 * @param config 请求配置，需带 responseType: 'blob'
 * @returns Blob Promise，601 场景解析为 undefined
 */
export function requestBlob(config: AxiosRequestConfig): Promise<Blob | undefined> {
    return service({ ...config, responseType: 'blob' }) as unknown as Promise<Blob | undefined>;
}

// 请求拦截器
service.interceptors.request.use(
    config => {
        // 避免 request→typed→store→api 循环引用，拦截器直读 token getter
        config.headers['Authorization'] = store.getters['user/getToken'];
        // 过滤 params 中 undefined、null 和空串的值
        if (config.params) {
            const source = config.params as Record<string, unknown>;
            config.params = Object.keys(source)
                .filter(key => source[key] !== undefined && source[key] !== null && source[key] !== '')
                .reduce((obj: Record<string, unknown>, key: string) => {
                    obj[key] = source[key];
                    return obj;
                }, {});
        }
        return config;
    },
    (error: AxiosError) => {
        // 请求错误处理
        console.log('request error', error?.response?.status || error?.code || 'unknown');
        return Promise.reject(error);
    }
);

// 响应拦截器
service.interceptors.response.use(
    (response: AxiosResponse): AxiosResponse => {
        // 二进制流响应（文件下载）直接返回 Blob
        if (response.config.responseType === 'blob' || response.data instanceof Blob) {
            return Promise.resolve(response.data) as unknown as AxiosResponse;
        }
        const result = response.data as ApiResult<unknown>;
        // 响应后处理
        if (response.status === 200 && result.code === 200) {
            return Promise.resolve(response.data) as unknown as AxiosResponse;
        }
        if (result.code === 601) {
            router.push('/login');
            return undefined as unknown as AxiosResponse;
        }
        ElMessage.warning(result.message);
        return Promise.resolve(response.data) as unknown as AxiosResponse;
    },
    (error: AxiosError) => {
        console.log('response error', error?.response?.status || error?.code || 'unknown');
        ElMessage.warning('请求失败，请稍后重试');
        return Promise.reject(error);
    }
);

export default service;
