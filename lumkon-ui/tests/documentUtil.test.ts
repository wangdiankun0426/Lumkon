import test from 'node:test'
import assert from 'node:assert/strict'
import { getFileType, isOfficeEditable, isOfficePreviewable, FILE_TYPE } from '../src/utils/documentUtil.ts'

/**
 * 文件后缀映射与 ONLYOFFICE 能力判断
 */

test('CSV 归入表格类型并支持在线编辑', () => {
  assert.equal(getFileType('csv'), FILE_TYPE.EXCEL)
  assert.equal(isOfficeEditable('csv'), true)
})

test('新增 Office 后缀映射到正确类型', () => {
  assert.equal(getFileType('.DOCM'), FILE_TYPE.WORD)
  assert.equal(getFileType('XLSB'), FILE_TYPE.EXCEL)
  assert.equal(getFileType('odp'), FILE_TYPE.PPT)
  assert.equal(getFileType('ofd'), FILE_TYPE.PDF)
})

test('仅预览格式不进入可编辑集合', () => {
  assert.equal(isOfficeEditable('epub'), false)
  assert.equal(isOfficeEditable('fb2'), false)
  assert.equal(isOfficeEditable('ofd'), false)
  assert.equal(isOfficeEditable('docxf'), false)
  assert.equal(isOfficeEditable('oform'), false)
})

test('可编辑集合覆盖旧格式与 PDF', () => {
  assert.equal(isOfficeEditable('doc'), true)
  assert.equal(isOfficeEditable('xls'), true)
  assert.equal(isOfficeEditable('ppt'), true)
  assert.equal(isOfficeEditable('pdf'), true)
  assert.equal(isOfficeEditable('rtf'), true)
  assert.equal(isOfficeEditable('ods'), true)
})

test('文本与未知格式不进入可编辑集合', () => {
  assert.equal(isOfficeEditable('md'), false)
  assert.equal(isOfficeEditable('exe'), false)
  assert.equal(isOfficeEditable(undefined), false)
})

test('Office 预览能力覆盖仅预览格式', () => {
  assert.equal(isOfficePreviewable('docx'), true)
  assert.equal(isOfficePreviewable('csv'), true)
  assert.equal(isOfficePreviewable('pdf'), true)
  assert.equal(isOfficePreviewable('epub'), true)
  assert.equal(isOfficePreviewable('ofd'), true)
  assert.equal(isOfficePreviewable('md'), false)
  assert.equal(isOfficePreviewable('png'), false)
})