/**
 * 截图工具纯逻辑：鼠标坐标与截图图像像素互换、选区规范化与裁剪
 *
 * 坐标一律以截图图像像素为准，不依赖 devicePixelRatio，保证 100%/125%/150%
 * 缩放下框选区域与导出图像像素一致。
 *
 * @author wangdiankun
 * @since 2026-12-04
 */

/**
 * 图像坐标点
 */
export interface ImagePoint {
  x: number;
  y: number;
}

/**
 * 矩形区域，坐标单位为截图像素
 */
export interface ImageRect {
  x: number;
  y: number;
  width: number;
  height: number;
}

/**
 * 图像尺寸
 */
export interface ImageSize {
  width: number;
  height: number;
}

/**
 * 涂抹类工具类型
 */
export type DrawTool = 'brush' | 'rect' | 'arrow' | 'text' | 'eraser' | 'mosaic';

/**
 * 画笔笔划，points 为图像坐标点序列
 */
export interface BrushOperation {
  type: 'brush';
  points: ImagePoint[];
  color: string;
  width: number;
}

/**
 * 矩形标注
 */
export interface RectOperation {
  type: 'rect';
  rect: ImageRect;
  color: string;
  width: number;
}

/**
 * 箭头标注，from/to 为图像坐标
 */
export interface ArrowOperation {
  type: 'arrow';
  from: ImagePoint;
  to: ImagePoint;
  color: string;
  width: number;
}

/**
 * 文字标注，坐标为文字基线左上角
 */
export interface TextOperation {
  type: 'text';
  point: ImagePoint;
  text: string;
  color: string;
  fontSize: number;
}

/**
 * 橡皮擦笔刷路径，沿路径擦除已绘制内容
 */
export interface EraserOperation {
  type: 'eraser';
  points: ImagePoint[];
  brushSize: number;
}

/**
 * 马赛克笔刷路径，沿路径按笔刷大小连续涂抹
 */
export interface MosaicOperation {
  type: 'mosaic';
  points: ImagePoint[];
  brushSize: number;
  blockSize: number;
}

/**
 * 可撤销的绘制操作
 */
export type DrawOperation = BrushOperation | RectOperation | ArrowOperation | TextOperation | EraserOperation | MosaicOperation;

/**
 * 把数值限制在闭区间内
 * @param value 原值
 * @param min 下界
 * @param max 上界
 */
export function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max);
}

/**
 * 鼠标视口坐标换算为截图图像像素坐标
 * @param clientX 鼠标 X 视口坐标
 * @param clientY 鼠标 Y 视口坐标
 * @param bounds 图像在视口中的显示区域
 * @param image 截图原始像素尺寸
 */
export function toImagePoint(
    clientX: number,
    clientY: number,
    bounds: ImageRect,
    image: ImageSize
): ImagePoint {
  const scaleX = image.width / bounds.width;
  const scaleY = image.height / bounds.height;
  return {
    x: clamp((clientX - bounds.x) * scaleX, 0, image.width),
    y: clamp((clientY - bounds.y) * scaleY, 0, image.height)
  };
}

/**
 * 把拖拽起止点规范化为非负矩形，反向拖拽也能得到正确选区
 * @param start 起点
 * @param end 终点
 */
export function normalizeSelection(start: ImagePoint, end: ImagePoint): ImageRect {
  return {
    x: Math.min(start.x, end.x),
    y: Math.min(start.y, end.y),
    width: Math.abs(end.x - start.x),
    height: Math.abs(end.y - start.y)
  };
}

/**
 * 把选区裁剪到图像范围内并取整
 * @param rect 原选区
 * @param image 图像尺寸
 */
export function clampRect(rect: ImageRect, image: ImageSize): ImageRect {
  const x = Math.round(clamp(rect.x, 0, image.width));
  const y = Math.round(clamp(rect.y, 0, image.height));
  const right = Math.round(clamp(rect.x + rect.width, 0, image.width));
  const bottom = Math.round(clamp(rect.y + rect.height, 0, image.height));
  return {
    x,
    y,
    width: Math.max(right - x, 0),
    height: Math.max(bottom - y, 0)
  };
}

/**
 * 选区是否可用于裁剪导出
 * @param rect 选区
 */
export function isValidSelection(rect: ImageRect): boolean {
  return rect.width >= 1 && rect.height >= 1;
}