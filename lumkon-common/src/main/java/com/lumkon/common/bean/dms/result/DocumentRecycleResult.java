package com.lumkon.common.bean.dms.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 16:00:00
 * 文档回收站行
 */
@Data
public class DocumentRecycleResult extends BaseResult {

    /**
     * 文档id
     */
    private Long docId;

    /**
     * 文档名称
     */
    private String name;

    /**
     * 拓展名
     */
    private String ext;

    /**
     * 文档大小
     */
    private Long size;

    /**
     * 版本号
     */
    private Integer versionNo;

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

    public String getSizeStr() {
        if (size == null) {
            return "0MB";
        }
        if (size < 1024) {
            return size + "B";
        }
        if (size < 1024 * 1024) {
            return size / 1024 + "KB";
        }
        return size / 1024 / 1024 + "MB";
    }
}