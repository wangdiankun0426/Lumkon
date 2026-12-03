import type { OnlyOfficeConfig } from '@/api/dms/onlyoffice';

/**
 * ONLYOFFICE 编辑器实例
 */
export interface OnlyOfficeDocEditor {
    /**
     * 销毁编辑器实例
     */
    destroyEditor: () => void;
}

interface DocsApiWindow {
    /**
     * ONLYOFFICE 全局挂载对象，api.js 加载后存在
     */
    DocsAPI?: {
        /**
         * 编辑器构造器
         */
        DocEditor: new (el: string, config: OnlyOfficeConfig) => OnlyOfficeDocEditor;
    };
}

let onlyOfficeApiPromise: Promise<void> | null = null;

/**
 * 加载 ONLYOFFICE api.js，重复调用复用同一加载任务
 * @param serverUrl 文档服务器地址
 * @returns 加载完成的 promise
 */
export function loadOnlyOfficeApi(serverUrl: string | undefined): Promise<void> {
    const docsWindow = window as unknown as DocsApiWindow;
    if (docsWindow.DocsAPI) {
        return Promise.resolve();
    }
    if (onlyOfficeApiPromise) {
        return onlyOfficeApiPromise;
    }
    if (!serverUrl) {
        return Promise.reject(new Error('onlyoffice server url missing'));
    }
    const promise = new Promise<void>((resolve, reject) => {
        const script = document.createElement('script');
        script.src = `${serverUrl}/web-apps/apps/api/documents/api.js`;
        script.onload = () => resolve();
        script.onerror = () => reject(new Error('onlyoffice api.js load failed'));
        document.head.appendChild(script);
    });
    onlyOfficeApiPromise = promise;
    // 加载失败后清空缓存，允许后续页面重新加载
    promise.catch(() => {
        onlyOfficeApiPromise = null;
    });
    return promise;
}

/**
 * 创建 ONLYOFFICE 编辑器
 * @param containerId 容器元素id
 * @param config 编辑器配置
 * @returns 编辑器实例
 */
export function createOnlyOfficeEditor(containerId: string, config: OnlyOfficeConfig): OnlyOfficeDocEditor {
    const docsWindow = window as unknown as DocsApiWindow;
    if (!docsWindow.DocsAPI) {
        throw new Error('onlyoffice DocsAPI unavailable');
    }
    const editorConfig = { ...config };
    delete editorConfig.serverUrl;
    return new docsWindow.DocsAPI.DocEditor(containerId, editorConfig);
}

/**
 * 销毁 ONLYOFFICE 编辑器
 * @param editor 编辑器实例
 */
export function destroyOnlyOfficeEditor(editor: OnlyOfficeDocEditor | null): void {
    if (editor) {
        editor.destroyEditor();
    }
}