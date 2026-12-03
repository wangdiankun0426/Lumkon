package com.lumkon.common.bean.dms.vo;

import com.lumkon.common.bean.base.BaseVO;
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
public class DocumentVO extends BaseVO {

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

}
