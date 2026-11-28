package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.enums.ModelHealthStatusEnum;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.mcp.McpHealthClientListener;
import dev.langchain4j.mcp.client.McpCallContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * MCP客户端健康监听器的即时标异常与工具变更清理测试
 */
public class McpHealthClientListenerTest {
    private McpDao mcpDao;
    private AgentFactory agentFactory;
    private McpCallContext callContext;
    private McpHealthClientListener listener;

    @BeforeEach
    void setUp() {
        mcpDao = mock(McpDao.class);
        agentFactory = mock(AgentFactory.class);
        callContext = mock(McpCallContext.class);
        listener = new McpHealthClientListener(1L, mcpDao, agentFactory);
    }

    /**
     * 验证工具执行传输异常即时标异常落库，健康状态、错误前缀与探活时间齐全
     */
    @Test
    void shouldMarkAbnormalOnToolError() {
        RuntimeException error = new RuntimeException("connection reset");
        listener.onExecuteToolError(callContext, error);
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao).updateMcpHealthDB(healthCaptor.capture());
        Mcp health = healthCaptor.getValue();
        assertEquals(1L, health.getId());
        assertEquals(ModelHealthStatusEnum.ABNORMAL.getValue(), health.getHealthStatus());
        assertEquals("工具执行失败: connection reset", health.getLastError());
        assertNotNull(health.getLastCheckDt());
    }

    /**
     * 验证初始化、工具列表、心跳三类传输失败各自标异常并携带对应错误前缀
     */
    @Test
    void shouldMarkAbnormalOnOtherTransportErrors() {
        McpHealthClientListener initListener = new McpHealthClientListener(1L, mcpDao, agentFactory);
        initListener.onInitializeError(callContext, new RuntimeException("init timeout"));
        McpHealthClientListener toolsListener = new McpHealthClientListener(2L, mcpDao, agentFactory);
        toolsListener.onToolsListError(callContext, new RuntimeException("list fail"));
        McpHealthClientListener pingListener = new McpHealthClientListener(3L, mcpDao, agentFactory);
        pingListener.onPingError(callContext, new RuntimeException("ping fail"));
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao, times(3)).updateMcpHealthDB(healthCaptor.capture());
        assertEquals("初始化失败: init timeout", healthCaptor.getAllValues().get(0).getLastError());
        assertEquals("工具列表获取失败: list fail", healthCaptor.getAllValues().get(1).getLastError());
        assertEquals("心跳失败: ping fail", healthCaptor.getAllValues().get(2).getLastError());
    }

    /**
     * 验证60秒限频窗口内连续失败只落库一次，避免写风暴
     */
    @Test
    void shouldThrottleRepeatedErrors() {
        listener.onExecuteToolError(callContext, new RuntimeException("first fail"));
        listener.onExecuteToolError(callContext, new RuntimeException("second fail"));
        listener.onPingError(callContext, new RuntimeException("ping fail"));
        verify(mcpDao, times(1)).updateMcpHealthDB(any(Mcp.class));
    }

    /**
     * 验证异常消息为空时取异常类名，超长消息截断到500字符
     */
    @Test
    void shouldNormalizeErrorMessage() {
        listener.onExecuteToolError(callContext, new RuntimeException());
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao).updateMcpHealthDB(healthCaptor.capture());
        Mcp health = healthCaptor.getValue();
        assertEquals("工具执行失败: RuntimeException", health.getLastError());
        McpHealthClientListener longListener = new McpHealthClientListener(2L, mcpDao, agentFactory);
        String longMessage = "x".repeat(600);
        longListener.onExecuteToolError(callContext, new RuntimeException(longMessage));
        ArgumentCaptor<Mcp> longCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao, times(2)).updateMcpHealthDB(longCaptor.capture());
        Mcp longHealth = longCaptor.getAllValues().get(1);
        assertEquals(500, longHealth.getLastError().length());
        assertTrue(longHealth.getLastError().startsWith("工具执行失败: "));
    }

    /**
     * 验证工具变更通知触发Agent缓存清理，cached agent持有的旧工具规格随之失效
     */
    @Test
    void shouldClearAgentCacheOnToolsListChanged() {
        listener.onNotificationToolsListChanged();
        verify(agentFactory).clearAllAgentCache();
    }

    /**
     * 验证健康落库异常不外泄，不影响MCP调用主链路
     */
    @Test
    void shouldSwallowDaoError() {
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenThrow(new RuntimeException("db down"));
        assertDoesNotThrow(() -> listener.onExecuteToolError(callContext, new RuntimeException("fail")));
    }

    /**
     * 验证Agent缓存清理异常不外泄，通知回调安全返回
     */
    @Test
    void shouldSwallowAgentCacheError() {
        doThrow(new RuntimeException("cache error")).when(agentFactory).clearAllAgentCache();
        assertDoesNotThrow(() -> listener.onNotificationToolsListChanged());
    }
}