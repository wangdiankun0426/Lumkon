package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.workflow.config.RetryConfig;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.manage.sys.IMessageService;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfInstanceNodeDao;
import com.lumkon.workflow.engine.DagExecutor;
import com.lumkon.workflow.engine.RetryStrategy;
import com.lumkon.workflow.engine.TimeoutStrategy;
import com.lumkon.workflow.engine.executor.IWfNodeExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 17:00:00
 * DAG执行引擎的确定性链路追踪id绑定与清理测试
 */
public class DagExecutorTest {
    private static final String DAG_JSON = "{\"nodes\":[{\"id\":\"n1\",\"type\":\"probe\",\"name\":\"探针节点\",\"config\":{}}],\"sequences\":[]}";

    private DagExecutor dagExecutor;
    private DagTraceProbeExecutor probeExecutor;
    private WfInstanceDao instanceDao;

    @BeforeEach
    void setUp() throws Exception {
        dagExecutor = new DagExecutor();
        probeExecutor = new DagTraceProbeExecutor();
        WfInstanceNodeDao instanceNodeDao = mock(WfInstanceNodeDao.class);
        instanceDao = mock(WfInstanceDao.class);
        RetryStrategy retryStrategy = mock(RetryStrategy.class);
        TimeoutStrategy timeoutStrategy = mock(TimeoutStrategy.class);
        IMessageService messageService = mock(IMessageService.class);
        when(retryStrategy.executeWithRetry(any(Callable.class), any(RetryConfig.class))).thenAnswer(invocation -> {
            Callable<Object> action = invocation.getArgument(0);
            return action.call();
        });
        when(timeoutStrategy.executeWithTimeout(any(Callable.class), any(Long.class))).thenAnswer(invocation -> {
            Callable<Object> action = invocation.getArgument(0);
            return action.call();
        });
        List<IWfNodeExecutor> executorList = List.of(probeExecutor);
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
     * 验证节点执行期MDC追踪id为wf加实例id的确定性值，执行成功结束后追踪id已清理
     */
    @Test
    void shouldBindInstanceTraceIdDuringExecution() {
        BaseContext context = this.createContext(9L);
        dagExecutor.execute(context, DAG_JSON);
        assertEquals("wf9", probeExecutor.getCapturedTrackId());
        assertNull(TraceLogUtil.getTrackId());
        ArgumentCaptor<WfInstance> instanceCaptor = ArgumentCaptor.forClass(WfInstance.class);
        verify(instanceDao).updateDBById(instanceCaptor.capture());
        WfInstance instance = instanceCaptor.getValue();
        assertEquals(WorkflowInstanceStatusEnum.SUCCESS.getValue(), instance.getStatus());
    }

    /**
     * 验证节点执行失败提前返回时实例置为失败且MDC追踪id同样被清理，不泄漏到复用线程
     */
    @Test
    void shouldClearTraceIdOnNodeFailure() {
        probeExecutor.setFail(true);
        BaseContext context = this.createContext(9L);
        dagExecutor.execute(context, DAG_JSON);
        assertEquals("wf9", probeExecutor.getCapturedTrackId());
        assertNull(TraceLogUtil.getTrackId());
        ArgumentCaptor<WfInstance> instanceCaptor = ArgumentCaptor.forClass(WfInstance.class);
        verify(instanceDao).updateDBById(instanceCaptor.capture());
        WfInstance instance = instanceCaptor.getValue();
        assertEquals(WorkflowInstanceStatusEnum.FAILED.getValue(), instance.getStatus());
        assertTrue(instance.getErrorMsg().contains("probe failed"));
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
}