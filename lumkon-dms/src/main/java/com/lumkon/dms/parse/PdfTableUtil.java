package com.lumkon.dms.parse;

import com.lumkon.common.utils.StringUtil;

import com.lumkon.common.bean.dms.dto.PdfTableRegion;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 11:00:00
 * PDF划线表格检测，网格交点聚类比对单元格转Markdown
 */
public class PdfTableUtil {
    private static final Logger logger = LoggerFactory.getLogger(PdfTableUtil.class);
    /**
     * 坐标吸附容差
     */
    private static final double TOLERANCE = 2.0;
    /**
     * 成表最小单元格数
     */
    private static final int MIN_CELL_COUNT = 2;

    /**
     * 检测页面中的带边框表格
     * @param page PDF页面
     * @param pageNo 页码
     * @return 表格区域列表，按页面从上到下排序
     */
    public static List<PdfTableRegion> detectTables(PDPage page, int pageNo) {
        List<PdfTableRegion> regions = new ArrayList<>();
        if (page == null) {
            return regions;
        }
        int rotation = page.getRotation();
        if (rotation != 0) {
            logger.info("detectTables skip rotated page, pageNo={}, rotation={}", pageNo, rotation);
            return regions;
        }
        try {
            PdfLineCollector collector = new PdfLineCollector(page);
            collector.processPage(page);
            List<Line2D.Double> lines = collector.getLines();
            List<Line2D.Double> horizontals = filterAxisLines(lines, true);
            List<Line2D.Double> verticals = filterAxisLines(lines, false);
            if (horizontals.isEmpty() || verticals.isEmpty()) {
                return regions;
            }
            Map<String, Point2D.Double> points = collectIntersections(horizontals, verticals);
            Set<String> edges = new HashSet<>();
            Set<String> horizontalEdges = collectEdges(horizontals, points, true);
            edges.addAll(horizontalEdges);
            Set<String> verticalEdges = collectEdges(verticals, points, false);
            edges.addAll(verticalEdges);
            List<Rectangle2D.Double> cells = collectCells(points, edges);
            List<List<Rectangle2D.Double>> components = groupConnectedCells(cells);
            List<List<Rectangle2D.Double>> tables = new ArrayList<>();
            for (List<Rectangle2D.Double> component : components) {
                if (component.size() >= MIN_CELL_COUNT) {
                    tables.add(component);
                }
            }
            if (tables.isEmpty()) {
                return regions;
            }
            tables.sort((a, b) -> Double.compare(boundingMaxY(b), boundingMaxY(a)));
            float pageTop = page.getCropBox().getUpperRightY();
            PDFTextStripperByArea stripper = new PDFTextStripperByArea();
            stripper.setSortByPosition(true);
            List<List<List<String>>> tableCellNames = new ArrayList<>();
            for (int tableIndex = 0; tableIndex < tables.size(); tableIndex++) {
                List<Rectangle2D.Double> table = tables.get(tableIndex);
                List<List<Rectangle2D.Double>> rows = groupRows(table);
                List<List<String>> rowNames = new ArrayList<>();
                for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                    List<Rectangle2D.Double> row = rows.get(rowIndex);
                    List<String> cellNames = new ArrayList<>();
                    for (int columnIndex = 0; columnIndex < row.size(); columnIndex++) {
                        Rectangle2D.Double cell = row.get(columnIndex);
                        String name = "t" + tableIndex + "_" + rowIndex + "_" + columnIndex;
                        double textY = pageTop - cell.getMaxY();
                        Rectangle2D.Double textRect = new Rectangle2D.Double(cell.getX(), textY, cell.getWidth(), cell.getHeight());
                        stripper.addRegion(name, textRect);
                        cellNames.add(name);
                    }
                    rowNames.add(cellNames);
                }
                tableCellNames.add(rowNames);
            }
            stripper.extractRegions(page);
            for (int tableIndex = 0; tableIndex < tables.size(); tableIndex++) {
                List<List<String>> rowTexts = new ArrayList<>();
                List<List<String>> rowNames = tableCellNames.get(tableIndex);
                for (List<String> cellNames : rowNames) {
                    List<String> cellTexts = new ArrayList<>();
                    for (String name : cellNames) {
                        String text = stripper.getTextForRegion(name);
                        String cleaned = cleanCellText(text);
                        cellTexts.add(cleaned);
                    }
                    rowTexts.add(cellTexts);
                }
                String markdown = buildMarkdown(rowTexts, pageNo, tableIndex + 1);
                List<Rectangle2D.Double> table = tables.get(tableIndex);
                Rectangle2D.Double boundingBox = boundingBox(table);
                PdfTableRegion region = new PdfTableRegion();
                region.setPageNo(pageNo);
                region.setX(boundingBox.getX());
                region.setY(pageTop - boundingBox.getMaxY());
                region.setWidth(boundingBox.getWidth());
                region.setHeight(boundingBox.getHeight());
                region.setMarkdown(markdown);
                regions.add(region);
            }
            logger.info("detectTables success, pageNo={}, tableCount={}", pageNo, regions.size());
        } catch (Exception e) {
            logger.error("detectTables error, pageNo={}", pageNo, e);
            return new ArrayList<>();
        }
        return regions;
    }

    /**
     * 过滤并规范化水平或垂直线段
     * @param lines 原始线段
     * @param horizontal true取水平线false取垂直线
     * @return 规范化线段
     */
    private static List<Line2D.Double> filterAxisLines(List<Line2D.Double> lines, boolean horizontal) {
        List<Line2D.Double> result = new ArrayList<>();
        for (Line2D.Double line : lines) {
            double dx = Math.abs(line.getX2() - line.getX1());
            double dy = Math.abs(line.getY2() - line.getY1());
            if (horizontal && dy <= TOLERANCE) {
                double minX = Math.min(line.getX1(), line.getX2());
                double maxX = Math.max(line.getX1(), line.getX2());
                double avgY = (line.getY1() + line.getY2()) / 2;
                Line2D.Double normalized = new Line2D.Double(minX, avgY, maxX, avgY);
                result.add(normalized);
            }
            if (!horizontal && dx <= TOLERANCE) {
                double minY = Math.min(line.getY1(), line.getY2());
                double maxY = Math.max(line.getY1(), line.getY2());
                double avgX = (line.getX1() + line.getX2()) / 2;
                Line2D.Double normalized = new Line2D.Double(avgX, minY, avgX, maxY);
                result.add(normalized);
            }
        }
        return result;
    }

    /**
     * 水平垂直线段求交点并按容差去重
     * @param horizontals 水平线
     * @param verticals 垂直线
     * @return 交点key到坐标映射
     */
    private static Map<String, Point2D.Double> collectIntersections(List<Line2D.Double> horizontals, List<Line2D.Double> verticals) {
        Map<String, Point2D.Double> points = new LinkedHashMap<>();
        for (Line2D.Double horizontal : horizontals) {
            for (Line2D.Double vertical : verticals) {
                double x = vertical.getX1();
                double y = horizontal.getY1();
                boolean withinHorizontal = x >= horizontal.getX1() - TOLERANCE && x <= horizontal.getX2() + TOLERANCE;
                boolean withinVertical = y >= vertical.getY1() - TOLERANCE && y <= vertical.getY2() + TOLERANCE;
                if (withinHorizontal && withinVertical) {
                    String key = snapKey(x, y);
                    Point2D.Double point = new Point2D.Double(x, y);
                    points.putIfAbsent(key, point);
                }
            }
        }
        return points;
    }

    /**
     * 同线相邻交点连成网格边
     * @param axisLines 规范化线段
     * @param points 交点映射
     * @param horizontal true水平false垂直
     * @return 边key集合
     */
    private static Set<String> collectEdges(List<Line2D.Double> axisLines, Map<String, Point2D.Double> points, boolean horizontal) {
        Set<String> edges = new HashSet<>();
        for (Line2D.Double line : axisLines) {
            List<Point2D.Double> onLine = new ArrayList<>();
            for (Point2D.Double point : points.values()) {
                boolean sameAxis;
                boolean withinRange;
                if (horizontal) {
                    sameAxis = axisKey(point.getY()) == axisKey(line.getY1());
                    withinRange = point.getX() >= line.getX1() - TOLERANCE && point.getX() <= line.getX2() + TOLERANCE;
                } else {
                    sameAxis = axisKey(point.getX()) == axisKey(line.getX1());
                    withinRange = point.getY() >= line.getY1() - TOLERANCE && point.getY() <= line.getY2() + TOLERANCE;
                }
                if (sameAxis && withinRange) {
                    onLine.add(point);
                }
            }
            if (horizontal) {
                onLine.sort((a, b) -> Double.compare(a.getX(), b.getX()));
            } else {
                onLine.sort((a, b) -> Double.compare(a.getY(), b.getY()));
            }
            for (int i = 0; i < onLine.size() - 1; i++) {
                Point2D.Double start = onLine.get(i);
                Point2D.Double end = onLine.get(i + 1);
                String key = edgeKey(start, end);
                edges.add(key);
            }
        }
        return edges;
    }

    /**
     * 四边闭合网格识别单元格
     * @param points 交点映射
     * @param edges 边key集合
     * @return 单元格矩形列表
     */
    private static List<Rectangle2D.Double> collectCells(Map<String, Point2D.Double> points, Set<String> edges) {
        Map<Long, List<Point2D.Double>> byY = new HashMap<>();
        Map<Long, List<Point2D.Double>> byX = new HashMap<>();
        for (Point2D.Double point : points.values()) {
            long yKey = axisKey(point.getY());
            long xKey = axisKey(point.getX());
            List<Point2D.Double> rowPoints = byY.computeIfAbsent(yKey, k -> new ArrayList<>());
            rowPoints.add(point);
            List<Point2D.Double> columnPoints = byX.computeIfAbsent(xKey, k -> new ArrayList<>());
            columnPoints.add(point);
        }
        for (List<Point2D.Double> rowPoints : byY.values()) {
            rowPoints.sort((a, b) -> Double.compare(a.getX(), b.getX()));
        }
        for (List<Point2D.Double> columnPoints : byX.values()) {
            columnPoints.sort((a, b) -> Double.compare(a.getY(), b.getY()));
        }
        List<Rectangle2D.Double> cells = new ArrayList<>();
        Set<String> cellKeys = new HashSet<>();
        for (Point2D.Double point : points.values()) {
            List<Point2D.Double> rowPoints = byY.get(axisKey(point.getY()));
            Point2D.Double right = nextPoint(rowPoints, point);
            List<Point2D.Double> columnPoints = byX.get(axisKey(point.getX()));
            Point2D.Double up = nextPoint(columnPoints, point);
            if (right == null || up == null) {
                continue;
            }
            String bottomEdge = edgeKey(point, right);
            String leftEdge = edgeKey(point, up);
            if (!edges.contains(bottomEdge) || !edges.contains(leftEdge)) {
                continue;
            }
            String cornerKey = snapKey(right.getX(), up.getY());
            Point2D.Double corner = points.get(cornerKey);
            if (corner == null) {
                continue;
            }
            String rightEdge = edgeKey(right, corner);
            String topEdge = edgeKey(up, corner);
            if (!edges.contains(rightEdge) || !edges.contains(topEdge)) {
                continue;
            }
            String cellKey = snapKey(point.getX(), point.getY()) + "~" + cornerKey;
            boolean added = cellKeys.add(cellKey);
            if (added) {
                Rectangle2D.Double cell = new Rectangle2D.Double(point.getX(), point.getY(), right.getX() - point.getX(), up.getY() - point.getY());
                cells.add(cell);
            }
        }
        return cells;
    }

    /**
     * 共享边单元格连通聚类
     * @param cells 单元格列表
     * @return 连通分量列表
     */
    private static List<List<Rectangle2D.Double>> groupConnectedCells(List<Rectangle2D.Double> cells) {
        List<List<Rectangle2D.Double>> components = new ArrayList<>();
        boolean[] visited = new boolean[cells.size()];
        for (int i = 0; i < cells.size(); i++) {
            if (visited[i]) {
                continue;
            }
            List<Rectangle2D.Double> component = new ArrayList<>();
            List<Integer> queue = new ArrayList<>();
            queue.add(i);
            visited[i] = true;
            while (!queue.isEmpty()) {
                int current = queue.remove(queue.size() - 1);
                Rectangle2D.Double currentCell = cells.get(current);
                component.add(currentCell);
                for (int j = 0; j < cells.size(); j++) {
                    if (visited[j]) {
                        continue;
                    }
                    Rectangle2D.Double other = cells.get(j);
                    boolean adjacent = isAdjacent(currentCell, other);
                    if (adjacent) {
                        visited[j] = true;
                        queue.add(j);
                    }
                }
            }
            components.add(component);
        }
        return components;
    }

    /**
     * 判断两单元格是否共享边
     * @param a 单元格a
     * @param b 单元格b
     * @return 是否相邻
     */
    private static boolean isAdjacent(Rectangle2D.Double a, Rectangle2D.Double b) {
        double overlapY = Math.min(a.getMaxY(), b.getMaxY()) - Math.max(a.getMinY(), b.getMinY());
        double overlapX = Math.min(a.getMaxX(), b.getMaxX()) - Math.max(a.getMinX(), b.getMinX());
        boolean verticalTouch = Math.abs(a.getMaxX() - b.getMinX()) <= TOLERANCE || Math.abs(b.getMaxX() - a.getMinX()) <= TOLERANCE;
        boolean horizontalTouch = Math.abs(a.getMaxY() - b.getMinY()) <= TOLERANCE || Math.abs(b.getMaxY() - a.getMinY()) <= TOLERANCE;
        return (verticalTouch && overlapY > TOLERANCE) || (horizontalTouch && overlapX > TOLERANCE);
    }

    /**
     * 单元格按行分组，行从上到下列从左到右
     * @param cells 单元格列表
     * @return 行列表
     */
    private static List<List<Rectangle2D.Double>> groupRows(List<Rectangle2D.Double> cells) {
        List<Rectangle2D.Double> sorted = new ArrayList<>(cells);
        sorted.sort((a, b) -> Double.compare(b.getMinY(), a.getMinY()));
        List<List<Rectangle2D.Double>> rows = new ArrayList<>();
        for (Rectangle2D.Double cell : sorted) {
            if (rows.isEmpty()) {
                List<Rectangle2D.Double> row = new ArrayList<>();
                row.add(cell);
                rows.add(row);
                continue;
            }
            List<Rectangle2D.Double> lastRow = rows.get(rows.size() - 1);
            Rectangle2D.Double first = lastRow.get(0);
            boolean sameRow = Math.abs(first.getMinY() - cell.getMinY()) <= TOLERANCE;
            if (sameRow) {
                lastRow.add(cell);
            } else {
                List<Rectangle2D.Double> row = new ArrayList<>();
                row.add(cell);
                rows.add(row);
            }
        }
        for (List<Rectangle2D.Double> row : rows) {
            row.sort((a, b) -> Double.compare(a.getMinX(), b.getMinX()));
        }
        return rows;
    }

    /**
     * 构造表格Markdown文本
     * @param rowTexts 行文本
     * @param pageNo 页码
     * @param tableIndex 页内表格序号
     * @return Markdown文本
     */
    private static String buildMarkdown(List<List<String>> rowTexts, int pageNo, int tableIndex) {
        int columnCount = 0;
        for (List<String> row : rowTexts) {
            if (row.size() > columnCount) {
                columnCount = row.size();
            }
        }
        StringBuilder markdown = new StringBuilder();
        markdown.append("【表格：第").append(pageNo).append("页表").append(tableIndex).append("】\n");
        for (int rowIndex = 0; rowIndex < rowTexts.size(); rowIndex++) {
            List<String> row = rowTexts.get(rowIndex);
            markdown.append("|");
            for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
                String text = columnIndex < row.size() ? row.get(columnIndex) : "";
                markdown.append(" ").append(text).append(" |");
            }
            markdown.append("\n");
            if (rowIndex == 0) {
                markdown.append("|");
                for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
                    markdown.append(" --- |");
                }
                markdown.append("\n");
            }
        }
        return markdown.toString();
    }

    /**
     * 清洗单元格文本
     * @param text 原始文本
     * @return 清洗后文本
     */
    private static String cleanCellText(String text) {
        if (StringUtil.isBlank(text)) {
            return "";
        }
        String trimmed = text.trim();
        String replaced = trimmed.replace("\r", " ").replace("\n", " ");
        return replaced.replace("|", "\\|");
    }

    /**
     * 计算单元格集合包围盒
     * @param cells 单元格列表
     * @return 包围盒
     */
    private static Rectangle2D.Double boundingBox(List<Rectangle2D.Double> cells) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (Rectangle2D.Double cell : cells) {
            minX = Math.min(minX, cell.getMinX());
            minY = Math.min(minY, cell.getMinY());
            maxX = Math.max(maxX, cell.getMaxX());
            maxY = Math.max(maxY, cell.getMaxY());
        }
        return new Rectangle2D.Double(minX, minY, maxX - minX, maxY - minY);
    }

    /**
     * 取单元格集合顶部y值
     * @param cells 单元格列表
     * @return 顶部y值
     */
    private static double boundingMaxY(List<Rectangle2D.Double> cells) {
        Rectangle2D.Double box = boundingBox(cells);
        return box.getMaxY();
    }

    /**
     * 取排序列表中当前点的下一个点
     * @param sortedPoints 排序点列表
     * @param current 当前点
     * @return 下一个点，无则null
     */
    private static Point2D.Double nextPoint(List<Point2D.Double> sortedPoints, Point2D.Double current) {
        if (sortedPoints == null) {
            return null;
        }
        String currentKey = snapKey(current.getX(), current.getY());
        for (int i = 0; i < sortedPoints.size(); i++) {
            Point2D.Double point = sortedPoints.get(i);
            String key = snapKey(point.getX(), point.getY());
            if (key.equals(currentKey) && i + 1 < sortedPoints.size()) {
                return sortedPoints.get(i + 1);
            }
        }
        return null;
    }

    /**
     * 坐标吸附key
     * @param x x坐标
     * @param y y坐标
     * @return 吸附key
     */
    private static String snapKey(double x, double y) {
        return axisKey(x) + "_" + axisKey(y);
    }

    /**
     * 单轴吸附key
     * @param value 坐标值
     * @return 吸附值
     */
    private static long axisKey(double value) {
        return Math.round(value / TOLERANCE);
    }

    /**
     * 边key，两端点key排序拼接
     * @param a 端点a
     * @param b 端点b
     * @return 边key
     */
    private static String edgeKey(Point2D.Double a, Point2D.Double b) {
        String keyA = snapKey(a.getX(), a.getY());
        String keyB = snapKey(b.getX(), b.getY());
        if (keyA.compareTo(keyB) <= 0) {
            return keyA + "~" + keyB;
        }
        return keyB + "~" + keyA;
    }
}