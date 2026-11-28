import * as echarts from 'echarts';
import { getTheme } from '@/utils/themeUtil';

/**
 * 图表中性色 token，canvas 取色用的实色集合
 */
export interface ChartTokens {
  /**
   * 次级文字色
   */
  text: string;

  /**
   * 品牌主色
   */
  primary: string;

  /**
   * 分割线色
   */
  split: string;

  /**
   * 浮层底色
   */
  tooltipBg: string;
}

/**
 * 读取 html 根节点上的 CSS 变量计算值
 * @param name 变量名，含 -- 前缀
 * @returns 计算值
 */
export function getCssVar(name: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
}

/**
 * 图表中性色 token，供业务 option 构建时取色，canvas 不识别 var()，必须读计算值
 * @returns 中性色集合
 */
export function chartTokens(): ChartTokens {
  return {
    text: getCssVar('--app-text-secondary'),
    primary: getCssVar('--app-primary'),
    split: getCssVar('--app-border-light'),
    tooltipBg: getCssVar('--app-bg-overlay')
  };
}

/**
 * 注册 app-dark 图表主题，按当前 CSS 变量实时取值，需在主题切换后重新注册
 */
export function registerAppChartTheme(): void {
  const tokens = chartTokens();
  echarts.registerTheme('app-dark', {
    backgroundColor: 'transparent',
    color: ['#4d8dff', '#34c759', '#ff9500', '#af52de', '#00c7be', '#ff6b9d', '#5e72e4'],
    textStyle: { color: tokens.text },
    categoryAxis: {
      axisLine: { lineStyle: { color: tokens.split } },
      axisTick: { lineStyle: { color: tokens.split } },
      axisLabel: { color: tokens.text },
      splitLine: { lineStyle: { color: tokens.split } }
    },
    valueAxis: {
      axisLine: { lineStyle: { color: tokens.split } },
      axisTick: { lineStyle: { color: tokens.split } },
      axisLabel: { color: tokens.text },
      splitLine: { lineStyle: { color: tokens.split } }
    },
    legend: { textStyle: { color: tokens.text } },
    tooltip: {
      backgroundColor: tokens.tooltipBg,
      borderColor: getCssVar('--app-border'),
      textStyle: { color: getCssVar('--app-text-primary') }
    }
  });
}

/**
 * 当前主题对应的 echarts 主题名，亮色返回 undefined 走默认主题
 * @returns 主题名
 */
export function currentChartTheme(): string | undefined {
  return getTheme() === 'dark' ? 'app-dark' : undefined;
}
