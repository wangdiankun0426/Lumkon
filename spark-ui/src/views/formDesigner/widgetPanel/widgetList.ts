/**
 * 基础组件配置
 * 各组件 config 的 events 为事件配置：events[eventName] 存动作规则列表，随 form_json 持久化
 */
import type { WidgetConfig } from '../formSchema';

/**
 * 基础组件类型清单字面量，与 formSchema 校验白名单保持一致
 */
const basicWidgetTypes = ['input', 'textarea', 'radio', 'select', 'number', 'date'] as const;

/**
 * 系统组件类型清单字面量，与 formSchema 校验白名单保持一致
 */
const sysWidgetTypes = ['select-user', 'select-dept', 'select-role', 'select-knowledge', 'select-graph', 'upload-attachment'] as const;

/**
 * 基础组件类型
 */
export type BasicWidgetType = typeof basicWidgetTypes[number];

/**
 * 系统组件类型
 */
export type SysWidgetType = typeof sysWidgetTypes[number];

/**
 * 设计器全部组件类型
 */
export type DesignerWidgetType = BasicWidgetType | SysWidgetType;

/**
 * 组件类型到配置形状的映射；各类型配置目前共用 formSchema 的 WidgetConfig，
 * 需要按类型收窄值域（如选项、数值边界）时在此扩展，避免另建平行接口
 */
export type WidgetConfigMap = {
    [K in DesignerWidgetType]: WidgetConfig;
};

/**
 * 组件库中的一个组件模板，添加时深拷贝后落画布
 */
export interface WidgetTemplate<TType extends DesignerWidgetType = DesignerWidgetType> {
    /**
     * 组件类型
     */
    type: TType;

    /**
     * 展示名称
     */
    name: string;

    /**
     * 默认配置
     */
    config: WidgetConfigMap[TType];
}

export const basicWidgetList: WidgetTemplate<BasicWidgetType>[] = [
    {
        type: 'input',
        name: '单行文本',
        config: {
            code: '',
            label: '单行文本',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请输入',
            readonly: false,
            disabled: false,
            hidden: false,
            events: {},
        },
    },
    {
        type: 'textarea',
        name: '多行文本',
        config: {
            code: '',
            label: '多行文本',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请输入',
            readonly: false,
            disabled: false,
            hidden: false,
            events: {},
        },
    },
    {
        type: 'radio',
        name: '单选框',
        config: {
            code: '',
            label: '单选框',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            disabled: false,
            hidden: false,
            options: [
                { value: '1', label: '选项 1' },
                { value: '2', label: '选项 2' },
            ],
            events: {},
        },
    },
    {
        type: 'select',
        name: '下拉选择',
        config: {
            code: '',
            label: '下拉选择',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择',
            disabled: false,
            hidden: false,
            options: [
                { value: '1', label: '选项 1' },
                { value: '2', label: '选项 2' },
            ],
            events: {},
        },
    },
    {
        type: 'number',
        name: '计数器',
        config: {
            code: '',
            label: '计数器',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            min: 0,
            max: 100,
            step: 1,
            disabled: false,
            hidden: false,
            events: {},
        },
    },
    {
        type: 'date',
        name: '日期',
        config: {
            code: '',
            label: '日期',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择日期',
            dateType: 'date',
            readonly: false,
            disabled: false,
            hidden: false,
            events: {},
        },
    },
]

export const sysWidgetList: WidgetTemplate<SysWidgetType>[] = [
    {
        type: 'select-user',
        name: '选择用户',
        config: {
            code: '',
            label: '选择用户',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择用户',
            disabled: false,
            hidden: false,
            multiple: false,
            events: {},
        },
    },
    {
        type: 'select-dept',
        name: '选择部门',
        config: {
            code: '',
            label: '选择部门',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择部门',
            disabled: false,
            hidden: false,
            multiple: false,
            events: {},
        },
    },
    {
        type: 'select-role',
        name: '选择角色',
        config: {
            code: '',
            label: '选择角色',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择角色',
            disabled: false,
            hidden: false,
            multiple: false,
            events: {},
        },
    },
    {
        type: 'select-knowledge',
        name: '选择知识库',
        config: {
            code: '',
            label: '选择知识库',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择知识库',
            disabled: false,
            hidden: false,
            multiple: false,
            events: {},
        },
    },
    {
        type: 'select-graph',
        name: '选择知识图谱',
        config: {
            code: '',
            label: '选择知识图谱',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            placeholder: '请选择知识图谱',
            disabled: false,
            hidden: false,
            multiple: false,
            events: {},
        },
    },
    {
        type: 'upload-attachment',
        name: '上传附件',
        config: {
            code: '',
            label: '上传附件',
            required: false,
            width: 12,
            value: null,
            showValue: null,
            disabled: false,
            hidden: false,
            multiple: false,
            downloadable: true,
            events: {},
        }
    }
]
