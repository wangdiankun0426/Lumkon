package com.lumkon.common.bean.home.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 11:00:00
 * 我关注的文档行
 */
@Data
public class FollowDocumentResult {

    /**
     * 文档id
     */
    private Long docId;

    /**
     * 文档名称
     */
    private String name;

    /**
     * 当前版本号
     */
    private Integer versionNo;

    /**
     * 拓展名
     */
    private String ext;

    /**
     * 归属对象类型
     */
    private Integer baseType;

    /**
     * 所有者id
     */
    private Long ownerId;

    /**
     * 所有者名称
     */
    private String ownerName;

    /**
     * 上传时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp uploadDt;

    /**
     * 关注时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp followDt;
}