package com.lumkon.kb.eval;

import com.lumkon.common.bean.kb.entity.KbEvalRun;
import com.lumkon.common.bean.kb.entity.KbEvalRunItem;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.enums.EvalRunStatusEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.kb.KbEvalRunDao;
import com.lumkon.dao.kb.KbEvalRunItemDao;
import com.lumkon.kb.retrieve.KbRetrieve;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评估异步执行器，逐题召回计算命中率与MRR
 */
@Service
public class KbEvalRunner {
    private final static Logger logger = LoggerFactory.getLogger(KbEvalRunner.class);
    @Autowired
    private KbRetrieve kbRetrieve;
    @Autowired
    private KbEvalRunDao kbEvalRunDao;
    @Autowired
    private KbEvalRunItemDao kbEvalRunItemDao;

    /**
     * 异步执行评估，逐题落明细并汇总指标
     * @param runId 运行id
     * @param items 题目列表
     * @param kbIds 知识库id列表
     * @param knowledge 知识库配置
     */
    @Async("asyncTaskExecutor")
    public void execute(Long runId, List<KbEvalItemResult> items, List<Long> kbIds, KnowledgeResult knowledge) {
        if (runId == null || CollectionUtil.isEmpty(items)) {
            logger.warn("evalRun skipped, runId={}", runId);
            return;
        }
        TraceLogUtil.generateTrackId("eval" + runId);
        long startMillis = System.currentTimeMillis();
        try {
            int hitCount = 0;
            double rrSum = 0.0;
            for (KbEvalItemResult item : items) {
                KbEvalRunItem runItem = new KbEvalRunItem();
                runItem.setRunId(runId);
                runItem.setQuestion(item.getQuestion());
                runItem.setExpectDocIds(item.getExpectDocIds());
                runItem.setHit(0);
                runItem.setRr(0.0);
                try {
                    List<Long> ranking = kbRetrieve.retrieveDocRanking(item.getQuestion(), kbIds, knowledge);
                    String retrievedDocIds = this.joinDocIds(ranking);
                    runItem.setRetrievedDocIds(retrievedDocIds);
                    Set<Long> expectIds = this.parseDocIds(item.getExpectDocIds());
                    int firstHitRank = this.findFirstHitRank(ranking, expectIds);
                    if (firstHitRank > 0) {
                        runItem.setHit(1);
                        runItem.setFirstHitRank(firstHitRank);
                        double rr = this.round4(1.0 / firstHitRank);
                        runItem.setRr(rr);
                        rrSum += rr;
                        hitCount++;
                    }
                } catch (Exception e) {
                    logger.error("evalItem retrieve error, runId={}, question={}", runId, item.getQuestion(), e);
                    String errorMsg = this.truncateErrorMsg(e.getMessage());
                    runItem.setErrorMsg(errorMsg);
                }
                kbEvalRunItemDao.insertDB(runItem);
                KbEvalRun progress = new KbEvalRun();
                progress.setId(runId);
                progress.setHitCount(hitCount);
                kbEvalRunDao.updateDBById(progress);
            }
            int total = items.size();
            double hitRate = this.round4(hitCount * 1.0 / total);
            double mrr = this.round4(rrSum / total);
            long durationMs = System.currentTimeMillis() - startMillis;
            KbEvalRun finish = new KbEvalRun();
            finish.setId(runId);
            finish.setStatus(EvalRunStatusEnum.SUCCESS.getValue());
            finish.setHitCount(hitCount);
            finish.setHitRate(hitRate);
            finish.setMrr(mrr);
            finish.setDurationMs(durationMs);
            kbEvalRunDao.updateDBById(finish);
            logger.info("evalRun finished, runId={}, total={}, hitCount={}, hitRate={}, mrr={}", runId, total, hitCount, hitRate, mrr);
        } catch (Exception e) {
            logger.error("evalRun error, runId={}", runId, e);
            long durationMs = System.currentTimeMillis() - startMillis;
            String errorMsg = this.truncateErrorMsg(e.getMessage());
            KbEvalRun failed = new KbEvalRun();
            failed.setId(runId);
            failed.setStatus(EvalRunStatusEnum.FAILED.getValue());
            failed.setErrorMsg(errorMsg);
            failed.setDurationMs(durationMs);
            kbEvalRunDao.updateDBById(failed);
        } finally {
            TraceLogUtil.removeTrackId();
        }
    }

    /**
     * 查找首个命中排名
     * @param ranking 排名文档id列表
     * @param expectIds 期望文档id集合
     * @return 首个命中排名，未命中返回0
     */
    private int findFirstHitRank(List<Long> ranking, Set<Long> expectIds) {
        if (CollectionUtil.isEmpty(ranking) || CollectionUtil.isEmpty(expectIds)) {
            return 0;
        }
        for (int i = 0; i < ranking.size(); i++) {
            Long docId = ranking.get(i);
            if (expectIds.contains(docId)) {
                return i + 1;
            }
        }
        return 0;
    }

    /**
     * 解析逗号分隔的文档id串
     * @param docIds 文档id串
     * @return 文档id集合
     */
    private Set<Long> parseDocIds(String docIds) {
        Set<Long> idSet = new HashSet<>();
        if (StringUtil.isBlank(docIds)) {
            return idSet;
        }
        String[] parts = docIds.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (StringUtil.isBlank(trimmed)) {
                continue;
            }
            Long id = Long.parseLong(trimmed);
            idSet.add(id);
        }
        return idSet;
    }

    /**
     * 拼接文档id排名列表
     * @param docIds 文档id列表
     * @return 逗号分隔串
     */
    private String joinDocIds(List<Long> docIds) {
        if (CollectionUtil.isEmpty(docIds)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (Long docId : docIds) {
            String text = String.valueOf(docId);
            parts.add(text);
        }
        return String.join(",", parts);
    }

    /**
     * 指标保留四位小数
     * @param value 原始值
     * @return 四位小数值
     */
    private double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }

    /**
     * 截断错误信息
     * @param errorMsg 原始错误信息
     * @return 截断后的错误信息
     */
    private String truncateErrorMsg(String errorMsg) {
        if (StringUtil.isBlank(errorMsg)) {
            return "评估执行异常";
        }
        if (errorMsg.length() > 500) {
            return errorMsg.substring(0, 500);
        }
        return errorMsg;
    }
}