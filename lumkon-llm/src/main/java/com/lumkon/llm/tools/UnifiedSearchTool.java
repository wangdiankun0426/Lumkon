package com.lumkon.llm.tools;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.llm.result.RetrieveResult;
import com.lumkon.llm.retrieve.IKbRetriever;
import com.lumkon.llm.retrieve.IKgRetriever;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.kb.KnowledgeDao;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 11:30:00
 * 知识库与知识图谱统一检索工具，图谱三元组前置文档块跟随
 */
@Component
public class UnifiedSearchTool {
    private static final Logger logger = LoggerFactory.getLogger(UnifiedSearchTool.class);
    @Autowired
    private IKbRetriever kbRetrieve;
    @Autowired
    private IKgRetriever kgRetrieve;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private KnowledgeSearchTool knowledgeSearchTool;
    private List<Long> kbIds;
    private List<Long> graphIds;

    /**
     * 为Agent创建绑定知识库与知识图谱的工具实例
     * @param kbIds 知识库ID列表
     * @param graphIds 知识图谱ID列表
     * @return 绑定两路ID的工具实例
     */
    public UnifiedSearchTool forAgent(List<Long> kbIds, List<Long> graphIds) {
        UnifiedSearchTool tool = new UnifiedSearchTool();
        tool.kbRetrieve = this.kbRetrieve;
        tool.kgRetrieve = this.kgRetrieve;
        tool.knowledgeDao = this.knowledgeDao;
        tool.knowledgeSearchTool = this.knowledgeSearchTool;
        tool.kbIds = kbIds;
        tool.graphIds = graphIds;
        return tool;
    }

    /**
     * 统一检索工具，同时检索知识库文档与知识图谱关系
     * @param memoryId 会话记忆id
     * @param query 用户查询
     * @return 图谱关系与知识库内容拼接文本
     */
    @Tool(
        name = "search_kb_kg",
        value = "【重要】此为统一知识检索工具，同时检索知识库文档与知识图谱关系。每个问题只调用一次，基于返回内容作答，禁止重复调用。"
    )
    public String searchUnified(@ToolMemoryId Object memoryId, String query) {
        logger.info("searchUnified memoryId={}, query={}, kbIds={}, graphIds={}", memoryId, query, kbIds, graphIds);
        try {
            if (memoryId == null) {
                return "检索异常:memoryId为空";
            }
            if (StringUtil.isBlank(query)) {
                return "检索异常:搜索关键词不能为空";
            }
            if (CollectionUtil.isEmpty(kbIds) || CollectionUtil.isEmpty(graphIds)) {
                return "检索异常:当前Agent未同时关联知识库与知识图谱";
            }
            String question = query.replaceAll("\\n", "").trim();
            List<String> triplets = new ArrayList<>();
            ResultData<List<String>> kgRetrieval = kgRetrieve.retrieve(question, graphIds);
            if (kgRetrieval.getCode() == ResultData.OK && CollectionUtil.isNotEmpty(kgRetrieval.getData())) {
                triplets = kgRetrieval.getData();
            }
            List<String> contents = new ArrayList<>();
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setId(kbIds.get(0));
            KnowledgeResult knowledge = knowledgeDao.queryKnowledge(knowledgeQuery);
            if (knowledge != null) {
                RetrieveResult kbRetrieval = kbRetrieve.retrieve(question, kbIds, knowledge);
                List<String> relevantDocs = kbRetrieval.getContents();
                if (CollectionUtil.isNotEmpty(relevantDocs)) {
                    contents = relevantDocs;
                }
                List<Long> references = kbRetrieval.getReferences();
                if (CollectionUtil.isNotEmpty(references)) {
                    knowledgeSearchTool.putReferences(memoryId, references);
                }
            }
            boolean hasTriplets = CollectionUtil.isNotEmpty(triplets);
            boolean hasContents = CollectionUtil.isNotEmpty(contents);
            if (!hasTriplets && !hasContents) {
                return "根据当前知识库与知识图谱，无法找到与您的问题相关的内容。";
            }
            StringBuilder answer = new StringBuilder();
            if (hasTriplets) {
                answer.append("【知识图谱关系，共 ").append(triplets.size()).append(" 条】\n\n");
                String tripletText = String.join("\n", triplets);
                answer.append(tripletText).append("\n\n");
            }
            if (hasContents) {
                answer.append("【知识库内容，共 ").append(contents.size()).append(" 条】\n\n");
                String contentText = String.join("\n\n", contents);
                answer.append(contentText).append("\n\n");
            }
            answer.append("【检索结束。请基于以上内容回答，不要再次调用本工具】");
            logger.info("searchUnified triplets size={}, contents size={}", triplets.size(), contents.size());
            return answer.toString();
        } catch (Exception e) {
            logger.error("searchUnified error", e);
            return "抱歉，统一知识检索过程中出现异常";
        }
    }
}