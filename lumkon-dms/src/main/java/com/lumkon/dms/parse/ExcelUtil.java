package com.lumkon.dms.parse;

import com.lumkon.common.utils.StringUtil;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/12/22 下午4:31
 * Excel内容提取，按sheet输出Markdown表格
 */
public class ExcelUtil {
    private static final Logger logger = LoggerFactory.getLogger(ExcelUtil.class);

    /**
     * 读取xls文件内容
     * @param filePath 文件路径
     * @return Markdown表格文本
     */
    public static String readXlsContent(String filePath) {
        StringBuilder content = new StringBuilder();
        try {
            FileInputStream fis = new FileInputStream(filePath);
            Workbook workbook = new HSSFWorkbook(fis);
            String sheetText = readWorkbookContent(workbook);
            content.append(sheetText);
        } catch (IOException e) {
            logger.error("readXlsContent error, filePath={}", filePath, e);
        }
        return content.toString();
    }

    /**
     * 读取xlsx文件内容
     * @param filePath 文件路径
     * @return Markdown表格文本
     */
    public static String readXlsxContent(String filePath) {
        StringBuilder content = new StringBuilder();
        try {
            FileInputStream fis = new FileInputStream(filePath);
            Workbook workbook = new XSSFWorkbook(fis);
            String sheetText = readWorkbookContent(workbook);
            content.append(sheetText);
        } catch (IOException e) {
            logger.error("readXlsxContent error, filePath={}", filePath, e);
        }
        return content.toString();
    }

    /**
     * 逐sheet输出Markdown表格，首行作表头
     * @param workbook 工作簿
     * @return Markdown表格文本
     */
    private static String readWorkbookContent(Workbook workbook) {
        StringBuilder content = new StringBuilder();
        for (Sheet sheet : workbook) {
            int columnCount = resolveColumnCount(sheet);
            if (columnCount < 1) {
                continue;
            }
            String sheetName = sheet.getSheetName();
            content.append("【表格：").append(sheetName).append("】\n");
            boolean headerWritten = false;
            for (Row row : sheet) {
                String rowText = buildRowText(row, columnCount);
                content.append(rowText).append("\n");
                if (!headerWritten) {
                    String separator = buildSeparatorRow(columnCount);
                    content.append(separator).append("\n");
                    headerWritten = true;
                }
            }
            content.append("\n");
        }
        return content.toString();
    }

    /**
     * 取sheet最大列数
     * @param sheet 工作表
     * @return 列数
     */
    private static int resolveColumnCount(Sheet sheet) {
        int columnCount = 0;
        for (Row row : sheet) {
            short lastCellNum = row.getLastCellNum();
            if (lastCellNum > columnCount) {
                columnCount = lastCellNum;
            }
        }
        return columnCount;
    }

    /**
     * 按列索引补齐空单元格构造一行
     * @param row 行
     * @param columnCount 列数
     * @return Markdown行文本
     */
    private static String buildRowText(Row row, int columnCount) {
        StringBuilder rowText = new StringBuilder("|");
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            Cell cell = row.getCell(columnIndex);
            String cellText = readCellText(cell);
            rowText.append(" ").append(cellText).append(" |");
        }
        return rowText.toString();
    }

    /**
     * 构造表头分隔行
     * @param columnCount 列数
     * @return 分隔行文本
     */
    private static String buildSeparatorRow(int columnCount) {
        StringBuilder separator = new StringBuilder("|");
        for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
            separator.append(" --- |");
        }
        return separator.toString();
    }

    /**
     * 读取单元格文本，公式取缓存计算值
     * @param cell 单元格
     * @return 单元格文本
     */
    private static String readCellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        CellType cellType = cell.getCellType();
        if (CellType.FORMULA.equals(cellType)) {
            cellType = cell.getCachedFormulaResultType();
        }
        String text = switch (cellType) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> readNumericText(cell);
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
        return escapeCellText(text);
    }

    /**
     * 读取数值单元格文本，日期格式化数值去尾零
     * @param cell 单元格
     * @return 数值文本
     */
    private static String readNumericText(Cell cell) {
        boolean isDate = DateUtil.isCellDateFormatted(cell);
        if (isDate) {
            Date date = cell.getDateCellValue();
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            return format.format(date);
        }
        double value = cell.getNumericCellValue();
        BigDecimal decimal = BigDecimal.valueOf(value);
        BigDecimal stripped = decimal.stripTrailingZeros();
        return stripped.toPlainString();
    }

    /**
     * 转义管道符并压缩换行
     * @param text 原始文本
     * @return 转义后文本
     */
    private static String escapeCellText(String text) {
        if (StringUtil.isBlank(text)) {
            return "";
        }
        String replaced = text.replace("\r", " ").replace("\n", " ");
        return replaced.replace("|", "\\|");
    }
}