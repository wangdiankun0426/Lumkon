package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.workflow.config.RetryConfig;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.entity.WfInstanceNode;
import com.lumkon.common.bean.workflow.exception.HumanReviewRequiredException;
import com.lumkon.common.bean.workflow.query.WfInstanceNodeQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceNodeResult;
import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowNodeStatusEnum;
import com.lumkon.common.sys.IMessageService;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfInstanceNodeDao;
import com.lumkon.llm.model.error.ModelInvocationException;
import com.lumkon.workflow.engine.DagExecutor;
import com.lumkon.workflow.engine.RetryStrategy;
import com.lumkon.workflow.engine.TimeoutStrategy;
import com.lumkon.workflow.engine.executor.IWfNodeExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 21:30:00
 * DAG执行引擎节点错误处理三档策略测试
 */
public class DagExecutorErrorStrategyTest {
    private DagExecutor dagExecutor;
    private IWfNodeExecutor nodeExecutor;
    private WfInstanceDao instanceDao;
    private WfInstanceNodeDao instanceNodeDao;
    private TimeoutStrategy timeoutStrategy;
    private final Map<String, Long> nodeRunIds = new HashMap<>();
    private final List<WfInstanceNode> insertedRows = new ArrayList<>();
    private long nextRunId = 100L;

    @BeforeEach
    void setUp() throws Exception {
        dagExecutor = new DagExecutor();
        nodeExecutor = mock(IWfNodeExecutor.class);
        instanceDao = mock(WfInstanceDao.class);
        instanceNodeDao = mock(WfInstanceNodeDao.class);
        timeoutStrategy = mock(TimeoutStrategy.class);
        RetryStrategy retryStrategy = mock(RetryStrategy.class);
        IMessageService messageService = mock(IMessageService.class);
        when(nodeExecutor.getNodeType()).thenReturn("llmTask");
        when(retryStrategy.executeWithRetry(any(Callable.class), any(RetryConfig.class))).thenAnswer(invocation -> {
            Callable<Object> action = invocation.getArgument(0);
            return action.call();
        });
        when(timeoutStrategy.executeWithTimeout(any(Callable.class), any(Long.class))).thenAnswer(invocation -> {
            Callable<Object> action = invocation.getArgument(0);
            return action.call();
        });
        when(instanceNodeDao.insertDB(any(WfInstanceNode.class))).thenAnswer(invocation -> {
            WfInstanceNode row = invocation.getArgument(0);
            nextRunId += 1;
            row.setId(nextRunId);
            nodeRunIds.put(row.getNodeId(), nextRunId);
            insertedRows.add(row);
            return 1;
        });
        List<IWfNodeExecutor> executorList = List.of(nodeExecutor);
        ReflectionTestUtils.setField(dagExecutor, "instanceNodeDao", instanceNodeDao);
        ReflectionTestUtils.setField(dagExecutor, "instanceDao", instanceDao);
        ReflectionTestUtils.setField(dagExecutor, "executors", executorList);
        ReflectionTestUtils.setField(dagExecutor, "retryStrategy", retryStrategy);
        ReflectionTestUtils.setField(dagExecutor, "timeoutStrategy", timeoutStrategy);
        ReflectionTestUtils.setField(dagExecutor, "messageService", messageService);
    }

    @AfterEach
    void tearDown() {
        TraceLogUtil.removeTrackId();
    }

    /**
     * 验证未配置错误策略的节点失败时保持现状，节点置为失败且整条实例终止
     */
    @Test
    void shouldTerminateWithoutStrategy() {
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(new RuntimeException("模型调用失败"));
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildDefaultDagJson();
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.FAILED.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals(WorkflowNodeStatusEnum.FAILED.getValue(), nodeUpdate.getStatus());
        assertEquals("UNKNOWN", nodeUpdate.getErrorType());
        verify(nodeExecutor, never()).execute(eq("n2"), any(), any(), any(), any());
    }

    /**
     * 验证默认值策略节点失败后以配置键值与错误变量继续向下执行，下游能读到默认输出且实例最终成功
     */
    @Test
    void shouldContinueWithDefaultOutput() {
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(new RuntimeException("模型调用失败"));
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildDefaultDagJson();
        Map<String, Object> config = new HashMap<>();
        config.put("errorStrategy", "defaultValue");
        List<Map<String, Object>> defaultOutputs = new ArrayList<>();
        Map<String, Object> defaultOutput = new HashMap<>();
        defaultOutput.put("key", "text");
        defaultOutput.put("value", "兜底文本");
        defaultOutputs.add(defaultOutput);
        config.put("defaultOutputs", defaultOutputs);
        dagJson = this.replaceNodeConfig(dagJson, "n1", config);
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals(WorkflowNodeStatusEnum.FAILED_CONTINUED.getValue(), nodeUpdate.getStatus());
        Map<String, String> output = JsonUtil.parseMap(nodeUpdate.getOutputJson());
        assertEquals("兜底文本", output.get("n1text"));
        assertEquals("UNKNOWN", output.get("n1error_type"));
        assertTrue(output.get("n1error_message").contains("模型调用失败"));
        verify(nodeExecutor).execute(eq("n2"), any(), any(), any(), any());
        WfInstanceNode downstreamRow = this.findInsertedRow("n2");
        assertNotNull(downstreamRow);
        Map<String, String> downstreamInput = JsonUtil.parseMap(downstreamRow.getInputJson());
        assertEquals("兜底文本", downstreamInput.get("n1text"));
    }

    /**
     * 验证失败分支策略节点失败后走失败边而非终止，普通边目标被跳过且实例最终成功
     */
    @Test
    void shouldRouteToFailBranchOnFailure() {
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(new RuntimeException("模型调用失败"));
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildFailBranchDagJson();
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals(WorkflowNodeStatusEnum.FAILED_CONTINUED.getValue(), nodeUpdate.getStatus());
        verify(nodeExecutor, never()).execute(eq("n2"), any(), any(), any(), any());
        verify(nodeExecutor).execute(eq("n3"), any(), any(), any(), any());
        WfInstanceNode skippedRow = this.findInsertedRow("n2");
        assertNotNull(skippedRow);
        assertEquals(WorkflowNodeStatusEnum.SKIPPED.getValue(), skippedRow.getStatus());
    }

    /**
     * 验证失败分支下游节点输入携带error_type与error_message错误变量，限流异常分类与HA-02对齐为RATE_LIMIT
     */
    @Test
    void shouldExposeErrorVariablesToFailBranch() {
        ModelInvocationException rateLimitException = new ModelInvocationException(ModelErrorTypeEnum.RATE_LIMIT, 429, "too many requests", null, "请求过于频繁");
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(rateLimitException);
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildFailBranchDagJson();
        dagExecutor.execute(context, dagJson);
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals("RATE_LIMIT", nodeUpdate.getErrorType());
        WfInstanceNode downstreamRow = this.findInsertedRow("n3");
        assertNotNull(downstreamRow);
        Map<String, String> downstreamInput = JsonUtil.parseMap(downstreamRow.getInputJson());
        assertEquals("RATE_LIMIT", downstreamInput.get("n1error_type"));
        assertTrue(downstreamInput.get("n1error_message").contains("too many requests"));
    }

    /**
     * 验证节点执行超时经重试壳包装后错误类型仍按cause链归类为TIMEOUT
     */
    @Test
    void shouldClassifyTimeoutError() throws Exception {
        AtomicBoolean timeoutFired = new AtomicBoolean(false);
        when(timeoutStrategy.executeWithTimeout(any(Callable.class), any(Long.class))).thenAnswer(invocation -> {
            Callable<Object> action = invocation.getArgument(0);
            if (timeoutFired.compareAndSet(false, true)) {
                throw new TimeoutException("执行超时");
            }
            return action.call();
        });
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildFailBranchDagJson();
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals("TIMEOUT", nodeUpdate.getErrorType());
        assertEquals(WorkflowNodeStatusEnum.FAILED_CONTINUED.getValue(), nodeUpdate.getStatus());
    }

    /**
     * 验证失败分支策略节点成功时失败边按死路处理，失败边目标被跳过且普通路径正常执行
     */
    @Test
    void shouldSkipFailBranchOnSuccess() {
        Map<String, String> normalOutput = new HashMap<>();
        normalOutput.put("n1text", "正常输出");
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenReturn(normalOutput);
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildFailBranchDagJson();
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        verify(nodeExecutor).execute(eq("n2"), any(), any(), any(), any());
        verify(nodeExecutor, never()).execute(eq("n3"), any(), any(), any(), any());
        WfInstanceNode skippedRow = this.findInsertedRow("n3");
        assertNotNull(skippedRow);
        assertEquals(WorkflowNodeStatusEnum.SKIPPED.getValue(), skippedRow.getStatus());
    }

    /**
     * 验证人工审核挂起信号豁免错误策略，配置默认值策略的审核节点仍暂停实例等待审核而非继续执行
     */
    @Test
    void shouldExemptHumanReviewSuspension() {
        IWfNodeExecutor reviewExecutor = mock(IWfNodeExecutor.class);
        when(reviewExecutor.getNodeType()).thenReturn("humanReview");
        HumanReviewRequiredException reviewException = new HumanReviewRequiredException("n1", "请审核", "20");
        when(reviewExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(reviewException);
        List<IWfNodeExecutor> executorList = List.of(nodeExecutor, reviewExecutor);
        ReflectionTestUtils.setField(dagExecutor, "executors", executorList);
        Map<String, Object> config = new HashMap<>();
        config.put("errorStrategy", "defaultValue");
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildDefaultDagJson();
        dagJson = this.replaceNodeType(dagJson, "n1", "humanReview");
        dagJson = this.replaceNodeConfig(dagJson, "n1", config);
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.PAUSED.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals(WorkflowNodeStatusEnum.WAITING.getValue(), nodeUpdate.getStatus());
        verify(nodeExecutor, never()).execute(eq("n2"), any(), any(), any(), any());
    }

    /**
     * 验证重放恢复时失败继续节点不重新执行，按持久化输出重建变量空间且失败分支走向正确恢复
     */
    @Test
    void shouldReplayFailedContinuedNodeWithoutRerun() {
        List<WfInstanceNodeResult> replayRows = new ArrayList<>();
        WfInstanceNodeResult failedRow = new WfInstanceNodeResult();
        failedRow.setNodeId("n1");
        failedRow.setStatus(WorkflowNodeStatusEnum.FAILED_CONTINUED.getValue());
        Map<String, String> persistedOutput = new HashMap<>();
        persistedOutput.put("n1error_type", "RATE_LIMIT");
        persistedOutput.put("n1error_message", "限流");
        String persistedJson = JsonUtil.toString(persistedOutput);
        failedRow.setOutputJson(persistedJson);
        replayRows.add(failedRow);
        WfInstanceNodeResult skippedRow = new WfInstanceNodeResult();
        skippedRow.setNodeId("n2");
        skippedRow.setStatus(WorkflowNodeStatusEnum.SKIPPED.getValue());
        replayRows.add(skippedRow);
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(replayRows);
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildFailBranchDagJson();
        dagExecutor.resumeAsync(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        verify(nodeExecutor, never()).execute(eq("n1"), any(), any(), any(), any());
        verify(nodeExecutor).execute(eq("n3"), any(), any(), any(), any());
        WfInstanceNode downstreamRow = this.findInsertedRow("n3");
        assertNotNull(downstreamRow);
        Map<String, String> downstreamInput = JsonUtil.parseMap(downstreamRow.getInputJson());
        assertEquals("RATE_LIMIT", downstreamInput.get("n1error_type"));
    }

    /**
     * 验证重放恢复时默认值失败继续节点不重新执行，默认输出沿普通出边传递给下游
     */
    @Test
    void shouldReplayDefaultOutputNode() {
        List<WfInstanceNodeResult> replayRows = new ArrayList<>();
        WfInstanceNodeResult failedRow = new WfInstanceNodeResult();
        failedRow.setNodeId("n1");
        failedRow.setStatus(WorkflowNodeStatusEnum.FAILED_CONTINUED.getValue());
        Map<String, String> persistedOutput = new HashMap<>();
        persistedOutput.put("n1text", "兜底文本");
        String persistedJson = JsonUtil.toString(persistedOutput);
        failedRow.setOutputJson(persistedJson);
        replayRows.add(failedRow);
        when(instanceNodeDao.queryInstanceNodeList(any(WfInstanceNodeQuery.class))).thenReturn(replayRows);
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildDefaultDagJson();
        dagExecutor.resumeAsync(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
        verify(nodeExecutor, never()).execute(eq("n1"), any(), any(), any(), any());
        verify(nodeExecutor).execute(eq("n2"), any(), any(), any(), any());
        WfInstanceNode downstreamRow = this.findInsertedRow("n2");
        assertNotNull(downstreamRow);
        Map<String, String> downstreamInput = JsonUtil.parseMap(downstreamRow.getInputJson());
        assertEquals("兜底文本", downstreamInput.get("n1text"));
    }

    /**
     * 验证失败分支策略未标记任何失败边时兜底按终止处理，实例置为失败
     */
    @Test
    void shouldTerminateWhenFailEdgeMissing() {
        when(nodeExecutor.execute(eq("n1"), any(), any(), any(), any())).thenThrow(new RuntimeException("模型调用失败"));
        Map<String, Object> config = new HashMap<>();
        config.put("errorStrategy", "failBranch");
        BaseContext context = this.createContext(9L);
        String dagJson = this.buildDefaultDagJson();
        dagJson = this.replaceNodeConfig(dagJson, "n1", config);
        dagExecutor.execute(context, dagJson);
        WfInstance instance = this.captureInstanceUpdate();
        assertEquals(WorkflowInstanceStatusEnum.FAILED.getValue(), instance.getStatus());
        Long runId = nodeRunIds.get("n1");
        WfInstanceNode nodeUpdate = this.findNodeUpdate(runId);
        assertNotNull(nodeUpdate);
        assertEquals(WorkflowNodeStatusEnum.FAILED.getValue(), nodeUpdate.getStatus());
        verify(nodeExecutor, never()).execute(eq("n2"), any(), any(), any(), any());
    }

    /**
     * 构造携带工作流实例的执行上下文
     * @param instanceId 实例id
     * @return 执行上下文
     */
    private BaseContext createContext(Long instanceId) {
        WfInstance wfInstance = new WfInstance();
        wfInstance.setId(instanceId);
        BaseContext context = new BaseContext();
        context.putVal(WfInstance.class, wfInstance);
        return context;
    }

    /**
     * 构建默认值测试DAG，n1经普通边连n2再连结束节点
     * @return DAG定义JSON
     */
    private String buildDefaultDagJson() {
        Map<String, Object> n1 = this.buildNode("n1", "llmTask", new HashMap<>());
        Map<String, Object> n2 = this.buildNode("n2", "llmTask", new HashMap<>());
        Map<String, Object> n4 = this.buildNode("n4", "endEvent", new HashMap<>());
        List<Map<String, Object>> nodes = List.of(n1, n2, n4);
        Map<String, Object> s1 = this.buildEdge("s1", "n1", "n2", null);
        Map<String, Object> s3 = this.buildEdge("s3", "n2", "n4", null);
        List<Map<String, Object>> edges = List.of(s1, s3);
        return this.buildDagJson(nodes, edges);
    }

    /**
     * 构建失败分支测试DAG，n1普通边连n2、失败边连n3，两路汇合到结束节点
     * @return DAG定义JSON
     */
    private String buildFailBranchDagJson() {
        Map<String, Object> failConfig = new HashMap<>();
        failConfig.put("errorStrategy", "failBranch");
        Map<String, Object> n1 = this.buildNode("n1", "llmTask", failConfig);
        Map<String, Object> n2 = this.buildNode("n2", "llmTask", new HashMap<>());
        Map<String, Object> n3 = this.buildNode("n3", "llmTask", new HashMap<>());
        Map<String, Object> n4 = this.buildNode("n4", "endEvent", new HashMap<>());
        List<Map<String, Object>> nodes = List.of(n1, n2, n3, n4);
        Map<String, Object> s1 = this.buildEdge("s1", "n1", "n2", null);
        Map<String, Object> s2 = this.buildEdge("s2", "n1", "n3", "fail");
        Map<String, Object> s3 = this.buildEdge("s3", "n2", "n4", null);
        Map<String, Object> s4 = this.buildEdge("s4", "n3", "n4", null);
        List<Map<String, Object>> edges = List.of(s1, s2, s3, s4);
        return this.buildDagJson(nodes, edges);
    }

    /**
     * 构建节点定义
     * @param id 节点id
     * @param type 节点类型
     * @param config 节点配置
     * @return 节点定义
     */
    private Map<String, Object> buildNode(String id, String type, Map<String, Object> config) {
        Map<String, Object> node = new HashMap<>();
        node.put("id", id);
        node.put("type", type);
        node.put("name", id);
        node.put("config", config);
        return node;
    }

    /**
     * 构建连线定义
     * @param id 连线id
     * @param source 源节点id
     * @param target 目标节点id
     * @param branchType 分支标记
     * @return 连线定义
     */
    private Map<String, Object> buildEdge(String id, String source, String target, String branchType) {
        Map<String, Object> edge = new HashMap<>();
        edge.put("id", id);
        edge.put("source", source);
        edge.put("target", target);
        if (branchType != null) {
            edge.put("branchType", branchType);
        }
        return edge;
    }

    /**
     * 序列化DAG定义
     * @param nodes 节点列表
     * @param edges 连线列表
     * @return DAG定义JSON
     */
    private String buildDagJson(List<Map<String, Object>> nodes, List<Map<String, Object>> edges) {
        Map<String, Object> dag = new HashMap<>();
        dag.put("nodes", nodes);
        dag.put("sequences", edges);
        return JsonUtil.toString(dag);
    }

    /**
     * 替换DAG中指定节点的配置
     * @param dagJson DAG定义JSON
     * @param nodeId 节点id
     * @param config 新配置
     * @return 替换后的DAG定义JSON
     */
    private String replaceNodeConfig(String dagJson, String nodeId, Map<String, Object> config) {
        Map<String, Object> dag = JsonUtil.toMap(dagJson);
        List<Map<String, Object>> nodes = JsonUtil.getMapList(dag, "nodes");
        for (Map<String, Object> node : nodes) {
            if (nodeId.equals(node.get("id"))) {
                node.put("config", config);
            }
        }
        return JsonUtil.toString(dag);
    }

    /**
     * 替换DAG中指定节点的类型
     * @param dagJson DAG定义JSON
     * @param nodeId 节点id
     * @param type 新类型
     * @return 替换后的DAG定义JSON
     */
    private String replaceNodeType(String dagJson, String nodeId, String type) {
        Map<String, Object> dag = JsonUtil.toMap(dagJson);
        List<Map<String, Object>> nodes = JsonUtil.getMapList(dag, "nodes");
        for (Map<String, Object> node : nodes) {
            if (nodeId.equals(node.get("id"))) {
                node.put("type", type);
            }
        }
        return JsonUtil.toString(dag);
    }

    /**
     * 捕获实例最终状态更新
     * @return 实例更新对象
     */
    private WfInstance captureInstanceUpdate() {
        ArgumentCaptor<WfInstance> instanceCaptor = ArgumentCaptor.forClass(WfInstance.class);
        verify(instanceDao, atLeastOnce()).updateDBById(instanceCaptor.capture());
        List<WfInstance> updates = instanceCaptor.getAllValues();
        return updates.get(updates.size() - 1);
    }

    /**
     * 按运行记录id查找节点状态更新
     * @param runId 运行记录id
     * @return 节点更新对象，不存在返回null
     */
    private WfInstanceNode findNodeUpdate(Long runId) {
        ArgumentCaptor<WfInstanceNode> updateCaptor = ArgumentCaptor.forClass(WfInstanceNode.class);
        verify(instanceNodeDao, atLeastOnce()).updateDBById(updateCaptor.capture());
        List<WfInstanceNode> updates = updateCaptor.getAllValues();
        for (WfInstanceNode update : updates) {
            if (runId.equals(update.getId())) {
                return update;
            }
        }
        return null;
    }

    /**
     * 按节点id查找插入的运行记录
     * @param nodeId 节点id
     * @return 运行记录，不存在返回null
     */
    private WfInstanceNode findInsertedRow(String nodeId) {
        for (WfInstanceNode row : insertedRows) {
            if (nodeId.equals(row.getNodeId())) {
                return row;
            }
        }
        return null;
    }
}