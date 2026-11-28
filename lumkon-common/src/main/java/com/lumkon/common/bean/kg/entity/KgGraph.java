package com.lumkon.common.bean.kg.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-22 11:00:00
 * 知识图谱实体
 */
@Data
public class KgGraph extends BaseEntity {

    /**
     * 图谱名称
     */
    private String name;

    /**
     * 图谱描述
     */
    private String description;

    /**
     * 实体类型 schema（JSON 数组，如 ["人物","组织","地点"]）
     */
    private String entityTypes;

    /**
     * 关系类型 schema（JSON 数组，如 ["就职于","投资","位于"]）
     */
    private String relationTypes;

    /**
     * 抽取模型 id
     */
    private Long extractModelId;

    /**
     * 块大小
     */
    private Integer chunkSize;

    /**
     * 块重叠
     */
    private Integer overlap;

    /**
     * 状态（0-禁用 1-启用）
     */
    private Integer status;

    /**
     * 社区报告状态：1未生成 2生成中 3已生成 -1失败
     */
    private Integer communityStatus;

    /**
     * 社区报告生成时间
     */
    private Timestamp communityDt;

}
