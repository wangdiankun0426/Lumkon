package com.lumkon.dms.parse;

import com.lumkon.common.utils.StringUtil;

import com.lumkon.common.bean.dms.dto.PdfTableRegion;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.imageio.ImageIO;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025/3/21 10:08
 */
@Component
public class PDFUtil {
    private static final Logger logger = LoggerFactory.getLogger(PDFUtil.class);
    @Autowired
    private OCRUtil ocrUtil;

    /**
     * 读取PDF内容
     * @param filePath
     * @return
     */
    public String readPDFContent(String filePath) {
        File file = new File(filePath);
        StringBuilder fullText = new StringBuilder();
        try (PdfDocument pdfDoc = new PdfDocument(new PdfReader(file));
             PDDocument pdDoc = Loader.loadPDF(file)) {
            PDFRenderer renderer = new PDFRenderer(pdDoc);
            int totalPages = pdfDoc.getNumberOfPages();
            for (int i = 1; i <= totalPages; i++) {
                fullText.append("【第").append(i).append("页】\n");
                PdfPage page = pdfDoc.getPage(i);
                boolean hasImage = checkPageHasImage(page);
                if (hasImage) {
                    // DPI 建议 200~300，越高越清晰但越慢
                    BufferedImage pageImage = renderer.renderImageWithDPI(i - 1, 250);
                    String ocrText = ocrUtil.getContent(pageImage);
                    fullText.append(ocrText);
                } else {
                    PDPage pdPage = pdDoc.getPage(i - 1);
                    List<PdfTableRegion> tables = PdfTableUtil.detectTables(pdPage, i);
                    if (tables.isEmpty()) {
                        String pageText = PdfTextExtractor.getTextFromPage(page);
                        fullText.append(pageText);
                    } else {
                        String pageText = readPageWithTables(pdPage, tables);
                        fullText.append(pageText);
                    }
                }
                fullText.append("\n");
            }
            return fullText.toString();
        } catch (IOException e) {
            logger.error("readPdfContent error, filePath={}", filePath, e);
            return "";
        }
    }

    /**
     * 判断页面中是否存在图片
     * 原理：遍历页面资源字典中的 XObject，检查其 Subtype 是否为 Image
     */
    private static boolean checkPageHasImage(PdfPage page) {
        PdfResources resources = page.getResources();
        if (resources == null) {
            return false;
        }
        PdfDictionary xObjects = resources.getResource(PdfName.XObject);
        if (xObjects == null) {
            return false;
        }
        for (PdfName name : xObjects.keySet()) {
            PdfStream xObject = xObjects.getAsStream(name);
            if (xObject != null) {
                PdfName subtype = xObject.getAsName(PdfName.Subtype);
                if (PdfName.Image.equals(subtype)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 有表格页整页走PDFBox区域抽取，表格Markdown与补集文本按y序拼接
     * @param page PDFBox页面
     * @param tables 表格区域列表
     * @return 页面文本
     */
    private String readPageWithTables(PDPage page, List<PdfTableRegion> tables) throws IOException {
        float pageWidth = page.getCropBox().getWidth();
        float pageHeight = page.getCropBox().getHeight();
        List<Rectangle2D.Double> complements = buildComplementRects(tables, pageWidth, pageHeight);
        PDFTextStripperByArea stripper = new PDFTextStripperByArea();
        stripper.setSortByPosition(true);
        for (int i = 0; i < complements.size(); i++) {
            Rectangle2D.Double rect = complements.get(i);
            String name = "b" + i;
            stripper.addRegion(name, rect);
        }
        stripper.extractRegions(page);
        List<Double> pieceYs = new ArrayList<>();
        List<String> pieceTexts = new ArrayList<>();
        for (int i = 0; i < complements.size(); i++) {
            String name = "b" + i;
            String text = stripper.getTextForRegion(name);
            if (StringUtil.isNotBlank(text)) {
                Rectangle2D.Double rect = complements.get(i);
                pieceYs.add(rect.getY());
                pieceTexts.add(text);
            }
        }
        for (PdfTableRegion table : tables) {
            pieceYs.add(table.getY());
            pieceTexts.add(table.getMarkdown());
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < pieceYs.size(); i++) {
            order.add(i);
        }
        order.sort((a, b) -> Double.compare(pieceYs.get(a), pieceYs.get(b)));
        StringBuilder pageText = new StringBuilder();
        for (Integer index : order) {
            String text = pieceTexts.get(index);
            pageText.append(text).append("\n");
        }
        return pageText.toString();
    }

    /**
     * 按表格包围盒切垂直条带再水平挖除，得互不重叠补集矩形
     * @param tables 表格区域列表
     * @param pageWidth 页宽
     * @param pageHeight 页高
     * @return 补集矩形列表
     */
    private List<Rectangle2D.Double> buildComplementRects(List<PdfTableRegion> tables, double pageWidth, double pageHeight) {
        List<Double> boundaries = new ArrayList<>();
        boundaries.add(0.0);
        boundaries.add(pageHeight);
        for (PdfTableRegion table : tables) {
            double top = table.getY();
            double bottom = top + table.getHeight();
            boundaries.add(top);
            boundaries.add(bottom);
        }
        boundaries.sort(Double::compare);
        List<Double> distinct = new ArrayList<>();
        for (Double boundary : boundaries) {
            if (distinct.isEmpty()) {
                distinct.add(boundary);
                continue;
            }
            Double last = distinct.get(distinct.size() - 1);
            if (boundary - last > 0.5) {
                distinct.add(boundary);
            }
        }
        List<Rectangle2D.Double> rects = new ArrayList<>();
        for (int i = 0; i < distinct.size() - 1; i++) {
            double top = distinct.get(i);
            double bottom = distinct.get(i + 1);
            List<PdfTableRegion> overlapping = new ArrayList<>();
            for (PdfTableRegion table : tables) {
                boolean overlap = table.getY() < bottom - 0.5 && table.getY() + table.getHeight() > top + 0.5;
                if (overlap) {
                    overlapping.add(table);
                }
            }
            overlapping.sort((a, b) -> Double.compare(a.getX(), b.getX()));
            double cursor = 0;
            for (PdfTableRegion table : overlapping) {
                double left = table.getX();
                double right = left + table.getWidth();
                if (left > cursor + 0.5) {
                    Rectangle2D.Double rect = new Rectangle2D.Double(cursor, top, left - cursor, bottom - top);
                    rects.add(rect);
                }
                cursor = Math.max(cursor, right);
            }
            if (cursor < pageWidth - 0.5) {
                Rectangle2D.Double rect = new Rectangle2D.Double(cursor, top, pageWidth - cursor, bottom - top);
                rects.add(rect);
            }
        }
        return rects;
    }

    public static void main(String[] args) {
        String filePath = "C:\\Users\\w1561\\Desktop\\test.pdf";
        String content = new PDFUtil().readPDFContent(filePath);
        System.out.println("pdf读取内容为:");
        System.out.println(content);
    }
}
