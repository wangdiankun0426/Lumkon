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
 * @since 2026-07-18 10:00:00
 * 文档数量统计结果
 */
@Data
public class DocumentCountResult extends BaseResult {

    /**
     * 归属对象id
     */
    private Long baseId;

    /**
     * 文档分类id
     */
    private Long categoryId;

    /**
     * 文档数量
     */
    private Integer documentCount;

}
