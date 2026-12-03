package com.lumkon.test.dms;

import com.lumkon.common.enums.OfficeFormatEnum;
import com.lumkon.dms.util.OfficeFileFormatUtil;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * Office 文件格式检测工具测试
 */
public class OfficeFileFormatUtilTest {

    /**
     * 旧DOC经编辑后返回OOXML内容时，保存扩展名应升级为docx
     */
    @Test
    void shouldUpgradeLegacyDocToDocx() throws Exception {
        byte[] bytes = this.buildZip("[Content_Types].xml", "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml");
        assertEquals("docx", OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.DOC, bytes));
    }

    /**
     * 原生DOCX内容仍保存为docx
     */
    @Test
    void shouldKeepDocxWhenContentIsWord() throws Exception {
        byte[] bytes = this.buildZip("[Content_Types].xml", "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml");
        assertEquals("docx", OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.DOCX, bytes));
    }

    /**
     * 旧XLS经编辑后返回OOXML内容时，保存扩展名应升级为xlsx
     */
    @Test
    void shouldUpgradeLegacyXlsToXlsx() throws Exception {
        byte[] bytes = this.buildZip("[Content_Types].xml", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml");
        assertEquals("xlsx", OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.XLS, bytes));
    }

    /**
     * PDF等非ZIP内容保持原扩展名
     */
    @Test
    void shouldKeepPdfWhenContentIsNotZip() {
        byte[] bytes = "%PDF-1.7".getBytes(StandardCharsets.UTF_8);
        assertEquals("pdf", OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.PDF, bytes));
    }

    /**
     * 检测格式族与原文档类型不一致时拒绝保存
     */
    @Test
    void shouldRejectMismatchedFamily() throws Exception {
        byte[] bytes = this.buildZip("[Content_Types].xml", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml");
        assertNull(OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.DOC, bytes));
    }

    /**
     * ODF文档通过mimetype条目识别为odt
     */
    @Test
    void shouldDetectOdfTextFamily() throws Exception {
        byte[] bytes = this.buildZip("mimetype", "application/vnd.oasis.opendocument.text");
        assertEquals("odt", OfficeFileFormatUtil.detectDocumentFamily(bytes));
    }

    /**
     * OOXML格式族不接受ODF内容，防止扩展名与内容错位
     */
    @Test
    void shouldRejectOdfContentForDocx() throws Exception {
        byte[] bytes = this.buildZip("mimetype", "application/vnd.oasis.opendocument.text");
        assertNull(OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.DOCX, bytes));
    }

    /**
     * ODT文档内容仍保存为odt
     */
    @Test
    void shouldKeepOdtWhenContentIsOdt() throws Exception {
        byte[] bytes = this.buildZip("mimetype", "application/vnd.oasis.opendocument.text");
        assertEquals("odt", OfficeFileFormatUtil.resolveCallbackExt(OfficeFormatEnum.ODT, bytes));
    }

    /**
     * 空内容或非ZIP内容无法识别格式族
     */
    @Test
    void shouldReturnNullForInvalidContent() {
        assertNull(OfficeFileFormatUtil.detectDocumentFamily(null));
        assertNull(OfficeFileFormatUtil.detectDocumentFamily(new byte[0]));
        assertNull(OfficeFileFormatUtil.detectDocumentFamily("plain".getBytes(StandardCharsets.UTF_8)));
    }

    /**
     * 构造只含单个条目的ZIP内容
     * @param entryName 条目名称
     * @param content 条目内容
     * @return ZIP字节
     */
    private byte[] buildZip(String entryName, String content) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream)) {
            zipOutputStream.putNextEntry(new ZipEntry(entryName));
            zipOutputStream.write(content.getBytes(StandardCharsets.UTF_8));
            zipOutputStream.closeEntry();
        }
        return outputStream.toByteArray();
    }
}