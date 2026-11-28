package com.lumkon.common.bean.kg.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 知识图谱社区报告查询参数
 */
@Data
public class KgCommunityQuery extends BaseQuery {

    /**
     * 图谱 id
     */
    private Long graphId;

    /**
     * 社区编号
     */
    private Integer communityId;

}