package com.lumkon.test.utils;

import com.lumkon.common.bean.dms.dto.PdfTableRegion;
import com.lumkon.common.utils.PdfTableUtil;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 12:00:00
 * PDF划线表格检测测试
 */
public class PdfTableUtilTest {

    /**
     * 验证2行2列带边框表格被检出，单元格文本按行列归位，Markdown含标题表头分隔行，区域坐标尺寸正确
     */
    @Test
    void shouldDetectBorderedTable() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float[] xs = {50, 200, 350};
                float[] ys = {600, 650, 700};
                this.drawGrid(stream, xs, ys);
                this.drawText(stream, 60, 670, "Name");
                this.drawText(stream, 210, 670, "Value");
                this.drawText(stream, 60, 620, "Alpha");
                this.drawText(stream, 210, 620, "100");
            }
            List<PdfTableRegion> regions = PdfTableUtil.detectTables(page, 1);
            assertEquals(1, regions.size());
            PdfTableRegion region = regions.get(0);
            assertEquals(1, region.getPageNo().intValue());
            assertEquals(300.0, region.getWidth(), 1.0);
            assertEquals(100.0, region.getHeight(), 1.0);
            String markdown = region.getMarkdown();
            assertTrue(markdown.contains("【表格：第1页表1】"));
            assertTrue(markdown.contains("| Name | Value |"));
            assertTrue(markdown.contains("| --- | --- |"));
            assertTrue(markdown.contains("| Alpha | 100 |"));
        }
    }

    /**
     * 验证同页两个独立表格分别成表，按页面从上到下排序编号
     */
    @Test
    void shouldDetectTwoTablesTopDown() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float[] xs = {50, 200, 350};
                float[] topYs = {600, 650, 700};
                this.drawGrid(stream, xs, topYs);
                this.drawText(stream, 60, 670, "Name");
                this.drawText(stream, 210, 670, "Value");
                this.drawText(stream, 60, 620, "Alpha");
                this.drawText(stream, 210, 620, "100");
                float[] bottomYs = {400, 450};
                this.drawGrid(stream, xs, bottomYs);
                this.drawText(stream, 60, 420, "X");
                this.drawText(stream, 210, 420, "Y");
            }
            List<PdfTableRegion> regions = PdfTableUtil.detectTables(page, 1);
            assertEquals(2, regions.size());
            PdfTableRegion first = regions.get(0);
            PdfTableRegion second = regions.get(1);
            assertTrue(first.getY() < second.getY());
            assertTrue(first.getMarkdown().contains("【表格：第1页表1】"));
            assertTrue(first.getMarkdown().contains("Name"));
            assertTrue(second.getMarkdown().contains("【表格：第1页表2】"));
            assertTrue(second.getMarkdown().contains("| X | Y |"));
        }
    }

    /**
     * 验证无划线纯文本页面检不出表格
     */
    @Test
    void shouldReturnEmptyWithoutLines() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                this.drawText(stream, 50, 700, "Plain text only");
            }
            List<PdfTableRegion> regions = PdfTableUtil.detectTables(page, 1);
            assertTrue(regions.isEmpty());
        }
    }

    /**
     * 验证纯填充矩形不算表格线，检不出表格
     */
    @Test
    void shouldIgnoreFilledRect() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.addRect(50, 600, 300, 100);
                stream.fill();
            }
            List<PdfTableRegion> regions = PdfTableUtil.detectTables(page, 1);
            assertTrue(regions.isEmpty());
        }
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