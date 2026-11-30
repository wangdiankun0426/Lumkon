package com.lumkon.workflow.engine.executor;

import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.tools.WorkflowExecutionRegistry;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.bean.llm.holder.ModelUsageSceneHolder;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-26 17:00:00
 * Agent任务节点执行器：调用AgentFactory执行智能体任务
 */
@Component
public class AgentTaskExecutor extends BaseService implements IWfNodeExecutor {
    private static final Logger logger = LoggerFactory.getLogger(AgentTaskExecutor.class);

    @Autowired
    private AgentFactory agentFactory;
    @Autowired
    private AgentToolGuard agentToolGuard;
    @Autowired
    private WorkflowExecutionRegistry workflowExecutionRegistry;

    /**
     * 节点类型
     * @return
     */
    @Override
    public String getNodeType() {
        return WorkflowTemplateTypeEnum.AGENT_TASK.getValue();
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
        Map<String, String> output = new HashMap<>();
        if (config == null) {
            throw new IllegalArgumentException(ErrorCodeEnum.INVALID_PARAM.getDesc());
        }
        Long agentId = MapUtil.getLongVal(config, "agentId");
        if (agentId == null) {
            throw new IllegalArgumentException("Agent节点未配置Agent");
        }
        String taskCode = MapUtil.getStringVal(config, "task");
        String task = super.generateFlowValue(taskCode, null, valueMap, showValueMap, input);
        if (StringUtil.isBlank(task)) {
            throw new IllegalArgumentException("Agent节点任务描述解析失败");
        }
        String memoryIdCode = MapUtil.getStringVal(config, "memoryId");
        String memoryId = null;
        if (StringUtil.isNotBlank(memoryIdCode)) {
            memoryId = super.generateFlowValue(memoryIdCode, null, valueMap, showValueMap, input);
        }
        Object effectiveMemoryId = nodeId;
        if (StringUtil.isNotBlank(memoryId)) {
            effectiveMemoryId = memoryId;
        }
        ModelUsageSceneHolder.push(ModelUsageSceneEnum.WORKFLOW_AGENT);
        try {
            IAgent agent = agentFactory.build(agentId);
            if (agent == null) {
                throw new IllegalArgumentException("Agent构建失败: " + agentId);
            }
            agentToolGuard.reset(effectiveMemoryId);
            workflowExecutionRegistry.startTurn(effectiveMemoryId, null);
            String response = agent.chat(effectiveMemoryId, task);
            if (StringUtil.isBlank(response)) {
                response = "";
            }
            output.put(nodeId + "text", response);
            output.put(nodeId + "result", response);
            boolean validJson = JsonUtil.isValidJson(response);
            if (validJson) {
                HashMap<String, Object> map = JsonUtil.toObject(response, HashMap.class);
                if (map != null) {
                    for (Map.Entry<String, Object> entry : map.entrySet()) {
                        String key = entry.getKey();
                        Object value = entry.getValue();
                        output.put(nodeId + key, String.valueOf(value));
                    }
                }
            }
            logger.info("agent node executed, agentId={}, taskLength={}", agentId, task.length());
        } catch (Exception e) {
            logger.error("agent execution failed, agentId={}", agentId, e);
            throw new RuntimeException("Agent执行失败: " + e.getMessage(), e);
        } finally {
            agentToolGuard.reset(effectiveMemoryId);
            workflowExecutionRegistry.clearTurn(effectiveMemoryId);
            ModelUsageSceneHolder.pop();
        }
        return output;
    }
}
