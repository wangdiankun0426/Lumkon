package com.spark.llm.tools;

import com.spark.common.bean.base.ResultData;
import com.spark.common.kg.IKgCommunityRetriever;
import com.spark.common.utils.CollectionUtil;
import com.spark.common.utils.StringUtil;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:30:00
 * 社区报告检索工具，按 Agent 绑定的知识图谱语义召回社区综述报告
 */
@Component
public class SearchCommunityReport {
    private static final Logger logger = LoggerFactory.getLogger(SearchCommunityReport.class);
    @Autowired
    private IKgCommunityRetriever kgCommunityRetrieve;
    private List<Long> graphIds;

    /**
     * 为 Agent 创建绑定知识图谱的工具实例
     * @param graphIds 知识图谱 ID 列表
     * @return 绑定 graphIds 的工具实例
     */
    public SearchCommunityReport forAgent(List<Long> graphIds) {
        SearchCommunityReport tool = new SearchCommunityReport();
        tool.kgCommunityRetrieve = this.kgCommunityRetrieve;
        tool.graphIds = graphIds;
        return tool;
    }

    /**
     * 社区报告检索工具
     * @param memoryId 会话记忆 id
     * @param query 用户查询
     * @return 检索到的社区综述报告
     */
    @Tool(
        name = "search_community",
        value = "【社区报告检索工具】基于知识图谱的社区综述报告回答全局性问题。当问题需要综述、总览、全局归纳、主题脉络梳理时调用。每个问题只调用一次。"
    )
    public String searchCommunityReport(@ToolMemoryId Object memoryId, String query) {
        logger.info("searchCommunityReport memoryId={}, query={}, graphIds={}", memoryId, query, graphIds);
        try {
            if (memoryId == null) {
                return "检索异常:memoryId为空";
            }
            if (StringUtil.isBlank(query)) {
                return "检索异常:搜索关键词不能为空";
            }
            if (CollectionUtil.isEmpty(graphIds)) {
                return "检索异常:当前Agent未关联知识图谱";
            }
            String question = query.replaceAll("\\n", "").trim();
            ResultData<List<String>> retrieval = kgCommunityRetrieve.retrieve(question, graphIds);
            if (retrieval.getCode() != ResultData.OK || CollectionUtil.isEmpty(retrieval.getData())) {
                return "未找到与您的问题相关的社区报告，相关图谱可能尚未生成社区报告。";
            }
            List<String> reports = retrieval.getData();
            logger.info("searchCommunityReport reports size={}", reports.size());
            return "【社区报告检索完成，共 " + reports.size() + " 份报告】\n\n"
                    + String.join("\n\n", reports)
                    + "\n\n【检索结束。请基于以上报告回答，不要再次调用本工具】";
        } catch (Exception e) {
            logger.error("searchCommunityReport error", e);
            return "抱歉，社区报告检索过程中出现异常";
        }
    }
}