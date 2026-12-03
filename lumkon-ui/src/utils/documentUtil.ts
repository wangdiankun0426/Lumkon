// 文件类型常量（word/excel/pdf…），区别于文档分类目录树
export const FILE_TYPE = {
  WORD: 'word',
  EXCEL: 'excel',
  PDF: 'pdf',
  PPT: 'ppt',
  TXT: 'txt',
  MARKDOWN: 'markdown',
  IMAGE: 'image',
  VIDEO: 'video',
  AUDIO: 'audio'
};

// 文件后缀 -> 文件类型 映射
export const EXT_FILE_TYPE_MAP: Record<string, string> = {
  doc: FILE_TYPE.WORD, docx: FILE_TYPE.WORD, docm: FILE_TYPE.WORD,
  dot: FILE_TYPE.WORD, dotx: FILE_TYPE.WORD, dotm: FILE_TYPE.WORD,
  odt: FILE_TYPE.WORD, ott: FILE_TYPE.WORD, rtf: FILE_TYPE.WORD,
  html: FILE_TYPE.WORD, htm: FILE_TYPE.WORD, epub: FILE_TYPE.WORD,
  fb2: FILE_TYPE.WORD, docxf: FILE_TYPE.WORD, oform: FILE_TYPE.WORD,
  xls: FILE_TYPE.EXCEL, xlsx: FILE_TYPE.EXCEL, xlsm: FILE_TYPE.EXCEL,
  xlsb: FILE_TYPE.EXCEL, xlt: FILE_TYPE.EXCEL, xltx: FILE_TYPE.EXCEL,
  xltm: FILE_TYPE.EXCEL, ods: FILE_TYPE.EXCEL, ots: FILE_TYPE.EXCEL,
  csv: FILE_TYPE.EXCEL,
  pdf: FILE_TYPE.PDF, ofd: FILE_TYPE.PDF,
  ppt: FILE_TYPE.PPT, pptx: FILE_TYPE.PPT, pptm: FILE_TYPE.PPT,
  pps: FILE_TYPE.PPT, ppsx: FILE_TYPE.PPT, ppsm: FILE_TYPE.PPT,
  pot: FILE_TYPE.PPT, potx: FILE_TYPE.PPT, potm: FILE_TYPE.PPT,
  odp: FILE_TYPE.PPT, otp: FILE_TYPE.PPT,
  txt: FILE_TYPE.TXT, log: FILE_TYPE.TXT,
  json: FILE_TYPE.TXT, xml: FILE_TYPE.TXT,
  yaml: FILE_TYPE.TXT, yml: FILE_TYPE.TXT, sql: FILE_TYPE.TXT,
  properties: FILE_TYPE.TXT, conf: FILE_TYPE.TXT, ini: FILE_TYPE.TXT,
  toml: FILE_TYPE.TXT,
  md: FILE_TYPE.MARKDOWN, markdown: FILE_TYPE.MARKDOWN,
  jpg: FILE_TYPE.IMAGE, jpeg: FILE_TYPE.IMAGE,
  png: FILE_TYPE.IMAGE, gif: FILE_TYPE.IMAGE,
  bmp: FILE_TYPE.IMAGE, webp: FILE_TYPE.IMAGE,
  svg: FILE_TYPE.IMAGE, ico: FILE_TYPE.IMAGE,
  mp4: FILE_TYPE.VIDEO, webm: FILE_TYPE.VIDEO,
  mov: FILE_TYPE.VIDEO, avi: FILE_TYPE.VIDEO,
  mkv: FILE_TYPE.VIDEO, m4v: FILE_TYPE.VIDEO,
  mp3: FILE_TYPE.AUDIO, wav: FILE_TYPE.AUDIO,
  ogg: FILE_TYPE.AUDIO, aac: FILE_TYPE.AUDIO,
  m4a: FILE_TYPE.AUDIO, flac: FILE_TYPE.AUDIO
};

// 支持 ONLYOFFICE 在线编辑的后缀，与后端 OfficeFormatEnum 可编辑集合保持一致
const OFFICE_EDITABLE_EXTS: ReadonlySet<string> = new Set([
  'docx', 'docm', 'dotx', 'dotm', 'doc', 'dot', 'odt', 'ott', 'rtf', 'txt', 'html', 'htm',
  'xlsx', 'xlsm', 'xlsb', 'xltx', 'xltm', 'xls', 'xlt', 'ods', 'ots', 'csv',
  'pptx', 'pptm', 'ppsx', 'ppsm', 'potx', 'potm', 'ppt', 'pps', 'pot', 'odp', 'otp',
  'pdf'
]);

/**
 * 归一化文件后缀，统一小写并去掉前导点
 * @param ext 文件后缀
 * @returns 归一化后的后缀
 */
function normalizeExt(ext: string | null | undefined): string {
  if (!ext) return '';
  return String(ext).toLowerCase().replace(/^\./, '');
}

/**
 * 根据后缀获取文档类别
 * 兼容大小写与带点前缀，如 .jpg / JPG / jpg 均生效
 * @param ext 文件后缀
 * @returns 文件类型名，未命中返回空串
 */
export function getFileType(ext: string | null | undefined): string {
  const normalized = normalizeExt(ext);
  if (!normalized) return '';
  return EXT_FILE_TYPE_MAP[normalized] || '';
}

/**
 * 判断后缀是否支持 ONLYOFFICE 在线编辑
 * @param ext 文件后缀
 * @returns 支持返回 true
 */
export function isOfficeEditable(ext: string | null | undefined): boolean {
  return OFFICE_EDITABLE_EXTS.has(normalizeExt(ext));
}

/**
 * 判断后缀是否可由 ONLYOFFICE 在线预览
 * @param ext 文件后缀
 * @returns 支持返回 true
 */
export function isOfficePreviewable(ext: string | null | undefined): boolean {
  const category = getFileType(ext);
  return category === FILE_TYPE.WORD || category === FILE_TYPE.EXCEL
      || category === FILE_TYPE.PPT || category === FILE_TYPE.PDF;
}

/**
 * 格式化文件大小为可读字符串
 * @param bytes 字节数
 * @returns 形如 1.25 MB 的大小串
 */
export function formatFileSize(bytes: number | undefined | null): string {
  if (!bytes || bytes <= 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + (sizes[i] ?? '')
}