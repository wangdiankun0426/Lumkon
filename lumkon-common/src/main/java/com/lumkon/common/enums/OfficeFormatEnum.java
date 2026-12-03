package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * ONLYOFFICE 支持的文件格式
 */
public enum OfficeFormatEnum {
    DOCX("docx", "word", "docx", true),
    DOCM("docm", "word", "docm", true),
    DOTX("dotx", "word", "dotx", true),
    DOTM("dotm", "word", "dotm", true),
    DOC("doc", "word", "docx", true),
    DOT("dot", "word", "dotx", true),
    ODT("odt", "word", "odt", true),
    OTT("ott", "word", "ott", true),
    RTF("rtf", "word", "rtf", true),
    TXT("txt", "word", "txt", true),
    HTML("html", "word", "html", true),
    HTM("htm", "word", "htm", true),
    EPUB("epub", "word", "epub", false),
    FB2("fb2", "word", "fb2", false),
    XLSX("xlsx", "cell", "xlsx", true),
    XLSM("xlsm", "cell", "xlsm", true),
    XLSB("xlsb", "cell", "xlsb", true),
    XLTX("xltx", "cell", "xltx", true),
    XLTM("xltm", "cell", "xltm", true),
    XLS("xls", "cell", "xlsx", true),
    XLT("xlt", "cell", "xltx", true),
    ODS("ods", "cell", "ods", true),
    OTS("ots", "cell", "ots", true),
    CSV("csv", "cell", "csv", true),
    PPTX("pptx", "slide", "pptx", true),
    PPTM("pptm", "slide", "pptm", true),
    PPSX("ppsx", "slide", "ppsx", true),
    PPSM("ppsm", "slide", "ppsm", true),
    POTX("potx", "slide", "potx", true),
    POTM("potm", "slide", "potm", true),
    PPT("ppt", "slide", "pptx", true),
    PPS("pps", "slide", "ppsx", true),
    POT("pot", "slide", "potx", true),
    ODP("odp", "slide", "odp", true),
    OTP("otp", "slide", "otp", true),
    PDF("pdf", "pdf", "pdf", true),
    OFD("ofd", "pdf", "ofd", false),
    DOCXF("docxf", "word", "oform", false),
    OFORM("oform", "word", "oform", false),
    ;

    private final String ext;
    private final String documentType;
    private final String saveExt;
    private final boolean editable;

    OfficeFormatEnum(String ext, String documentType, String saveExt, boolean editable) {
        this.ext = ext;
        this.documentType = documentType;
        this.saveExt = saveExt;
        this.editable = editable;
    }

    public String getExt() {
        return ext;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getSaveExt() {
        return saveExt;
    }

    public boolean isEditable() {
        return editable;
    }

    /**
     * 按扩展名查询格式
     * @param ext 扩展名
     * @return 格式，未命中返回null
     */
    public static OfficeFormatEnum indexOf(String ext) {
        if (ext == null || ext.isBlank()) {
            return null;
        }
        String normalized = ext.trim().toLowerCase();
        if (normalized.startsWith(".")) {
            normalized = normalized.substring(1);
        }
        for (OfficeFormatEnum item : values()) {
            if (item.ext.equals(normalized)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 判断扩展名变化是否为允许的旧格式升级
     * @param oldExt 原扩展名
     * @param newExt 新扩展名
     * @return 允许升级返回true
     */
    public static boolean isUpgrade(String oldExt, String newExt) {
        OfficeFormatEnum oldFormat = indexOf(oldExt);
        if (oldFormat == null || !oldFormat.editable) {
            return false;
        }
        if (oldFormat.ext.equalsIgnoreCase(oldFormat.saveExt)) {
            return false;
        }
        return oldFormat.saveExt.equalsIgnoreCase(newExt);
    }
}