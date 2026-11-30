package com.lumkon.llm.retrieve;

import com.lumkon.common.bean.base.ResultData;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 图谱社区报告召回能力接口，实现位于知识图谱模块，供模型层按接口注入
 */
public interface IKgCommunityRetriever {

    /**
     * 社区报告检索
     * @param question 查询问题
     * @param graphIds 图谱ID列表
     * @return 社区报告文本列表
     */
    ResultData<List<String>> retrieve(String question, List<Long> graphIds);
}