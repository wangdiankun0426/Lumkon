package com.lumkon.common.bean.dms.dto;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 11:00:00
 * PDF表格区域，坐标为PDFBox文本系左上原点y向下
 */
@Data
public class PdfTableRegion {
    /**
     * 页码
     */
    private Integer pageNo;
    /**
     * 区域左上角x
     */
    private Double x;
    /**
     * 区域左上角y
     */
    private Double y;
    /**
     * 区域宽度
     */
    private Double width;
    /**
     * 区域高度
     */
    private Double height;
    /**
     * 表格Markdown文本
     */
    private String markdown;
}