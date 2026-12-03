package com.lumkon.common.bean.home.result;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 13:30:00
 * 文档上传趋势按天统计结果
 */
@Data
public class DocumentUploadTrendResult {

    /**
     * 日期，yyyy-MM-dd
     */
    private String dt;

    /**
     * 上传文档数量
     */
    private Integer uploadCount;
}