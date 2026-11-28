package com.lumkon.workflow.engine.executor;

import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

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
 * 结束节点执行器：按输出声明解析变量生成工作流最终输出，未声明时保持输入透传
 */
@Component
public class EndEventExecutor extends BaseService implements IWfNodeExecutor {
    private static final Logger logger = LoggerFactory.getLogger(EndEventExecutor.class);

    /**
     * 节点类型
     * @return 结束事件类型
     */
    @Override
    public String getNodeType() {
        return WorkflowTemplateTypeEnum.END_EVENT.getValue();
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
        if (StringUtil.isBlank(nodeId)) {
            throw new IllegalArgumentException("结束节点id为空");
        }
        Map<String, String> safeInput = input == null ? new HashMap<>() : input;
        if (config == null) {
            return new HashMap<>(safeInput);
        }
        List<Map<String, Object>> outputs = JsonUtil.getMapList(config, "outputs");
        if (outputs == null || outputs.isEmpty()) {
            return new HashMap<>(safeInput);
        }
        Map<String, String> output = new HashMap<>();
        for (Map<String, Object> declared : outputs) {
            String key = MapUtil.getStringVal(declared, "key");
            if (StringUtil.isBlank(key)) {
                continue;
            }
            String valueRule = MapUtil.getStringVal(declared, "value");
            String value = super.generateFlowValue(valueRule, null, valueMap, showValueMap, safeInput);
            if (value == null) {
                logger.warn("end event output resolve failed, nodeId={}, key={}", nodeId, key);
                continue;
            }
            output.put(nodeId + key, value);
        }
        return output;
    }
}