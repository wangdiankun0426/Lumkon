/**
 * 后端统一响应契约类型
 * 响应拦截器返回整包 ResultData；blob 接口返回 Blob；601 分支无返回值，故调用侧类型带 undefined
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 后端 ResultData 信封
 */
export interface ApiResult<T> {
  /**
   * 业务状态码，200 成功，601 登录过期，其余业务失败
   */
  code: number;

  /**
   * 提示信息
   */
  message: string;

  /**
   * 业务数据
   */
  data: T;

  /**
   * 关联对象标识，部分写接口返回
   */
  objId?: number | null;
}

/**
 * 后端 PageResult 分页数据
 */
export interface PageData<T> {
  /**
   * 总条数
   */
  total: number;

  /**
   * 当前页数据行
   */
  rows?: T[];
}

/**
 * 业务异常，unwrap 收窄失败时抛出
 */
export class ApiError extends Error {
  /**
   * 业务状态码，会话失效为 -1
   */
  code: number;

  constructor(code: number, message: string) {
    super(message);
    this.code = code;
    this.name = 'ApiError';
  }
}

/**
 * 判断响应是否成功并收窄类型
 * @param res 接口返回的信封
 * @returns 是否 code 为 200
 */
export function isOk<T>(res: ApiResult<T> | undefined | null): res is ApiResult<T> {
  return res !== undefined && res !== null && res.code === 200;
}

/**
 * 取出成功响应的业务数据，失败时抛 ApiError
 * @param res 接口返回的信封
 * @returns 业务数据
 */
export function unwrap<T>(res: ApiResult<T> | undefined | null): T {
  if (res === undefined || res === null) {
    throw new ApiError(-1, '会话已失效');
  }
  if (res.code !== 200) {
    throw new ApiError(res.code, res.message || '请求失败');
  }
  return res.data;
}
