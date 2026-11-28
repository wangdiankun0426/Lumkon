package com.lumkon.common.bean.kg.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 知识图谱社区报告实体
 */
@Data
public class KgCommunity extends BaseEntity {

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