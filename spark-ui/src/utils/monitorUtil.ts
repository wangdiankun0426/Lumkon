/**
 * 监控检索区间选项
 */
export interface RangeOption {
  /**
   * 展示文案
   */
  label: string;

  /**
   * 区间值
   */
  value: string;

  /**
   * 回溯小时数
   */
  hours: number;
}

/**
 * 区间查询起止时间
 */
export interface TimeRange {
  /**
   * 起始时间
   */
  startTime: string;

  /**
   * 截止时间
   */
  endTime: string;
}

export const RANGE_OPTIONS: RangeOption[] = [
  { label: '近1小时', value: '1h', hours: 1 },
  { label: '近6小时', value: '6h', hours: 6 },
  { label: '近24小时', value: '24h', hours: 24 },
  { label: '近7天', value: '7d', hours: 168 }
];

function pad(num: number): string {
  return String(num).padStart(2, '0');
}

function formatDate(date: Date): string {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
    `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

/**
 * 按区间值计算查询起止时间
 * @param range 区间值
 * @returns 起止时间
 */
export function buildTimeRange(range: string | null | undefined): TimeRange {
  const hours = RANGE_OPTIONS.find(item => item.value === range)?.hours ?? RANGE_OPTIONS[0]?.hours ?? 0;
  const end = new Date();
  const start = new Date(end.getTime() - hours * 3600 * 1000);
  return { startTime: formatDate(start), endTime: formatDate(end) };
}

/**
 * 字节数转可读文本
 * @param bytes 字节
 * @returns 可读文本
 */
export function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return '0 B';
  const units = ['B', 'KB', 'MB', 'GB', 'TB'];
  const index = Math.min(Math.floor(Math.log(bytes) / Math.log(1024)), units.length - 1);
  const value = bytes / Math.pow(1024, index);
  return `${value.toFixed(index === 0 ? 0 : 1)} ${units[index]}`;
}

/**
 * 毫秒转可读耗时
 * @param ms 毫秒
 * @returns 可读耗时
 */
export function formatMs(ms: number | null | undefined): string {
  if (ms === null || ms === undefined) return '--';
  if (ms < 1000) return `${ms} ms`;
  return `${(ms / 1000).toFixed(2)} s`;
}

/**
 * 安全解析JSON字符串
 * @param text JSON文本
 * @returns 解析结果，非法文本返回 null
 */
export function parseJson(text: string | null | undefined): unknown {
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch (e) {
    return null;
  }
}
