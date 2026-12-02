import test from 'node:test'
import assert from 'node:assert/strict'
import { validateFlowDag } from '../src/views/flowDesigner/utils/flowValidate.ts'

/**
 * 构造顺序流程节点
 * @param ids 节点 id 列表
 * @returns 节点集合
 */
function buildNodes(ids: string[]) {
  return ids.map((id, index) => ({
    id,
    type: index === 0 ? 'startEvent' : index === ids.length - 1 ? 'endEvent' : 'task',
    name: id,
  }))
}

test('顺序流程不应误报环路', () => {
  const nodes = buildNodes(['start', 'task', 'end'])
  const sequences = [
    { id: 'seq1', sourceRef: 'start', targetRef: 'task' },
    { id: 'seq2', sourceRef: 'task', targetRef: 'end' },
  ]
  const result = validateFlowDag(nodes, sequences)
  assert.equal(result.issues.includes('流程存在环路，无法按顺序执行'), false)
  assert.equal(result.errors.length, 0)
})

test('真实环路仍应提示', () => {
  const nodes = buildNodes(['start', 'a', 'b', 'end'])
  const sequences = [
    { id: 'seq1', sourceRef: 'start', targetRef: 'a' },
    { id: 'seq2', sourceRef: 'a', targetRef: 'b' },
    { id: 'seq3', sourceRef: 'b', targetRef: 'a' },
    { id: 'seq4', sourceRef: 'b', targetRef: 'end' },
  ]
  const result = validateFlowDag(nodes, sequences)
  assert.equal(result.issues.includes('流程存在环路，无法按顺序执行'), true)
})