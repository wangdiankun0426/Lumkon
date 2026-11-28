package com.lumkon.test.utils;

import com.lumkon.common.utils.OCRUtil;
import com.lumkon.common.utils.PDFUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 12:00:00
 * PDF解析页码标记与表格页抽取测试
 */
public class PDFUtilPageTest {
    private PDFUtil pdfUtil;

    @BeforeEach
    void setUp() {
        pdfUtil = new PDFUtil();
        OCRUtil ocrUtil = mock(OCRUtil.class);
        ReflectionTestUtils.setField(pdfUtil, "ocrUtil", ocrUtil);
    }

    /**
     * 验证两页纯文本PDF每页输出前置页码标记，页内容完整保留
     */
    @Test
    void shouldAppendPageMarkers() throws Exception {
        File file = this.createTempFile();
        try (PDDocument document = new PDDocument()) {
            PDPage firstPage = new PDPage(PDRectangle.A4);
            document.addPage(firstPage);
            try (PDPageContentStream stream = new PDPageContentStream(document, firstPage)) {
                this.drawText(stream, 50, 700, "First page content");
            }
            PDPage secondPage = new PDPage(PDRectangle.A4);
            document.addPage(secondPage);
            try (PDPageContentStream stream = new PDPageContentStream(document, secondPage)) {
                this.drawText(stream, 50, 700, "Second page content");
            }
            document.save(file);
        }
        String content = pdfUtil.readPDFContent(file.getAbsolutePath());
        assertTrue(content.contains("【第1页】"));
        assertTrue(content.contains("【第2页】"));
        assertTrue(content.contains("First page content"));
        assertTrue(content.contains("Second page content"));
    }

    /**
     * 验证带表格页输出表格Markdown标题与管道行，表格外上下文本经补集区域抽取不丢失
     */
    @Test
    void shouldExtractTableAndSurroundingText() throws Exception {
        File file = this.createTempFile();
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                this.drawText(stream, 50, 760, "Intro text");
                float[] xs = {50, 200, 350};
                float[] ys = {600, 650, 700};
                this.drawGrid(stream, xs, ys);
                this.drawText(stream, 60, 670, "Name");
                this.drawText(stream, 210, 670, "Value");
                this.drawText(stream, 60, 620, "Alpha");
                this.drawText(stream, 210, 620, "100");
                this.drawText(stream, 50, 550, "Tail text");
            }
            document.save(file);
        }
        String content = pdfUtil.readPDFContent(file.getAbsolutePath());
        assertTrue(content.contains("【第1页】"));
        assertTrue(content.contains("【表格：第1页表1】"));
        assertTrue(content.contains("| Name | Value |"));
        assertTrue(content.contains("| Alpha | 100 |"));
        assertTrue(content.contains("Intro text"));
        assertTrue(content.contains("Tail text"));
    }

    /**
     * 创建临时PDF文件
     * @return 临时文件
     */
    private File createTempFile() throws IOException {
        File file = File.createTempFile("pdf-util-test", ".pdf");
        file.deleteOnExit();
        return file;
    }

    /**
     * 按横纵坐标画表格网格线
     * @param stream 页面内容流
     * @param xs 垂直线x坐标
     * @param ys 水平线y坐标
     */
    private void drawGrid(PDPageContentStream stream, float[] xs, float[] ys) throws Exception {
        float left = xs[0];
        float right = xs[xs.length - 1];
        float bottom = ys[0];
        float top = ys[ys.length - 1];
        for (float x : xs) {
            stream.moveTo(x, bottom);
            stream.lineTo(x, top);
            stream.stroke();
        }
        for (float y : ys) {
            stream.moveTo(left, y);
            stream.lineTo(right, y);
            stream.stroke();
        }
    }

    /**
     * 在指定坐标写一行文本
     * @param stream 页面内容流
     * @param x x坐标
     * @param y y坐标
     * @param text 文本
     */
    private void drawText(PDPageContentStream stream, float x, float y, String text) throws Exception {
        PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        stream.beginText();
        stream.setFont(font, 10);
        stream.newLineAtOffset(x, y);
        stream.showText(text);
        stream.endText();
    }
}