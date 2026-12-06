package com.lumkon.common.bean.dms.dto;

import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 编辑凭证
 */
@Data
public class LocalOfficeTicket {

    /**
     * 编辑凭证
     **/
    private String token;

    /**
     * 文档id
     **/
    private Long docId;

    /**
     * 持有用户id
     **/
    private Long userId;

    /**
     * 租户id
     **/
    private Long tenantId;

    /**
     * 打开时的文档版本号
     **/
    private Integer versionNo;

    /**
     * 文档名称
     **/
    private String name;

    /**
     * 拓展名
     **/
    private String ext;

    /**
     * 文件大小
     **/
    private Long size;
}
