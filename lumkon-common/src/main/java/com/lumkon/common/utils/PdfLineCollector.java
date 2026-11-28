package com.lumkon.common.utils;

import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 11:00:00
 * PDF页面划线收集器，仅提交被描边的水平垂直线段
 */
public class PdfLineCollector extends PDFGraphicsStreamEngine {
    /**
     * 水平垂直判定容差
     */
    private static final double AXIS_TOLERANCE = 2.0;
    /**
     * 线段最小长度
     */
    private static final double MIN_LINE_LENGTH = 20.0;
    private final List<Line2D.Double> lines = new ArrayList<>();
    private final List<Line2D.Double> currentPath = new ArrayList<>();
    private Point2D currentPoint;
    private Point2D pathStart;

    /**
     * 构造收集器
     * @param page 目标页面
     */
    public PdfLineCollector(PDPage page) {
        super(page);
    }

    /**
     * 获取已提交的水平垂直线段
     * @return 线段列表
     */
    public List<Line2D.Double> getLines() {
        return lines;
    }

    @Override
    public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
        Point2D t0 = this.transformPoint(p0);
        Point2D t1 = this.transformPoint(p1);
        Point2D t2 = this.transformPoint(p2);
        Point2D t3 = this.transformPoint(p3);
        currentPath.add(new Line2D.Double(t0, t1));
        currentPath.add(new Line2D.Double(t1, t2));
        currentPath.add(new Line2D.Double(t2, t3));
        currentPath.add(new Line2D.Double(t3, t0));
        currentPoint = t0;
        pathStart = t0;
    }

    @Override
    public void drawImage(PDImage pdImage) {
    }

    @Override
    public void clip(int windingRule) {
    }

    @Override
    public void moveTo(float x, float y) {
        Point2D point = this.transformedPoint(x, y);
        currentPoint = point;
        pathStart = point;
    }

    @Override
    public void lineTo(float x, float y) {
        Point2D point = this.transformedPoint(x, y);
        if (currentPoint != null) {
            Line2D.Double line = new Line2D.Double(currentPoint, point);
            currentPath.add(line);
        }
        currentPoint = point;
    }

    @Override
    public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
        Point2D point = this.transformedPoint(x3, y3);
        currentPoint = point;
    }

    @Override
    public Point2D getCurrentPoint() {
        return currentPoint;
    }

    @Override
    public void closePath() {
        if (currentPoint != null && pathStart != null) {
            Line2D.Double line = new Line2D.Double(currentPoint, pathStart);
            currentPath.add(line);
            currentPoint = pathStart;
        }
    }

    @Override
    public void endPath() {
        currentPath.clear();
    }

    @Override
    public void strokePath() {
        this.commitPath();
    }

    @Override
    public void fillPath(int windingRule) {
        currentPath.clear();
    }

    @Override
    public void fillAndStrokePath(int windingRule) {
        this.commitPath();
    }

    @Override
    public void shadingFill(COSName shadingName) {
    }

    /**
     * 提交当前路径中的水平垂直线段
     */
    private void commitPath() {
        for (Line2D.Double line : currentPath) {
            boolean horizontal = Math.abs(line.getY1() - line.getY2()) <= AXIS_TOLERANCE;
            boolean vertical = Math.abs(line.getX1() - line.getX2()) <= AXIS_TOLERANCE;
            double length = Math.hypot(line.getX2() - line.getX1(), line.getY2() - line.getY1());
            if ((horizontal || vertical) && length >= MIN_LINE_LENGTH) {
                lines.add(line);
            }
        }
        currentPath.clear();
    }

    /**
     * 变换坐标到页面空间
     * @param point 用户空间坐标
     * @return 页面空间坐标
     */
    private Point2D transformPoint(Point2D point) {
        float x = (float) point.getX();
        float y = (float) point.getY();
        return this.transformedPoint(x, y);
    }
}