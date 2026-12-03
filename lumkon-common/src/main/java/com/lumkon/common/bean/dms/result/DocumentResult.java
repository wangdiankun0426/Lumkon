package com.lumkon.common.bean.dms.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024-12-07 19:08:01
 */
@Data
public class DocumentResult extends BaseResult {

    /**
     * 归属对象id
     **/
    private Long baseId;

    /**
     * 归属对象类型
     **/
    private Integer baseType;

    /**
     * 名称
     **/
    private String name;

    /**
     * 大小
     **/
    private Long size;

    /**
     * 存储路径
     **/
    private String path;

    /**
     * 拓展名
     **/
    private String ext;

    /**
     * 当前版本号
     **/
    private Integer versionNo;

    /**
     * 文件大小字符串
     **/
    private String sizeStr;

    /**
     * 所有者ID
     **/
    private Long ownerId;

    /**
     * 所有者名称
     **/
    private String ownerName;

    /**
     * 父名称
     **/
    private String prtName;

    /**
     * 文档分类id
     **/
    private Long categoryId;

    /**
     * 文档分类码
     **/
    private String categoryCode;

    /**
     * 文档分类名称
     **/
    private String categoryName;

    /**
     * 当前用户是否已收藏
     **/
    private Boolean favorite;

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
