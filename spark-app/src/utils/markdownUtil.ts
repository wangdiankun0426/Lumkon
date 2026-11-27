/**
 * Markdown 渲染工具，marked + highlight.js 代码高亮
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { Marked } from 'marked'
import type { LanguageFn } from 'highlight.js'
import hljs from 'highlight.js/lib/core'

import javascript from 'highlight.js/lib/languages/javascript'
import typescript from 'highlight.js/lib/languages/typescript'
import xml from 'highlight.js/lib/languages/xml'
import css from 'highlight.js/lib/languages/css'
import python from 'highlight.js/lib/languages/python'
import java from 'highlight.js/lib/languages/java'
import json from 'highlight.js/lib/languages/json'
import sql from 'highlight.js/lib/languages/sql'
import bash from 'highlight.js/lib/languages/bash'
import plaintext from 'highlight.js/lib/languages/plaintext'

const languages: Record<string, LanguageFn> = {
  javascript,
  js: javascript,
  typescript,
  ts: typescript,
  html: xml,
  xml,
  css,
  python,
  py: python,
  java,
  json,
  sql,
  bash,
  sh: bash,
  shell: bash,
  plaintext
}

Object.keys(languages).forEach((name) => {
  const defineLanguage = languages[name]
  if (defineLanguage) {
    hljs.registerLanguage(name, defineLanguage)
  }
})

// headerIds/mangle/highlight 为历史版本配置项，marked 现版本已忽略，保留以维持渲染行为不变
const markedOptions = {
  gfm: true,
  breaks: true,
  headerIds: false,
  mangle: false,
  highlight(code: string, lang: string | undefined): string {
    try {
      if (lang && hljs.getLanguage(lang)) {
        return hljs.highlight(code, { language: lang }).value
      }
      return hljs.highlightAuto(code).value
    } catch (e) {
      return code
    }
  }
}

const marked = new Marked(markedOptions)

/**
 * 将 Markdown 渲染为带代码高亮的 HTML
 * @param content Markdown 文本
 * @returns 渲染后的 HTML
 */
export function renderMarkdown(content: string | null | undefined): string {
  if (!content) return ''
  return marked.parse(String(content)) as string
}

/**
 * up-parse(mp-html) 的标签默认样式，通过 tag-style 内联到节点上
 * 小程序端 rich-text 节点不认外部样式，只能用内联样式；
 * 配色对深底用户气泡与普通底智能体气泡都要可读，故按皮肤给两套值
 * @param isDark 是否暗色皮肤
 * @returns 标签内联样式表
 */
export function getMdTagStyle(isDark: boolean): Record<string, string> {
  const codeBg = isDark ? '#0b1220' : '#f6f8fa';
  const codeColor = isDark ? '#e5edf7' : '#24292e';
  const inlineCodeBg = isDark ? 'rgba(148, 166, 192, 0.2)' : 'rgba(128,128,128,0.15)';
  return {
    p: 'margin:0 0 8px;',
    h1: 'font-size:19px;font-weight:600;margin:12px 0 8px;',
    h2: 'font-size:17px;font-weight:600;margin:12px 0 8px;',
    h3: 'font-size:16px;font-weight:600;margin:12px 0 8px;',
    h4: 'font-size:15px;font-weight:600;margin:12px 0 8px;',
    h5: 'font-size:14px;font-weight:600;margin:12px 0 8px;',
    h6: 'font-size:14px;font-weight:600;margin:12px 0 8px;',
    ul: 'padding-left:20px;margin:8px 0;',
    ol: 'padding-left:20px;margin:8px 0;',
    li: 'margin:4px 0;',
    pre: `background-color:${codeBg};color:${codeColor};padding:10px;border-radius:6px;margin:8px 0;font-family:Consolas,Monaco,monospace;font-size:13px;white-space:pre-wrap;word-break:break-all;`,
    code: `background-color:${inlineCodeBg};font-family:Consolas,Monaco,monospace;font-size:13px;padding:1px 4px;border-radius:3px;`,
    a: 'color:inherit;text-decoration:underline;',
    blockquote: 'border-left:3px solid rgba(128,128,128,0.4);padding-left:10px;margin:8px 0;color:inherit;',
    table: 'width:100%;border-collapse:collapse;margin:8px 0;',
    th: 'border:1px solid rgba(128,128,128,0.35);padding:6px;text-align:left;font-weight:600;',
    td: 'border:1px solid rgba(128,128,128,0.35);padding:6px;text-align:left;',
    hr: 'border-top:1px solid rgba(128,128,128,0.35);margin:12px 0;',
    img: 'max-width:100%;'
  }
}
