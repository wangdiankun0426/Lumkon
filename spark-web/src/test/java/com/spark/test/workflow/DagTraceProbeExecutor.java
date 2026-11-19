package com.spark.test.workflow;

import com.spark.common.utils.TraceLogUtil;
import com.spark.workflow.engine.executor.IWfNodeExecutor;

import java.util.HashMap;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 17:00:00
 * DAG链路追踪探针执行器，记录执行期MDC追踪id供断言
 */
public class DagTraceProbeExecutor implements IWfNodeExecutor {

    /**
     * 执行期捕获的链路追踪id
     */
    private String capturedTrackId;

    /**
     * 是否模拟执行失败
     */
    private boolean fail;

    @Override
    public String getNodeType() {
        return "probe";
    }

    @Override
    public Map<String, String> execute(String nodeId, Map<String, Object> config, Map<String, String> input,
                                       Map<String, String> valueMap, Map<String, String> showValueMap) {
        this.capturedTrackId = TraceLogUtil.getTrackId();
        if (this.fail) {
            throw new RuntimeException("probe failed");
        }
        Map<String, String> output = new HashMap<>();
        output.put(nodeId + "text", "ok");
        return output;
    }

    /**
     * 获取执行期捕获的链路追踪id
     * @return 链路追踪id
     */
    public String getCapturedTrackId() {
        return capturedTrackId;
    }

    /**
     * 设置是否模拟执行失败
     * @param fail 是否失败
     */
    public void setFail(boolean fail) {
        this.fail = fail;
    }
}