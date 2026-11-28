package com.lumkon.test.utils;

import com.lumkon.common.utils.ExcelUtil;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 12:00:00
 * Excel解析Markdown表格化测试
 */
public class ExcelUtilTest {

    /**
     * 验证xlsx按sheet输出标题与表头分隔行，公式取缓存值，空单元格补空列对齐，管道符转义，日期格式化
     */
    @Test
    void shouldReadXlsxAsMarkdown() throws IOException {
        File file = this.createTempFile(".xlsx");
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("销售数据");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("名称");
        header.createCell(1).setCellValue("数量");
        header.createCell(2).setCellValue("金额");
        Row first = sheet.createRow(1);
        first.createCell(0).setCellValue("苹果");
        first.createCell(1).setCellValue(3);
        Cell formulaCell = first.createCell(2);
        formulaCell.setCellFormula("B2*2");
        formulaCell.setCellValue(6);
        Row second = sheet.createRow(2);
        second.createCell(0).setCellValue("香蕉");
        second.createCell(2).setCellValue(5.5);
        Row third = sheet.createRow(3);
        third.createCell(0).setCellValue("管道|水果");
        third.createCell(1).setCellValue(1);
        third.createCell(2).setCellValue(2);
        Sheet dateSheet = workbook.createSheet("日期表");
        Row dateHeader = dateSheet.createRow(0);
        dateHeader.createCell(0).setCellValue("日期");
        Row dateRow = dateSheet.createRow(1);
        Cell dateCell = dateRow.createCell(0);
        CellStyle dateStyle = workbook.createCellStyle();
        short format = workbook.createDataFormat().getFormat("yyyy-mm-dd hh:mm:ss");
        dateStyle.setDataFormat(format);
        dateCell.setCellStyle(dateStyle);
        Date date = new Date(1700000000000L);
        dateCell.setCellValue(date);
        this.writeWorkbook(workbook, file);
        String content = ExcelUtil.readXlsxContent(file.getAbsolutePath());
        assertTrue(content.contains("【表格：销售数据】"));
        assertTrue(content.contains("| --- | --- | --- |"));
        assertTrue(content.contains("| 苹果 | 3 | 6 |"));
        assertTrue(content.contains("| 香蕉 |  | 5.5 |"));
        assertTrue(content.contains("管道\\|水果"));
        assertTrue(content.contains("【表格：日期表】"));
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String expectedDate = dateFormat.format(date);
        assertTrue(content.contains(expectedDate));
    }

    /**
     * 验证xls输出与xlsx一致的Markdown结构，标题表头分隔行与数据行齐全
     */
    @Test
    void shouldReadXlsAsMarkdown() throws IOException {
        File file = this.createTempFile(".xls");
        Workbook workbook = new HSSFWorkbook();
        Sheet sheet = workbook.createSheet("库存");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("物品");
        header.createCell(1).setCellValue("存量");
        Row row = sheet.createRow(1);
        row.createCell(0).setCellValue("纸张");
        row.createCell(1).setCellValue(100);
        this.writeWorkbook(workbook, file);
        String content = ExcelUtil.readXlsContent(file.getAbsolutePath());
        assertTrue(content.contains("【表格：库存】"));
        assertTrue(content.contains("| 物品 | 存量 |"));
        assertTrue(content.contains("| --- | --- |"));
        assertTrue(content.contains("| 纸张 | 100 |"));
    }

    /**
     * 验证空sheet不输出标题，有数据的sheet正常输出
     */
    @Test
    void shouldSkipEmptySheet() throws IOException {
        File file = this.createTempFile(".xlsx");
        Workbook workbook = new XSSFWorkbook();
        workbook.createSheet("空表");
        Sheet sheet = workbook.createSheet("有数据");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("列");
        this.writeWorkbook(workbook, file);
        String content = ExcelUtil.readXlsxContent(file.getAbsolutePath());
        assertFalse(content.contains("【表格：空表】"));
        assertTrue(content.contains("【表格：有数据】"));
    }

    /**
     * 创建临时文件
     * @param suffix 文件后缀
     * @return 临时文件
     */
    private File createTempFile(String suffix) throws IOException {
        File file = File.createTempFile("excel-util-test", suffix);
        file.deleteOnExit();
        return file;
    }

    /**
     * 写出工作簿到文件并关闭
     * @param workbook 工作簿
     * @param file 目标文件
     */
    private void writeWorkbook(Workbook workbook, File file) throws IOException {
        try (FileOutputStream output = new FileOutputStream(file)) {
            workbook.write(output);
        }
        workbook.close();
    }
}