package com.lumkon.test.enums;

import com.lumkon.common.enums.OfficeFormatEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * ONLYOFFICE 文件格式枚举测试
 */
public class OfficeFormatEnumTest {

    /**
     * 扩展名大小写、前后空格与前导点均应归一化后命中
     */
    @Test
    void shouldNormalizeExtWhenQueryFormat() {
        assertEquals(OfficeFormatEnum.DOCX, OfficeFormatEnum.indexOf(" .DOCX "));
        assertEquals(OfficeFormatEnum.CSV, OfficeFormatEnum.indexOf("Csv"));
        assertEquals(OfficeFormatEnum.PDF, OfficeFormatEnum.indexOf(".pdf"));
    }

    /**
     * 格式族映射应覆盖文档、表格、演示与PDF
     */
    @Test
    void shouldMapDocumentTypeForAllFamilies() {
        assertEquals("word", OfficeFormatEnum.DOCM.getDocumentType());
        assertEquals("cell", OfficeFormatEnum.XLSB.getDocumentType());
        assertEquals("slide", OfficeFormatEnum.ODP.getDocumentType());
        assertEquals("pdf", OfficeFormatEnum.OFD.getDocumentType());
    }

    /**
     * 仅放行七条旧格式升级映射
     */
    @Test
    void shouldAllowLegacyUpgradeTargets() {
        assertTrue(OfficeFormatEnum.isUpgrade("doc", "docx"));
        assertTrue(OfficeFormatEnum.isUpgrade("dot", "dotx"));
        assertTrue(OfficeFormatEnum.isUpgrade("xls", "xlsx"));
        assertTrue(OfficeFormatEnum.isUpgrade("xlt", "xltx"));
        assertTrue(OfficeFormatEnum.isUpgrade("ppt", "pptx"));
        assertTrue(OfficeFormatEnum.isUpgrade("pps", "ppsx"));
        assertTrue(OfficeFormatEnum.isUpgrade("pot", "potx"));
    }

    /**
     * 同格式、跨格式族与仅预览格式均不允许升级
     */
    @Test
    void shouldRejectNonUpgradeTargets() {
        assertFalse(OfficeFormatEnum.isUpgrade("docx", "docx"));
        assertFalse(OfficeFormatEnum.isUpgrade("doc", "xlsx"));
        assertFalse(OfficeFormatEnum.isUpgrade("pdf", "pdf"));
        assertFalse(OfficeFormatEnum.isUpgrade("epub", "docx"));
    }

    /**
     * 仅预览格式必须标记为不可编辑
     */
    @Test
    void shouldMarkPreviewOnlyFormatsAsNotEditable() {
        assertFalse(OfficeFormatEnum.EPUB.isEditable());
        assertFalse(OfficeFormatEnum.FB2.isEditable());
        assertFalse(OfficeFormatEnum.OFD.isEditable());
        assertFalse(OfficeFormatEnum.DOCXF.isEditable());
        assertFalse(OfficeFormatEnum.OFORM.isEditable());
        assertTrue(OfficeFormatEnum.CSV.isEditable());
        assertTrue(OfficeFormatEnum.PDF.isEditable());
    }

    /**
     * 空值、空白与未知扩展名均返回null
     */
    @Test
    void shouldReturnNullForUnknownExt() {
        assertNull(OfficeFormatEnum.indexOf(null));
        assertNull(OfficeFormatEnum.indexOf(""));
        assertNull(OfficeFormatEnum.indexOf(" "));
        assertNull(OfficeFormatEnum.indexOf("exe"));
    }
}