package com.lumkon.kg.retrieve;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kg.entity.KgCommunity;
import com.lumkon.llm.retrieve.IKgCommunityRetriever;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.kg.store.KgCommunityVectorStore;
import com.lumkon.llm.model.error.ModelErrorClassifier;
import com.lumkon.llm.model.error.ModelInvocationException;
import com.lumkon.llm.trace.ModelTraceRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * 图谱社区报告召回服务，语义检索报告供综述类问题消费
 */
@Service
public class KgCommunityRetrieve implements IKgCommunityRetriever {
    private final static Logger logger = LoggerFactory.getLogger(KgCommunityRetrieve.class);
    /**
     * 语义召回社区报告数
     */
    private static final int MAX_REPORT_HIT = 3;
    @Autowired
    private KgCommunityVectorStore kgCommunityVectorStore;
    @Autowired
    private ModelTraceRecorder modelTraceRecorder;

    /**
     * 按问题语义检索社区报告，返回格式化报告文本
     * @param question 用户问题
     * @param graphIds 图谱 id 列表
     * @return 社区报告文本列表
     */
    @Override
    public ResultData<List<String>> retrieve(String question, List<Long> graphIds) {
        ResultData<List<String>> result = new ResultData<>();
        if (StringUtil.isBlank(question) || CollectionUtil.isEmpty(graphIds)) {
            result.setData(new ArrayList<>());
            result.setCode(ResultData.OK);
            return result;
        }
        long startMillis = System.currentTimeMillis();
        String errorType = null;
        List<String> reports = new ArrayList<>();
        try {
            List<KgCommunity> communities = kgCommunityVectorStore.semanticSearch(question, graphIds, MAX_REPORT_HIT);
            for (KgCommunity community : communities) {
                String report = this.formatReport(community);
                if (StringUtil.isNotBlank(report)) {
                    reports.add(report);
                }
            }
            logger.info("retrieve success, question={}, hit={}", question, reports.size());
        } catch (Exception e) {
            ModelInvocationException error = ModelErrorClassifier.wrap(e);
            errorType = error.getErrorType().name();
            logger.error("retrieve error, question={}", question, e);
        } finally {
            long latencyMs = System.currentTimeMillis() - startMillis;
            modelTraceRecorder.recordRetrieveSpan(ModelTraceRecorder.RETRIEVE_SOURCE_COMMUNITY, latencyMs, errorType);
        }
        result.setData(reports);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 格式化社区报告文本
     * @param community 社区报告
     * @return 报告文本
     */
    private String formatReport(KgCommunity community) {
        if (community == null || StringUtil.isBlank(community.getReport())) {
            return null;
        }
        String title = StringUtil.isBlank(community.getTitle()) ? "未命名社区" : community.getTitle();
        return "【社区：" + title + "】\n" + community.getReport();
    }
}