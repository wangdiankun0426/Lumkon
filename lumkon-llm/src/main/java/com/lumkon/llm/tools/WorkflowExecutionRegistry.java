package com.lumkon.llm.tools;

import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 工作流工具对话执行登记器，关联用户消息与本轮工作流实例
 */
@Component
public class WorkflowExecutionRegistry {
    private static final Logger logger = LoggerFactory.getLogger(WorkflowExecutionRegistry.class);
    private final Map<Object, Long> sourceMessageMap = new ConcurrentHashMap<>();
    private final Map<Object, List<WfSyncResult>> executionMap = new ConcurrentHashMap<>();

    /**
     * 开始一轮对话并登记来源用户消息
     * @param memoryId 会话记忆id
     * @param sourceMessageId 来源用户消息id
     */
    public void startTurn(Object memoryId, Long sourceMessageId) {
        if (memoryId == null) {
            logger.warn("startTurn skipped, memoryId={}", memoryId);
            return;
        }
        if (sourceMessageId == null) {
            sourceMessageMap.remove(memoryId);
        } else {
            sourceMessageMap.put(memoryId, sourceMessageId);
        }
        executionMap.put(memoryId, new CopyOnWriteArrayList<>());
    }

    /**
     * 登记一次工作流执行结果
     * @param memoryId 会话记忆id
     * @param syncResult 工作流执行结果
     */
    public void record(Object memoryId, WfSyncResult syncResult) {
        if (memoryId == null) {
            logger.warn("record skipped, memoryId={}", memoryId);
            return;
        }
        if (syncResult == null) {
            logger.warn("record skipped, memoryId={}, syncResultNull={}", memoryId, true);
            return;
        }
        Long instanceId = syncResult.getInstanceId();
        if (instanceId == null) {
            logger.warn("record skipped, memoryId={}, instanceId={}", memoryId, instanceId);
            return;
        }
        List<WfSyncResult> executions = executionMap.computeIfAbsent(memoryId, key -> new CopyOnWriteArrayList<>());
        for (WfSyncResult execution : executions) {
            Long executedInstanceId = execution.getInstanceId();
            if (instanceId.equals(executedInstanceId)) {
                executions.remove(execution);
                break;
            }
        }
        executions.add(syncResult);
    }

    /**
     * 查询来源用户消息id
     * @param memoryId 会话记忆id
     * @return 来源用户消息id
     */
    public Long getSourceMessageId(Object memoryId) {
        if (memoryId == null) {
            return null;
        }
        return sourceMessageMap.get(memoryId);
    }

    /**
     * 查询本轮工作流执行结果
     * @param memoryId 会话记忆id
     * @return 工作流执行结果列表
     */
    public List<WfSyncResult> getExecutions(Object memoryId) {
        if (memoryId == null) {
            return new ArrayList<>();
        }
        List<WfSyncResult> executions = executionMap.get(memoryId);
        if (executions == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(executions);
    }

    /**
     * 提取工作流工具结果中的状态说明
     * @param toolResult 工具结果
     * @return 状态说明
     */
    public String describeResult(String toolResult) {
        if (StringUtil.isBlank(toolResult)) {
            return "工作流调用完成";
        }
        if (!JsonUtil.isValidJson(toolResult)) {
            return toolResult;
        }
        Map<String, Object> resultMap = JsonUtil.toMap(toolResult);
        String message = MapUtil.getStringVal(resultMap, "message");
        if (StringUtil.isBlank(message)) {
            return "工作流调用完成";
        }
        return message;
    }

    /**
     * 清理一轮对话的工作流执行上下文
     * @param memoryId 会话记忆id
     */
    public void clearTurn(Object memoryId) {
        if (memoryId == null) {
            logger.warn("clearTurn skipped, memoryId={}", memoryId);
            return;
        }
        sourceMessageMap.remove(memoryId);
        executionMap.remove(memoryId);
    }
}
