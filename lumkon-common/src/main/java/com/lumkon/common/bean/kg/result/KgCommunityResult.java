package com.lumkon.common.bean.kg.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 知识图谱社区报告查询结果
 */
@Data
public class KgCommunityResult extends BaseResult {

    /**
     * 图谱 id
     */
    private Long graphId;

    /**
     * 社区编号
     */
    private Integer communityId;

    /**
     * 社区主题名
     */
    private String title;

    /**
     * 社区综述报告
     */
    private String report;

    /**
     * 社区实体数量
     */
    private Integer entityCount;

}