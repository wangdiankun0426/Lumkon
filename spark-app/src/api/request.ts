/**
 * axios 实例，请求一律走 uni.request 适配器
 * 响应拦截器返回整包 ResultData；601 登录过期跳转后无返回值
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import axios, { AxiosError, AxiosHeaders } from 'axios';
import type { AxiosRequestConfig, AxiosResponse, InternalAxiosRequestConfig } from 'axios';
import { toast } from 'uview-plus';
import store from '@/store';
import type { ApiResult } from '@/types/api';

interface PlainHeaders {
  [key: string]: string;
}

type UniMethod = NonNullable<UniApp.RequestOptions['method']>;

/**
 * 拼接基址与请求路径
 * @param baseURL 基址
 * @param url 请求路径
 * @returns 完整地址
 */
function joinUrl(baseURL: string | undefined, url: string): string {
  if (!baseURL) {
    return url;
  }
  if (/^([a-z][a-z\d+\-.]*:)?\/\//i.test(url)) {
    return url;
  }
  return baseURL.replace(/\/+$/, '') + '/' + url.replace(/^\/+/, '');
}

/**
 * params 一律拼到查询串，与 PC 端 POST 也用 params 的约定保持一致
 * @param url 请求地址
 * @param params 查询参数
 * @returns 带查询串的地址
 */
function appendParams(url: string, params: Record<string, unknown> | undefined): string {
  if (!params) {
    return url;
  }
  const pairs: string[] = [];
  Object.keys(params).forEach(key => {
    const value = params[key];
    if (value === undefined || value === null) {
      return;
    }
    if (Array.isArray(value)) {
      value.forEach(item => pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(String(item))));
      return;
    }
    const encoded = typeof value === 'object' ? JSON.stringify(value) : String(value);
    pairs.push(encodeURIComponent(key) + '=' + encodeURIComponent(encoded));
  });
  if (!pairs.length) {
    return url;
  }
  return url + (url.indexOf('?') === -1 ? '?' : '&') + pairs.join('&');
}

/**
 * axios 1.x 的 headers 是 AxiosHeaders 实例，须转普通对象才能交给 uni.request
 * @param headers 请求头
 * @returns 普通对象形式的请求头
 */
function toPlainHeaders(headers: AxiosHeaders | PlainHeaders | undefined): PlainHeaders {
  if (!headers) {
    return {};
  }
  return typeof headers.toJSON === 'function' ? headers.toJSON() as PlainHeaders : headers;
}

/**
 * uview toast 兼容封装，展示 Error.message
 * @param err 错误对象
 */
function showErrorToast(err: unknown): void {
  const message = err instanceof Error ? err.message : String(err);
  toast(message || '请求失败');
}

/**
 * uni.request 适配器，小程序与 App 无 XMLHttpRequest
 * @param config 请求配置
 * @returns 响应 Promise
 */
function uniAdapter(config: InternalAxiosRequestConfig): Promise<AxiosResponse> {
  return new Promise((resolve, reject) => {
    uni.request({
      url: appendParams(joinUrl(config.baseURL, config.url ?? ''), config.params as Record<string, unknown> | undefined),
      method: (config.method || 'get').toUpperCase() as UniMethod,
      header: toPlainHeaders(config.headers),
      data: config.data,
      timeout: config.timeout,
      success: res => resolve({
        data: res.data,
        status: res.statusCode,
        statusText: res.errMsg || '',
        headers: res.header || {},
        config: config,
        request: null,
      }),
      fail: err => reject(new AxiosError(err.errMsg || '网络请求失败', 'ERRNETWORK', config, null)),
    });
  });
}

const service = axios.create({
  baseURL: process.env.BASE_HTTP_API,
  timeout: 1000 * 60,
  adapter: uniAdapter,
});

/**
 * 业务请求入口，返回整包信封；601 场景解析为 undefined
 * @param config 请求配置
 * @returns 信封 Promise
 */
export function request<T>(config: AxiosRequestConfig): Promise<ApiResult<T> | undefined> {
  return service(config) as unknown as Promise<ApiResult<T> | undefined>;
}

// 请求拦截器
service.interceptors.request.use(
  config => {
    // 添加请求头等前置处理
    config.headers['Authorization'] = store.getters['user/getToken'];
    // 过滤 params 中 undefined 和 null 的值
    if (config.params) {
      const source = config.params as Record<string, unknown>;
      config.params = Object.keys(source)
        .filter(key => source[key] !== undefined && source[key] !== null)
        .reduce((obj: Record<string, unknown>, key: string) => {
          obj[key] = source[key];
          return obj;
        }, {});
    }
    return config;
  },
  (error: AxiosError) => {
    // 请求错误处理
    showErrorToast(error);
    return Promise.reject(error);
  }
);

// 响应拦截器
service.interceptors.response.use(
  (response: AxiosResponse): AxiosResponse => {
    const result = response.data as ApiResult<unknown>;
    // 响应后处理
    if (response.status === 200 && result.code === 200) {
      return Promise.resolve(response.data) as unknown as AxiosResponse;
    }
    if (result.code === 601) {
      uni.reLaunch({
        url: '/pages/login',
      });
      return undefined as unknown as AxiosResponse;
    }
    toast(result.message);
    return Promise.resolve(response.data) as unknown as AxiosResponse;
  },
  (error: AxiosError) => {
    showErrorToast(error);
    return Promise.reject(error);
  }
);

export default service;
