package com.lumkon.common.kb;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档索引元数据同步接口，实现位于知识库模块，供文档管理侧按接口注入
 * 放这里解决dms包和kb包循环依赖问题
 */
public interface IDocumentEsSync {

    /**
     * 按文档id批量同步各索引的categoryId与categoryCode元数据，不触发重向量化
     * @param docIds 文档id列表
     * @param categoryId 分类id，未分类传0
     * @param categoryCode 分类码，未分类传空串
     */
    void updateCategoryByDocIds(List<Long> docIds, Long categoryId, String categoryCode);

    /**
     * 按分类码前缀重编各索引categoryCode元数据，用于分类换父级后穿透口径保持
     * @param oldCode 原节点码
     * @param newCode 新节点码
     */
    void updateCategoryCodeByPrefix(String oldCode, String newCode);
}
