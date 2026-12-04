import test from 'node:test'
import assert from 'node:assert/strict'
import {clampRect, isValidSelection, normalizeSelection, toImagePoint} from '../src/utils/screenshotUtil.ts'

/**
 * 截图坐标换算与选区裁剪
 */

test('鼠标坐标按显示比例换算为图像像素', () => {
  const point = toImagePoint(600, 400, {x: 100, y: 50, width: 1920, height: 1080}, {width: 3840, height: 2160})
  assert.deepEqual(point, {x: 1000, y: 700})
})

test('鼠标坐标超出图像显示区域时被裁剪到边界', () => {
  const point = toImagePoint(0, 9999, {x: 100, y: 50, width: 1920, height: 1080}, {width: 3840, height: 2160})
  assert.deepEqual(point, {x: 0, y: 2160})
})

test('反向拖拽得到非负选区', () => {
  const rect = normalizeSelection({x: 300, y: 500}, {x: 100, y: 200})
  assert.deepEqual(rect, {x: 100, y: 200, width: 200, height: 300})
})

test('选区超出图像范围时裁剪并取整', () => {
  const rect = clampRect({x: -10.4, y: 20.6, width: 200, height: 200}, {width: 150, height: 180})
  assert.deepEqual(rect, {x: 0, y: 21, width: 150, height: 159})
})

test('空选区不可导出', () => {
  assert.equal(isValidSelection({x: 0, y: 0, width: 0, height: 10}), false)
  assert.equal(isValidSelection({x: 0, y: 0, width: 1, height: 1}), true)
})