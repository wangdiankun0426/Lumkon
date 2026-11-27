import test from 'node:test'
import assert from 'node:assert/strict'
import {
    buildVarGroups,
    buildNodeFieldOptions,
} from '../src/views/workflowDesigner/var/flowVariables.js'

// 需求文本组恒在最前且只有form壳，绑定表单时表单值与显示值分组顺序不受影响
test('buildVarGroups keeps input group first without formTxt variant', () => {
    const node = { id: 'n_1', type: 'llmTask', name: '模型', config: {} }
    const formFields = [{ label: '申请理由', code: 'reason' }]
    const groups = buildVarGroups(node, [], formFields)
    assert.equal(groups[0].title, '需求文本')
    assert.deepEqual(groups[0].items, [{ label: '需求文本', value: '#{form:input}#' }])
    assert.equal(groups[1].title, '表单值')
    assert.equal(groups[2].title, '表单显示值')
    const hasInputTxt = groups.some(g => g.items.some(i => i.value === '#{formTxt:input}#'))
    assert.equal(hasInputTxt, false)
})

// 未绑定表单时需求文本组仍然出现，供无表单工作流引用 #{form:input}#
test('buildVarGroups includes input group without form fields', () => {
    const node = { id: 'n_1', type: 'llmTask', name: '模型', config: {} }
    const groups = buildVarGroups(node, [], [])
    assert.equal(groups.length, 1)
    assert.equal(groups[0].title, '需求文本')
})

// 未选中节点时返回空数组，需求文本组不例外
test('buildVarGroups returns empty when node missing', () => {
    const groups = buildVarGroups(null, [], [])
    assert.deepEqual(groups, [])
})

// 节点数据选项不受需求文本影响，扁平键中不出现 input
test('buildNodeFieldOptions excludes input key', () => {
    const nodes = [
        {
            id: 'n_2',
            type: 'llmTask',
            name: '模型输出',
            config: { outputKey: 'text' },
        },
    ]
    const groups = buildNodeFieldOptions(nodes)
    const values = groups.flatMap(g => g.options.map(o => o.value))
    assert.equal(values.includes('input'), false)
})
