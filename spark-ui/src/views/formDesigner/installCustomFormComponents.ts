/**
 * 表单设计器组件注册：按组件自身声明的名称注册画布组件与设置面板组件
 */
import type { App, Component } from 'vue';

const widgetModules = import.meta.glob<{ default: Component }>('./formWidget/basicWidget/*.vue', { eager: true })
const settingModules = import.meta.glob<{ default: Component }>('./settingPanel/basicWidget/*.vue', { eager: true })

/**
 * 按组件声明的名称注册表单设计器基础组件及设置组件
 * @param app Vue应用实例
 */
export function installCustomFormComponents(app: App): void {
    const modules = [widgetModules, settingModules]
    modules.forEach(moduleGroup => {
        Object.values(moduleGroup).forEach(module => {
            const component = module.default
            // 全局注册名取组件 defineOptions 声明的 name，与画布 custom-{type} 拼名约定一致
            app.component((component as { name: string }).name, component)
        })
    })
}
