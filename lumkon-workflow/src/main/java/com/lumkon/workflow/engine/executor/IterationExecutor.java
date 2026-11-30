package com.lumkon.workflow.engine.executor;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.llm.runner.IWfSyncRunner;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 迭代节点执行器：解析数组变量逐项同步执行子工作流并聚合输出
 */
@Component
public class IterationExecutor extends BaseService implements IWfNodeExecutor {
    private static final Logger logger = LoggerFactory.getLogger(IterationExecutor.class);
    /**
     * 默认迭代上限
     */
    private static final int DEFAULT_MAX_ITERATIONS = 10;
    /**
     * 迭代上限天花板
     */
    private static final int MAX_ITERATIONS_LIMIT = 100;
    /**
     * 失败跳过策略
     */
    private static final String FAIL_STRATEGY_SKIP = "skip";
    /**
     * 懒加载打破同步执行器经DAG执行器回到自身的循环依赖
     */
    @Autowired
    @Lazy
    private IWfSyncRunner wfSyncRunner;

    /**
     * 节点类型
     * @return 迭代类型
     */
    @Override
    public String getNodeType() {
        return WorkflowTemplateTypeEnum.ITERATION.getValue();
    }

    /**
     * 执行节点
     * @param nodeId 节点id
     * @param config 节点配置
     * @param input 当前节点输入
     * @param valueMap 表单值
     * @param showValueMap 表单显示值
     * @return 节点输出
     */
    @Override
    public Map<String, String> execute(String nodeId, Map<String, Object> config, Map<String, String> input, Map<String, String> valueMap, Map<String, String> showValueMap) {
        if (config == null) {
            throw new IllegalArgumentException("迭代节点未配置");
        }
        Long templateId = MapUtil.getLongVal(config, "templateId", null);
        if (templateId == null) {
            throw new IllegalArgumentException("迭代节点未配置子工作流");
        }
        String itemsVar = MapUtil.getStringVal(config, "itemsVar");
        String itemsText = super.generateFlowValue(itemsVar, null, valueMap, showValueMap, input);
        List<String> items = this.parseItems(itemsText);
        int maxIterations = this.resolveMaxIterations(config);
        if (items.size() > maxIterations) {
            logger.warn("iteration items truncated, nodeId={}, total={}, maxIterations={}", nodeId, items.size(), maxIterations);
            items = items.subList(0, maxIterations);
        }
        String outputKey = MapUtil.getStringVal(config, "outputKey");
        String failStrategy = MapUtil.getStringVal(config, "failStrategy");
        boolean skipOnError = FAIL_STRATEGY_SKIP.equals(failStrategy);
        List<String> results = new ArrayList<>();
        int failedCount = 0;
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.WORKFLOW_ITERATION);
        try {
            for (String item : items) {
                ResultData<WfSyncResult> runResult = wfSyncRunner.runSync(templateId, item);
                if (runResult.getCode() != ResultData.OK) {
                    failedCount++;
                    String errorMsg = runResult.getMessage();
                    logger.warn("iteration item failed, nodeId={}, errMsg={}", nodeId, errorMsg);
                    if (!skipOnError) {
                        throw new RuntimeException("迭代第" + (results.size() + 1) + "项执行失败: " + errorMsg);
                    }
                    results.add("");
                    continue;
                }
                WfSyncResult syncResult = runResult.getData();
                String itemText = this.pickItemText(syncResult, outputKey);
                results.add(itemText);
            }
        } finally {
            ModelUsageSceneHolder.pop();
        }
        Map<String, String> output = new HashMap<>();
        String resultsJson = JsonUtil.toString(results);
        output.put(nodeId + "results", resultsJson);
        String countText = String.valueOf(results.size());
        output.put(nodeId + "count", countText);
        String joinedText = String.join("\n\n", results);
        output.put(nodeId + "text", joinedText);
        String failedText = String.valueOf(failedCount);
        output.put(nodeId + "failedCount", failedText);
        logger.info("iteration node executed, nodeId={}, count={}, failedCount={}", nodeId, results.size(), failedCount);
        return output;
    }

    /**
     * 解析数组文本，JSON数组优先否则按换行切分
     * @param itemsText 数组文本
     * @return 条目列表
     */
    private List<String> parseItems(String itemsText) {
        List<String> items = new ArrayList<>();
        if (StringUtil.isBlank(itemsText)) {
            return items;
        }
        String trimmed = itemsText.trim();
        if (trimmed.startsWith("[")) {
            List<String> parsed = JsonUtil.parseList(trimmed);
            if (parsed != null) {
                for (String item : parsed) {
                    if (StringUtil.isNotBlank(item)) {
                        items.add(item);
                    }
                }
                return items;
            }
        }
        String[] lines = trimmed.split("\n");
        for (String line : lines) {
            String item = line.trim();
            if (StringUtil.isNotBlank(item)) {
                items.add(item);
            }
        }
        return items;
    }

    /**
     * 解析迭代上限，未配置取默认值并封顶
     * @param config 节点配置
     * @return 迭代上限
     */
    private int resolveMaxIterations(Map<String, Object> config) {
        Integer configured = MapUtil.getIntegerVal(config, "maxIterations");
        if (configured == null || configured < 1) {
            return DEFAULT_MAX_ITERATIONS;
        }
        return Math.min(configured, MAX_ITERATIONS_LIMIT);
    }

    /**
     * 取单项输出文本，配置输出键时取对应键值否则取汇总文本
     * @param syncResult 子工作流执行结果
     * @param outputKey 输出键
     * @return 单项文本
     */
    private String pickItemText(WfSyncResult syncResult, String outputKey) {
        if (syncResult == null) {
            return "";
        }
        if (StringUtil.isNotBlank(outputKey)) {
            Map<String, String> outputs = syncResult.getOutputs();
            if (outputs != null) {
                String value = outputs.get(outputKey);
                if (value != null) {
                    return value;
                }
            }
        }
        String text = syncResult.getText();
        return text == null ? "" : text;
    }
}