<!--
  截图覆盖层：冻结虚拟桌面、框选、涂鸦与导出；
  窗口由 Rust 预创建并常驻隐藏，页面负责拉取像素、绘制与回调显示
-->
<template>
  <div
      class="shot-overlay"
      @contextmenu.prevent
  >
    <canvas
        ref="baseCanvasRef"
        class="shot-overlay__base"
    ></canvas>
    <canvas
        ref="drawCanvasRef"
        class="shot-overlay__draw"
    ></canvas>

    <!--未选区时整屏压暗-->
    <div
        v-if="!selection"
        class="shot-overlay__mask"
    ></div>
    <!--选区边框用大范围投影实现选区外遮罩，不进入导出画布-->
    <div
        v-else
        class="shot-overlay__selection"
        :style="selectionStyle"
    >
      <span
          v-if="!selecting"
          class="shot-overlay__size"
      >{{ selectionSizeText }}</span>
    </div>

    <!--马赛克/橡皮擦笔刷范围跟随鼠标，限制在选区内，不参与导出-->
    <div
        v-if="brushRingVisible"
        class="shot-overlay__brush-ring"
        :style="brushRingStyle"
    ></div>

    <div
        ref="layerRef"
        class="shot-overlay__layer"
        :style="{ cursor: layerCursor }"
        @pointerenter="cursorVisible = true"
        @pointerleave="cursorVisible = false"
        @pointerdown="handlePointerDown"
        @pointermove="handlePointerMove"
        @pointerup="handlePointerUp"
        @pointercancel="handlePointerUp"
    ></div>

    <textarea
        v-if="textEditing"
        ref="textInputRef"
        v-model="textValue"
        class="shot-overlay__text-input"
        :style="textInputStyle"
        placeholder="输入文字"
        @compositionstart="handleCompositionStart"
        @compositionend="handleCompositionEnd"
        @keydown.enter="handleTextEnter"
        @keydown.esc.stop="handleTextEscape"
    ></textarea>

    <div
        v-if="selection && !selecting"
        class="shot-toolbar"
        :style="toolbarStyle"
        @pointerdown.stop
    >
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'brush' }"
          title="画笔"
          @click="selectTool('brush')"
      >
        <el-icon><EditPen/></el-icon>
        <span>画笔</span>
      </button>
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'rect' }"
          title="矩形"
          @click="selectTool('rect')"
      >
        <el-icon><Crop/></el-icon>
        <span>矩形</span>
      </button>
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'arrow' }"
          title="箭头"
          @click="selectTool('arrow')"
      >
        <el-icon><TopRight/></el-icon>
        <span>箭头</span>
      </button>
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'text' }"
          title="文字"
          @click="selectTool('text')"
      >
        <el-icon><ChatLineSquare/></el-icon>
        <span>文字</span>
      </button>
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'eraser' }"
          title="橡皮擦"
          @click="selectTool('eraser')"
      >
        <el-icon><Delete/></el-icon>
        <span>橡皮擦</span>
      </button>
      <button
          class="shot-toolbar__btn"
          :class="{ 'is-active': tool === 'mosaic' }"
          title="马赛克"
          @click="selectTool('mosaic')"
      >
        <el-icon><Grid/></el-icon>
        <span>马赛克</span>
      </button>

      <span class="shot-toolbar__divider"></span>

      <button
          class="shot-toolbar__btn"
          :disabled="operations.length === 0"
          title="撤销 Ctrl+Z"
          @click="undo"
      >
        <el-icon><RefreshLeft/></el-icon>
      </button>
      <button
          class="shot-toolbar__btn"
          :disabled="redoOperations.length === 0"
          title="重做 Ctrl+Shift+Z"
          @click="redo"
      >
        <el-icon><RefreshRight/></el-icon>
      </button>

      <span class="shot-toolbar__divider"></span>

      <button
          class="shot-toolbar__btn"
          title="取消 Esc"
          @click="cancel"
      >
        <el-icon><Close/></el-icon>
      </button>
      <button
          class="shot-toolbar__btn shot-toolbar__btn--accent"
          title="复制到剪贴板 Enter"
          @click="copyToClipboard"
      >
        <el-icon><DocumentCopy/></el-icon>
        <span>复制</span>
      </button>
      <button
          class="shot-toolbar__btn"
          title="贴图 Ctrl+T"
          @click="createPin"
      >
        <el-icon><Picture/></el-icon>
        <span>贴图</span>
      </button>
    </div>

    <div
        v-if="!selection"
        class="shot-overlay__hint"
    >拖拽选择截图区域 · Esc 取消</div>
  </div>
</template>

<script setup lang="ts">
import {computed, nextTick, onBeforeUnmount, onMounted, ref} from 'vue';
import {ElMessage} from 'element-plus';
import {ChatLineSquare, Close, Crop, Delete, DocumentCopy, EditPen, Grid, Picture, RefreshLeft, RefreshRight, TopRight} from '@element-plus/icons-vue';
import {hasTauri, invokeTauri, tauri} from '@/utils/tauri';
import {
  clamp,
  clampRect,
  isValidSelection,
  normalizeSelection,
  toImagePoint,
  type DrawOperation,
  type DrawTool,
  type ImagePoint,
  type ImageRect,
  type ImageSize
} from '@/utils/screenshotUtil';

/**
 * Rust 截图就绪事件载荷
 */
interface CapturedPayload {
  seq: number;
  width: number;
  height: number;
  originX: number;
  originY: number;
}

/**
 * 画笔颜色与操作上限
 */
const DRAW_COLOR = '#ff4d4f';
const OPERATION_LIMIT = 100;
const POINT_LIMIT = 2000;
const MOSAIC_BLOCK_SIZE = 12;
// 马赛克笔刷的屏幕视觉直径，实际涂抹范围按截图缩放换算为图像像素
const MOSAIC_BRUSH_SCREEN = 26;
const ERASER_BRUSH_SCREEN = 30;
const BRUSH_POINT_LIMIT = 600;
const TOOLBAR_WIDTH = 780;

const baseCanvasRef = ref<HTMLCanvasElement | null>(null);
const drawCanvasRef = ref<HTMLCanvasElement | null>(null);
const layerRef = ref<HTMLElement | null>(null);
const textInputRef = ref<HTMLTextAreaElement | null>(null);

const EMPTY_STYLE: Record<string, string> = {};

const imageSize = ref<ImageSize>({width: 1, height: 1});
const origin = ref<ImagePoint>({x: 0, y: 0});
const selection = ref<ImageRect | null>(null);
const selecting = ref<boolean>(false);
const tool = ref<DrawTool | null>(null);
const operations = ref<DrawOperation[]>([]);
const redoOperations = ref<DrawOperation[]>([]);
const textEditing = ref<boolean>(false);
const textValue = ref<string>('');
const textPoint = ref<ImagePoint | null>(null);
const viewport = ref({width: window.innerWidth, height: window.innerHeight});
const cursorVisible = ref<boolean>(false);
const cursorPosition = ref<ImagePoint>({x: 0, y: 0});
const cursorOverSelection = ref<boolean>(false);

let selectStart: ImagePoint | null = null;
let drawStart: ImagePoint | null = null;
let drawing = false;
let brushPoints: ImagePoint[] = [];
let mosaicPoints: ImagePoint[] = [];
let eraserPoints: ImagePoint[] = [];
let moveStart: ImagePoint | null = null;
let moveOriginRect: ImageRect | null = null;
let pointerId = 0;
let composing = false;
let unlistenCapture: (() => void) | null = null;

const selectionStyle = computed<Record<string, string>>(() => {
  if (!selection.value) {
    return EMPTY_STYLE;
  }
  const rect = selection.value;
  return {
    left: `${(rect.x / imageSize.value.width) * 100}%`,
    top: `${(rect.y / imageSize.value.height) * 100}%`,
    width: `${(rect.width / imageSize.value.width) * 100}%`,
    height: `${(rect.height / imageSize.value.height) * 100}%`
  };
});

const selectionSizeText = computed<string>(() => {
  if (!selection.value) {
    return '';
  }
  return `${Math.round(selection.value.width)} × ${Math.round(selection.value.height)}`;
});

const toolbarStyle = computed<Record<string, string>>(() => {
  if (!selection.value) {
    return EMPTY_STYLE;
  }
  const scaleX = viewport.value.width / imageSize.value.width;
  const scaleY = viewport.value.height / imageSize.value.height;
  const left = selection.value.x * scaleX;
  const top = selection.value.y * scaleY;
  const width = selection.value.width * scaleX;
  const height = selection.value.height * scaleY;
  // 工具栏优先放选区下方，空间不足时翻到上方
  const below = top + height + 8;
  const toolbarTop = below + 48 <= viewport.value.height ? below : Math.max(8, top - 56);
  const toolbarLeft = Math.min(
      Math.max(8, left + width / 2 - TOOLBAR_WIDTH / 2),
      viewport.value.width - TOOLBAR_WIDTH - 8
  );
  return {
    left: `${Math.max(8, toolbarLeft)}px`,
    top: `${toolbarTop}px`
  };
});

const textInputStyle = computed<Record<string, string>>(() => {
  if (!textPoint.value) {
    return EMPTY_STYLE;
  }
  const scaleX = viewport.value.width / imageSize.value.width;
  const scaleY = viewport.value.height / imageSize.value.height;
  return {
    left: `${textPoint.value.x * scaleX}px`,
    top: `${textPoint.value.y * scaleY}px`,
    fontSize: '16px'
  };
});

const layerCursor = computed<string>(() => {
  if (tool.value === 'mosaic' || tool.value === 'eraser') {
    return 'none';
  }
  if (!tool.value && cursorOverSelection.value) {
    return 'move';
  }
  return 'crosshair';
});

const brushRingVisible = computed<boolean>(() => (tool.value === 'mosaic' || tool.value === 'eraser')
    && !!selection.value && cursorVisible.value);

// 圆环中心限制在选区内缩半径的范围，保证整个圆圈不会移出选中框
const brushRingStyle = computed<Record<string, string>>(() => {
  const rect = selection.value;
  if (!rect) {
    return EMPTY_STYLE;
  }
  const size = tool.value === 'eraser' ? ERASER_BRUSH_SCREEN : MOSAIC_BRUSH_SCREEN;
  const radius = size / 2;
  const scaleX = viewport.value.width / imageSize.value.width;
  const scaleY = viewport.value.height / imageSize.value.height;
  const left = rect.x * scaleX;
  const top = rect.y * scaleY;
  const right = (rect.x + rect.width) * scaleX;
  const bottom = (rect.y + rect.height) * scaleY;
  const minX = left + radius;
  const maxX = right - radius;
  const minY = top + radius;
  const maxY = bottom - radius;
  const centerX = maxX >= minX ? clamp(cursorPosition.value.x, minX, maxX) : (left + right) / 2;
  const centerY = maxY >= minY ? clamp(cursorPosition.value.y, minY, maxY) : (top + bottom) / 2;
  return {
    left: `${centerX - radius}px`,
    top: `${centerY - radius}px`,
    width: `${size}px`,
    height: `${size}px`
  };
});

let windowResizeHandler: (() => void) | null = null;

onMounted(async () => {
  windowResizeHandler = () => {
    viewport.value = {width: window.innerWidth, height: window.innerHeight};
  };
  window.addEventListener('resize', windowResizeHandler);
  window.addEventListener('keydown', handleKeydown);
  if (!hasTauri()) {
    return;
  }
  unlistenCapture = await tauri().event.listen<CapturedPayload>('screenshot-captured', event => {
    void receiveCapture(event.payload);
  });
  // 页面就绪后让 Rust 补发可能错过的截图事件
  await invokeTauri<void>('screenshot_overlay_ready');
});

onBeforeUnmount(() => {
  if (windowResizeHandler) {
    window.removeEventListener('resize', windowResizeHandler);
  }
  window.removeEventListener('keydown', handleKeydown);
  unlistenCapture?.();
  unlistenCapture = null;
});

/**
 * 拉取截图像素并初始化画布
 * @param payload 截图几何信息
 */
async function receiveCapture(payload: CapturedPayload): Promise<void> {
  try {
    const buffer = await invokeTauri<ArrayBuffer>('screenshot_fetch', {seq: payload.seq});
    const bytes = new Uint8ClampedArray(buffer);
    imageSize.value = {width: payload.width, height: payload.height};
    origin.value = {x: payload.originX, y: payload.originY};
    const baseCanvas = baseCanvasRef.value;
    const drawCanvas = drawCanvasRef.value;
    if (!baseCanvas || !drawCanvas) {
      return;
    }
    baseCanvas.width = payload.width;
    baseCanvas.height = payload.height;
    drawCanvas.width = payload.width;
    drawCanvas.height = payload.height;
    const context = baseCanvas.getContext('2d');
    if (!context) {
      return;
    }
    context.putImageData(new ImageData(bytes, payload.width, payload.height), 0, 0);
    resetState();
    await invokeTauri<void>('screenshot_show');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '截图加载失败');
    await invokeTauri<void>('screenshot_cancel').catch(() => undefined);
  }
}

/**
 * 重置选区与绘制历史
 */
function resetState(): void {
  // 每次新截图都不选中工具，让用户先框选并拖动调整选区
  tool.value = null;
  cursorVisible.value = false;
  cursorOverSelection.value = false;
  moveStart = null;
  moveOriginRect = null;
  selection.value = null;
  selecting.value = false;
  operations.value = [];
  redoOperations.value = [];
  textEditing.value = false;
  textValue.value = '';
  textPoint.value = null;
  drawing = false;
  selectStart = null;
  brushPoints = [];
  mosaicPoints = [];
  eraserPoints = [];
  renderOperations();
}

/**
 * 鼠标视口坐标换算为图像像素坐标
 * @param event 指针事件
 */
function pointOfEvent(event: PointerEvent): ImagePoint {
  const canvas = baseCanvasRef.value;
  const bounds = canvas?.getBoundingClientRect() ?? {x: 0, y: 0, width: viewport.value.width, height: viewport.value.height};
  return toImagePoint(event.clientX, event.clientY, bounds, imageSize.value);
}

/**
 * 点是否落在选区内
 * @param point 图像坐标
 * @param rect 选区
 */
function pointInRect(point: ImagePoint, rect: ImageRect): boolean {
  return point.x >= rect.x && point.x <= rect.x + rect.width
      && point.y >= rect.y && point.y <= rect.y + rect.height;
}

/**
 * 点是否落在当前选区内，涂抹类工具只作用于选区
 * @param point 图像坐标
 */
function isPointInSelection(point: ImagePoint): boolean {
  return !!selection.value && pointInRect(point, selection.value);
}

/**
 * 指针按下：选区外重新框选，选区内开始绘制
 * @param event 指针事件
 */
function handlePointerDown(event: PointerEvent): void {
  if (event.button !== 0) {
    return;
  }
  // 点击画布其他位置时提交正在输入的文字
  if (textEditing.value) {
    commitText();
  }
  const point = pointOfEvent(event);
  pointerId = event.pointerId;
  layerRef.value?.setPointerCapture(event.pointerId);
  if (!selection.value || !pointInRect(point, selection.value)) {
    selectStart = point;
    selecting.value = true;
    drawing = false;
    selection.value = {x: point.x, y: point.y, width: 0, height: 0};
    operations.value = [];
    redoOperations.value = [];
    renderOperations();
    return;
  }
  if (!tool.value) {
    moveStart = point;
    moveOriginRect = {...selection.value};
    return;
  }
  if (tool.value === 'text') {
    textPoint.value = point;
    textValue.value = '';
    textEditing.value = true;
    nextTick(() => textInputRef.value?.focus());
    return;
  }
  drawStart = point;
  drawing = true;
  if (tool.value === 'brush') {
    brushPoints = [point];
  }
  if (tool.value === 'mosaic') {
    mosaicPoints = [point];
    applyMosaicBrush(point);
  }
  if (tool.value === 'eraser') {
    eraserPoints = [point];
    eraseBrush(point);
  }
}

/**
 * 指针移动：更新选区或预览当前绘制
 * @param event 指针事件
 */
function handlePointerMove(event: PointerEvent): void {
  if (event.pointerId !== pointerId) {
    return;
  }
  const point = pointOfEvent(event);
  cursorPosition.value = {x: event.clientX, y: event.clientY};
  cursorOverSelection.value = !!selection.value && pointInRect(point, selection.value);
  if (selectStart && !drawing) {
    selection.value = normalizeSelection(selectStart, point);
    return;
  }
  if (moveStart && moveOriginRect) {
    const origin = moveOriginRect;
    const offsetX = point.x - moveStart.x;
    const offsetY = point.y - moveStart.y;
    selection.value = {
      x: clamp(origin.x + offsetX, 0, Math.max(0, imageSize.value.width - origin.width)),
      y: clamp(origin.y + offsetY, 0, Math.max(0, imageSize.value.height - origin.height)),
      width: origin.width,
      height: origin.height
    };
    return;
  }
  if (!drawing || !drawStart) {
    return;
  }
  if (tool.value === 'brush') {
    if (brushPoints.length >= POINT_LIMIT) {
      return;
    }
    const previous = brushPoints[brushPoints.length - 1];
    brushPoints.push(point);
    const context = drawCanvasRef.value?.getContext('2d');
    if (!context || !previous) {
      return;
    }
    context.strokeStyle = DRAW_COLOR;
    context.lineWidth = strokeWidth();
    context.lineCap = 'round';
    context.lineJoin = 'round';
    context.beginPath();
    context.moveTo(previous.x, previous.y);
    context.lineTo(point.x, point.y);
    context.stroke();
    return;
  }
  if (tool.value === 'rect') {
    renderOperations();
    drawRectPreview(normalizeSelection(drawStart, point));
    return;
  }
  if (tool.value === 'arrow') {
    renderOperations();
    drawArrowPreview(drawStart, point);
    return;
  }
  if (tool.value === 'mosaic') {
    if (mosaicPoints.length >= BRUSH_POINT_LIMIT) {
      return;
    }
    const previous = mosaicPoints[mosaicPoints.length - 1];
    mosaicPoints.push(point);
    if (previous) {
      applyMosaicPath(previous, point, mosaicBrushSize());
    } else {
      applyMosaicBrush(point);
    }
    return;
  }
  if (tool.value === 'eraser') {
    if (eraserPoints.length >= BRUSH_POINT_LIMIT) {
      return;
    }
    const previous = eraserPoints[eraserPoints.length - 1];
    eraserPoints.push(point);
    if (previous) {
      erasePath(previous, point, eraserBrushSize());
    } else {
      eraseBrush(point);
    }
  }
}

/**
 * 指针抬起：完成选区或提交绘制操作
 * @param event 指针事件
 */
function handlePointerUp(event: PointerEvent): void {
  if (event.pointerId !== pointerId) {
    return;
  }
  layerRef.value?.releasePointerCapture(event.pointerId);
  if (moveOriginRect) {
    moveOriginRect = null;
    moveStart = null;
    return;
  }
  if (selectStart && !drawing) {
    const rect = clampRect(selection.value ?? {x: 0, y: 0, width: 0, height: 0}, imageSize.value);
    selection.value = isValidSelection(rect) ? rect : null;
    selectStart = null;
    selecting.value = false;
    return;
  }
  if (!drawing || !drawStart) {
    return;
  }
  const point = pointOfEvent(event);
  drawing = false;
  if (tool.value === 'brush') {
    if (brushPoints.length > 1) {
      pushOperation({type: 'brush', points: brushPoints, color: DRAW_COLOR, width: strokeWidth()});
    }
    brushPoints = [];
  } else if (tool.value === 'rect') {
    pushOperation({
      type: 'rect',
      rect: normalizeSelection(drawStart, point),
      color: DRAW_COLOR,
      width: strokeWidth()
    });
  } else if (tool.value === 'arrow') {
    pushOperation({type: 'arrow', from: drawStart, to: point, color: DRAW_COLOR, width: strokeWidth()});
  } else if (tool.value === 'mosaic') {
    if (mosaicPoints.length > 0) {
      pushOperation({
        type: 'mosaic',
        points: mosaicPoints,
        brushSize: mosaicBrushSize(),
        blockSize: MOSAIC_BLOCK_SIZE
      });
    }
    mosaicPoints = [];
  } else if (tool.value === 'eraser') {
    if (eraserPoints.length > 0) {
      pushOperation({type: 'eraser', points: eraserPoints, brushSize: eraserBrushSize()});
    }
    eraserPoints = [];
  }
  drawStart = null;
  renderOperations();
}

/**
 * 追加操作并清空重做栈
 * @param operation 绘制操作
 */
function pushOperation(operation: DrawOperation): void {
  operations.value.push(operation);
  if (operations.value.length > OPERATION_LIMIT) {
    operations.value.shift();
  }
  redoOperations.value = [];
}

/**
 * 撤销最近一次操作
 */
function undo(): void {
  if (textEditing.value) {
    commitText();
  }
  const operation = operations.value.pop();
  if (!operation) {
    return;
  }
  redoOperations.value.push(operation);
  renderOperations();
}

/**
 * 重做最近撤销的操作
 */
function redo(): void {
  if (textEditing.value) {
    commitText();
  }
  const operation = redoOperations.value.pop();
  if (!operation) {
    return;
  }
  operations.value.push(operation);
  renderOperations();
}

/**
 * 画笔线宽，按图像与视口比例换算，保证观感一致
 */
function strokeWidth(): number {
  return Math.max(2, Math.round(3 * (imageSize.value.width / Math.max(viewport.value.width, 1))));
}

/**
 * 文字字号，按图像与视口比例换算，保证不同缩放下大小一致
 */
function textFontSize(): number {
  return Math.max(12, Math.round(24 * (imageSize.value.width / Math.max(viewport.value.width, 1))));
}

/**
 * 重放全部绘制操作
 */
function renderOperations(): void {
  const canvas = drawCanvasRef.value;
  const context = canvas?.getContext('2d');
  if (!canvas || !context) {
    return;
  }
  context.clearRect(0, 0, canvas.width, canvas.height);
  operations.value.forEach(operation => {
    if (operation.type === 'brush') {
      drawBrush(context, operation.points, operation.color, operation.width);
    } else if (operation.type === 'rect') {
      drawRectShape(context, operation.rect, operation.color, operation.width);
    } else if (operation.type === 'arrow') {
      drawArrow(context, operation.from, operation.to, operation.color, operation.width);
    } else if (operation.type === 'text') {
      drawText(context, operation.point, operation.text, operation.color, operation.fontSize);
    } else if (operation.type === 'eraser') {
      drawEraser(context, operation.points, operation.brushSize);
    } else if (operation.type === 'mosaic') {
      drawMosaic(context, operation.points, operation.brushSize, operation.blockSize);
    }
  });
}

/**
 * 绘制画笔笔划
 */
function drawBrush(context: CanvasRenderingContext2D, points: ImagePoint[], color: string, width: number): void {
  if (points.length < 2) {
    return;
  }
  context.strokeStyle = color;
  context.lineWidth = width;
  context.lineCap = 'round';
  context.lineJoin = 'round';
  context.beginPath();
  const first = points[0];
  if (!first) {
    return;
  }
  context.moveTo(first.x, first.y);
  points.slice(1).forEach(point => context.lineTo(point.x, point.y));
  context.stroke();
}

/**
 * 绘制矩形
 */
function drawRectShape(context: CanvasRenderingContext2D, rect: ImageRect, color: string, width: number): void {
  context.strokeStyle = color;
  context.lineWidth = width;
  context.strokeRect(rect.x, rect.y, rect.width, rect.height);
}

/**
 * 绘制箭头
 */
function drawArrow(context: CanvasRenderingContext2D, from: ImagePoint, to: ImagePoint, color: string, width: number): void {
  const angle = Math.atan2(to.y - from.y, to.x - from.x);
  const head = Math.max(10, width * 4);
  context.strokeStyle = color;
  context.lineWidth = width;
  context.lineCap = 'round';
  context.lineJoin = 'round';
  context.beginPath();
  context.moveTo(from.x, from.y);
  context.lineTo(to.x, to.y);
  context.stroke();
  context.beginPath();
  context.moveTo(to.x, to.y);
  context.lineTo(to.x - head * Math.cos(angle - Math.PI / 6), to.y - head * Math.sin(angle - Math.PI / 6));
  context.moveTo(to.x, to.y);
  context.lineTo(to.x - head * Math.cos(angle + Math.PI / 6), to.y - head * Math.sin(angle + Math.PI / 6));
  context.stroke();
}

/**
 * 绘制文字
 */
function drawText(context: CanvasRenderingContext2D, point: ImagePoint, text: string, color: string, fontSize: number): void {
  context.fillStyle = color;
  context.font = `${fontSize}px sans-serif`;
  context.textBaseline = 'top';
  context.fillText(text, point.x, point.y);
}

/**
 * 重放马赛克笔刷路径，沿相邻点插值涂抹
 */
function drawMosaic(
    context: CanvasRenderingContext2D,
    points: ImagePoint[],
    brushSize: number,
    blockSize: number
): void {
  const baseCanvas = baseCanvasRef.value;
  const first = points[0];
  if (!baseCanvas || !first) {
    return;
  }
  applyMosaicAt(context, baseCanvas, first, brushSize, blockSize);
  for (let index = 1; index < points.length; index++) {
    const previous = points[index - 1];
    const current = points[index];
    if (!previous || !current) {
      continue;
    }
    applyMosaicSegment(context, baseCanvas, previous, current, brushSize, blockSize);
  }
}

/**
 * 马赛克笔刷在图像上的实际边长，按屏幕视觉直径换算
 */
function mosaicBrushSize(): number {
  return Math.max(8, Math.round(MOSAIC_BRUSH_SCREEN * (imageSize.value.width / Math.max(viewport.value.width, 1))));
}

/**
 * 在当前位置实时涂抹一次马赛克
 * @param point 图像坐标
 */
function applyMosaicBrush(point: ImagePoint): void {
  const context = drawCanvasRef.value?.getContext('2d');
  const baseCanvas = baseCanvasRef.value;
  if (!context || !baseCanvas) {
    return;
  }
  applyMosaicAt(context, baseCanvas, point, mosaicBrushSize(), MOSAIC_BLOCK_SIZE);
}

/**
 * 沿相邻两点插值涂抹，保证快速拖动时笔迹连续
 * @param from 起点
 * @param to 终点
 * @param brushSize 笔刷边长
 */
function applyMosaicPath(from: ImagePoint, to: ImagePoint, brushSize: number): void {
  const context = drawCanvasRef.value?.getContext('2d');
  const baseCanvas = baseCanvasRef.value;
  if (!context || !baseCanvas) {
    return;
  }
  applyMosaicSegment(context, baseCanvas, from, to, brushSize, MOSAIC_BLOCK_SIZE);
}

/**
 * 按笔刷步长在两点之间连续涂抹
 * @param context 绘制上下文
 * @param baseCanvas 底图
 * @param from 起点
 * @param to 终点
 * @param brushSize 笔刷边长
 * @param blockSize 马赛克块大小
 */
function applyMosaicSegment(
    context: CanvasRenderingContext2D,
    baseCanvas: HTMLCanvasElement,
    from: ImagePoint,
    to: ImagePoint,
    brushSize: number,
    blockSize: number
): void {
  const step = Math.max(1, brushSize / 3);
  const distance = Math.hypot(to.x - from.x, to.y - from.y);
  const count = Math.max(1, Math.ceil(distance / step));
  for (let index = 1; index <= count; index++) {
    const ratio = index / count;
    applyMosaicAt(context, baseCanvas, {
      x: from.x + (to.x - from.x) * ratio,
      y: from.y + (to.y - from.y) * ratio
    }, brushSize, blockSize);
  }
}

/**
 * 以点为中心取底图缩小再放大，形成像素块
 * @param context 绘制上下文
 * @param baseCanvas 底图
 * @param point 中心点
 * @param brushSize 笔刷边长
 * @param blockSize 马赛克块大小
 */
function applyMosaicAt(
    context: CanvasRenderingContext2D,
    baseCanvas: HTMLCanvasElement,
    point: ImagePoint,
    brushSize: number,
    blockSize: number
): void {
  const rect = selection.value;
  if (!rect || !pointInRect(point, rect)) {
    return;
  }
  const size = Math.max(2, Math.round(brushSize));
  const x = Math.round(point.x - size / 2);
  const y = Math.round(point.y - size / 2);
  const small = document.createElement('canvas');
  small.width = Math.max(1, Math.ceil(size / blockSize));
  small.height = Math.max(1, Math.ceil(size / blockSize));
  const smallContext = small.getContext('2d');
  if (!smallContext) {
    return;
  }
  smallContext.imageSmoothingEnabled = false;
  smallContext.drawImage(baseCanvas, x, y, size, size, 0, 0, small.width, small.height);
  context.save();
  context.beginPath();
  context.rect(rect.x, rect.y, rect.width, rect.height);
  context.clip();
  context.imageSmoothingEnabled = false;
  context.drawImage(small, 0, 0, small.width, small.height, x, y, size, size);
  context.imageSmoothingEnabled = true;
  context.restore();
}

/**
 * 橡皮擦笔刷在图像上的实际边长，按屏幕视觉直径换算
 */
function eraserBrushSize(): number {
  return Math.max(10, Math.round(ERASER_BRUSH_SCREEN * (imageSize.value.width / Math.max(viewport.value.width, 1))));
}

/**
 * 重放橡皮擦笔刷路径
 * @param context 绘制上下文
 * @param points 路径点
 * @param brushSize 笔刷边长
 */
function drawEraser(context: CanvasRenderingContext2D, points: ImagePoint[], brushSize: number): void {
  const first = points[0];
  if (!first) {
    return;
  }
  eraseAt(context, first, brushSize);
  for (let index = 1; index < points.length; index++) {
    const previous = points[index - 1];
    const current = points[index];
    if (!previous || !current) {
      continue;
    }
    eraseSegment(context, previous, current, brushSize);
  }
}

/**
 * 在当前位置实时擦除一次
 * @param point 图像坐标
 */
function eraseBrush(point: ImagePoint): void {
  const context = drawCanvasRef.value?.getContext('2d');
  if (!context) {
    return;
  }
  eraseAt(context, point, eraserBrushSize());
}

/**
 * 沿相邻两点插值擦除，保证快速拖动时不断线
 * @param from 起点
 * @param to 终点
 * @param brushSize 笔刷边长
 */
function erasePath(from: ImagePoint, to: ImagePoint, brushSize: number): void {
  const context = drawCanvasRef.value?.getContext('2d');
  if (!context) {
    return;
  }
  eraseSegment(context, from, to, brushSize);
}

/**
 * 按笔刷步长在两点之间连续擦除
 * @param context 绘制上下文
 * @param from 起点
 * @param to 终点
 * @param brushSize 笔刷边长
 */
function eraseSegment(
    context: CanvasRenderingContext2D,
    from: ImagePoint,
    to: ImagePoint,
    brushSize: number
): void {
  const step = Math.max(1, brushSize / 3);
  const distance = Math.hypot(to.x - from.x, to.y - from.y);
  const count = Math.max(1, Math.ceil(distance / step));
  for (let index = 1; index <= count; index++) {
    const ratio = index / count;
    eraseAt(context, {
      x: from.x + (to.x - from.x) * ratio,
      y: from.y + (to.y - from.y) * ratio
    }, brushSize);
  }
}

/**
 * 擦除以点为中心的圆形区域，只作用于选区内
 * @param context 绘制上下文
 * @param point 中心点
 * @param brushSize 笔刷边长
 */
function eraseAt(context: CanvasRenderingContext2D, point: ImagePoint, brushSize: number): void {
  const rect = selection.value;
  if (!rect || !pointInRect(point, rect)) {
    return;
  }
  context.save();
  context.beginPath();
  context.rect(rect.x, rect.y, rect.width, rect.height);
  context.clip();
  context.globalCompositeOperation = 'destination-out';
  context.beginPath();
  context.arc(point.x, point.y, brushSize / 2, 0, Math.PI * 2);
  context.fill();
  context.restore();
}

/**
 * 矩形拖拽预览
 */
function drawRectPreview(rect: ImageRect): void {
  const context = drawCanvasRef.value?.getContext('2d');
  if (!context) {
    return;
  }
  drawRectShape(context, rect, DRAW_COLOR, strokeWidth());
}

/**
 * 箭头拖拽预览
 */
function drawArrowPreview(from: ImagePoint, to: ImagePoint): void {
  const context = drawCanvasRef.value?.getContext('2d');
  if (!context) {
    return;
  }
  drawArrow(context, from, to, DRAW_COLOR, strokeWidth());
}

/**
 * 切换绘制工具，输入文字未提交时先提交
 * @param nextTool 目标工具
 */
function selectTool(nextTool: DrawTool): void {
  if (textEditing.value) {
    commitText();
  }
  // 再次点击当前工具取消选中，回到拖动选区的默认状态
  tool.value = tool.value === nextTool ? null : nextTool;
}

/**
 * 输入法开始组合
 */
function handleCompositionStart(): void {
  composing = true;
}

/**
 * 输入法组合结束
 */
function handleCompositionEnd(): void {
  composing = false;
}

/**
 * 文字输入框回车提交，输入法选词时交给输入法
 * @param event 键盘事件
 */
function handleTextEnter(event: KeyboardEvent): void {
  if (event.isComposing || composing || event.keyCode === 229) {
    return;
  }
  event.preventDefault();
  // 阻止冒泡到全局快捷键，避免提交文字后又被当成复制截图
  event.stopPropagation();
  commitText();
}

/**
 * 文字输入框 Esc 取消，输入法组合时交给输入法
 * @param event 键盘事件
 */
function handleTextEscape(event: KeyboardEvent): void {
  if (event.isComposing || composing || event.keyCode === 229) {
    return;
  }
  event.preventDefault();
  event.stopPropagation();
  cancelText();
}

/**
 * 提交文字输入，颜色与字号固定
 */
function commitText(): void {
  if (!textEditing.value) {
    return;
  }
  const text = textValue.value.trim();
  const point = textPoint.value;
  textEditing.value = false;
  textPoint.value = null;
  if (!text || !point) {
    textValue.value = '';
    return;
  }
  pushOperation({type: 'text', point, text, color: DRAW_COLOR, fontSize: textFontSize()});
  textValue.value = '';
  renderOperations();
}

/**
 * 取消文字输入
 */
function cancelText(): void {
  textEditing.value = false;
  textPoint.value = null;
  textValue.value = '';
}

/**
 * 合成选区图像，返回 PNG base64
 */
function exportSelection(): string | null {
  if (!selection.value) {
    return null;
  }
  const rect = clampRect(selection.value, imageSize.value);
  if (!isValidSelection(rect)) {
    return null;
  }
  const baseCanvas = baseCanvasRef.value;
  const drawCanvas = drawCanvasRef.value;
  if (!baseCanvas || !drawCanvas) {
    return null;
  }
  const output = document.createElement('canvas');
  output.width = rect.width;
  output.height = rect.height;
  const context = output.getContext('2d');
  if (!context) {
    return null;
  }
  context.drawImage(baseCanvas, rect.x, rect.y, rect.width, rect.height, 0, 0, rect.width, rect.height);
  context.drawImage(drawCanvas, rect.x, rect.y, rect.width, rect.height, 0, 0, rect.width, rect.height);
  return output.toDataURL('image/png').split(',')[1] ?? null;
}

/**
 * 复制选区到剪贴板
 */
async function copyToClipboard(): Promise<void> {
  if (textEditing.value) {
    commitText();
  }
  const pngBase64 = exportSelection();
  if (!pngBase64) {
    ElMessage.warning('请先选择截图区域');
    return;
  }
  try {
    await invokeTauri<void>('screenshot_copy', {pngBase64});
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '复制失败');
  }
}

/**
 * 把选区创建为置顶贴图
 */
async function createPin(): Promise<void> {
  if (textEditing.value) {
    commitText();
  }
  const pngBase64 = exportSelection();
  if (!pngBase64 || !selection.value) {
    ElMessage.warning('请先选择截图区域');
    return;
  }
  const rect = clampRect(selection.value, imageSize.value);
  try {
    await invokeTauri<void>('screenshot_pin', {
      pngBase64,
      x: origin.value.x + rect.x,
      y: origin.value.y + rect.y,
      width: rect.width,
      height: rect.height
    });
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '贴图创建失败');
  }
}

/**
 * 取消截图并关闭覆盖层
 */
function cancel(): void {
  void invokeTauri<void>('screenshot_cancel').catch(() => undefined);
}

/**
 * 全局快捷键：撤销重做、复制、贴图与取消
 * @param event 键盘事件
 */
function handleKeydown(event: KeyboardEvent): void {
  // 输入法组合期间按键交给输入法处理，避免打断拼音输入
  if (event.isComposing || composing || event.keyCode === 229) {
    return;
  }
  if (event.key === 'Escape') {
    event.preventDefault();
    if (textEditing.value) {
      cancelText();
    } else {
      cancel();
    }
    return;
  }
  if (event.key === 'Enter') {
    if (textEditing.value) {
      return;
    }
    event.preventDefault();
    void copyToClipboard();
    return;
  }
  if (!event.ctrlKey) {
    return;
  }
  const key = event.key.toLowerCase();
  if (key === 't') {
    event.preventDefault();
    void createPin();
  } else if (key === 'z') {
    event.preventDefault();
    if (event.shiftKey) {
      redo();
    } else {
      undo();
    }
  }
}
</script>

<style scoped lang="scss">
.shot-overlay {
  position: fixed;
  inset: 0;
  overflow: hidden;
  background: $mask-opaque;
  cursor: crosshair;
  user-select: none;
}

.shot-overlay__base,
.shot-overlay__draw {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.shot-overlay__draw {
  pointer-events: none;
}

.shot-overlay__mask {
  position: absolute;
  inset: 0;
  background: rgba($mask-opaque, 0.35);
  pointer-events: none;
}

// 大范围投影充当选区外遮罩，避免四个方向的遮罩块在导出时被误捕获
.shot-overlay__selection {
  position: absolute;
  border: 1px solid $color-text-white;
  box-shadow: 0 0 0 100vmax rgba($mask-opaque, 0.45);
  pointer-events: none;
}

.shot-overlay__size {
  position: absolute;
  top: -24px;
  left: 0;
  padding: 1px 6px;
  border-radius: $border-radius-sm;
  background: rgba($mask-opaque, 0.7);
  color: $color-text-white;
  font-size: 12px;
  white-space: nowrap;
}

.shot-overlay__layer {
  position: absolute;
  inset: 0;
  cursor: crosshair;
}

.shot-overlay__brush-ring {
  position: absolute;
  z-index: 6;
  border: 1px solid rgba($color-text-white, 0.9);
  border-radius: 50%;
  box-shadow: 0 0 0 1px rgba($mask-opaque, 0.55);
  pointer-events: none;
}

.shot-overlay__text-input {
  position: absolute;
  z-index: 20;
  min-width: 160px;
  min-height: 32px;
  padding: 2px 6px;
  border: 1px dashed $color-text-white;
  border-radius: $border-radius-sm;
  outline: none;
  background: rgba($mask-opaque, 0.35);
  color: $color-text-white;
  resize: none;
  user-select: text;
}

.shot-overlay__hint {
  position: absolute;
  bottom: 24px;
  left: 50%;
  padding: 6px 14px;
  border-radius: $border-radius-md;
  background: rgba($mask-opaque, 0.6);
  color: $color-text-white;
  font-size: 13px;
  transform: translateX(-50%);
  pointer-events: none;
}


.shot-toolbar {
  position: absolute;
  z-index: 10;
  display: flex;
  align-items: center;
  gap: 4px;
  height: 44px;
  padding: 0 8px;
  border-radius: $border-radius-md;
  background: rgba($mask-opaque, 0.78);
  box-shadow: 0 6px 20px rgba($mask-opaque, 0.35);
}

.shot-toolbar__btn {
  display: flex;
  align-items: center;
  gap: 4px;
  height: 32px;
  padding: 0 8px;
  border: none;
  border-radius: $border-radius-sm;
  background: transparent;
  color: $color-text-white;
  font-size: 13px;
  cursor: pointer;
  opacity: 0.85;
  transition: background-color 0.16s ease, opacity 0.16s ease;

  &:hover {
    background: rgba($color-text-white, 0.14);
    opacity: 1;
  }

  &:disabled {
    cursor: default;
    opacity: 0.35;
  }

  &.is-active {
    background: $color-primary;
    opacity: 1;
  }

  &--accent {
    background: $color-primary;
    opacity: 1;
  }
}

.shot-toolbar__divider {
  width: 1px;
  height: 18px;
  margin: 0 4px;
  background: rgba($color-text-white, 0.24);
}
</style>