package com.lumkon.common.bean.dms.dto;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * ONLYOFFICE 编辑器文件信息
 */
@Data
public class OnlyOfficeFileInfo {

    /**
     * 文档或附件id
     */
    private Long id;

    /**
     * 文件名称
     */
    private String name;

    /**
     * 扩展名
     */
    private String ext;

    /**
     * 存储路径
     */
    private String path;

    /**
     * 文档当前版本号
     */
    private Integer versionNo;

    /**
     * 历史版本id
     */
    private Long versionId;

    /**
     * 来源类型
     */
    private String source;

    /**
     * 编辑会话文档key
     */
    private String documentKey;

    /**
     * 文件大小
     */
    private Long size;
}