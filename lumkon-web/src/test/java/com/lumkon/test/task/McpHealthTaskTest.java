package com.lumkon.test.task;

import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.bean.llm.query.McpQuery;
import com.lumkon.common.enums.ModelHealthStatusEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.mcp.McpClientManager;
import com.lumkon.task.McpHealthTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 19:00:00
 * MCP健康定时探活任务测试
 */
public class McpHealthTaskTest {
    private McpHealthTask mcpHealthTask;
    private McpDao mcpDao;
    private McpClientManager mcpClientManager;
    private AgentFactory agentFactory;

    @BeforeEach
    void setUp() {
        mcpHealthTask = new McpHealthTask();
        mcpDao = mock(McpDao.class);
        mcpClientManager = mock(McpClientManager.class);
        agentFactory = mock(AgentFactory.class);
        ReflectionTestUtils.setField(mcpHealthTask, "mcpDao", mcpDao);
        ReflectionTestUtils.setField(mcpHealthTask, "mcpClientManager", mcpClientManager);
        ReflectionTestUtils.setField(mcpHealthTask, "agentFactory", agentFactory);
    }

    /**
     * 验证健康由正常翻转为异常时落库异常状态与错误信息，并断开缓存客户端清理Agent缓存
     */
    @Test
    void shouldDisconnectAndClearCacheWhenHealthFlipsToAbnormal() {
        Mcp mcp = this.buildMcp(1L, ModelHealthStatusEnum.NORMAL.getValue());
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of(mcp));
        when(mcpClientManager.probeServer(mcp)).thenReturn("探活失败: connect timeout");
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenReturn(1);
        mcpHealthTask.probeAllMcpServers();
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao).updateMcpHealthDB(healthCaptor.capture());
        assertEquals(ModelHealthStatusEnum.ABNORMAL.getValue(), healthCaptor.getValue().getHealthStatus());
        assertEquals("探活失败: connect timeout", healthCaptor.getValue().getLastError());
        assertNotNull(healthCaptor.getValue().getLastCheckDt());
        verify(mcpClientManager).disconnect(1L);
        verify(agentFactory).clearAllAgentCache();
    }

    /**
     * 验证健康状态未变化时只刷新探活时间与错误信息，不断开客户端也不清Agent缓存
     */
    @Test
    void shouldNotClearCacheWhenHealthUnchanged() {
        Mcp mcp = this.buildMcp(1L, ModelHealthStatusEnum.ABNORMAL.getValue());
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of(mcp));
        when(mcpClientManager.probeServer(mcp)).thenReturn("探活失败: connect timeout");
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenReturn(1);
        mcpHealthTask.probeAllMcpServers();
        verify(mcpDao).updateMcpHealthDB(any(Mcp.class));
        verify(mcpClientManager, never()).disconnect(any());
        verify(agentFactory, never()).clearAllAgentCache();
    }

    /**
     * 验证健康由异常恢复正常时清空错误信息，并清缓存让Agent重建带全量工具
     */
    @Test
    void shouldClearErrorAndCacheWhenHealthRecovers() {
        Mcp mcp = this.buildMcp(1L, ModelHealthStatusEnum.ABNORMAL.getValue());
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of(mcp));
        when(mcpClientManager.probeServer(mcp)).thenReturn(null);
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenReturn(1);
        mcpHealthTask.probeAllMcpServers();
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao).updateMcpHealthDB(healthCaptor.capture());
        assertEquals(ModelHealthStatusEnum.NORMAL.getValue(), healthCaptor.getValue().getHealthStatus());
        assertNull(healthCaptor.getValue().getLastError());
        verify(mcpClientManager).disconnect(1L);
        verify(agentFactory).clearAllAgentCache();
    }

    /**
     * 验证单台探活抛运行时异常时本轮不中断，其余服务器继续探活落库
     */
    @Test
    void shouldContinueRoundWhenSingleProbeThrows() {
        Mcp failMcp = this.buildMcp(1L, ModelHealthStatusEnum.NORMAL.getValue());
        failMcp.setName("故障服务器");
        Mcp okMcp = this.buildMcp(2L, ModelHealthStatusEnum.NORMAL.getValue());
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of(failMcp, okMcp));
        when(mcpClientManager.probeServer(failMcp)).thenThrow(new RuntimeException("probe crash"));
        when(mcpClientManager.probeServer(okMcp)).thenReturn(null);
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenReturn(1);
        mcpHealthTask.probeAllMcpServers();
        ArgumentCaptor<Mcp> healthCaptor = ArgumentCaptor.forClass(Mcp.class);
        verify(mcpDao, times(1)).updateMcpHealthDB(healthCaptor.capture());
        assertEquals(2L, healthCaptor.getValue().getId());
    }

    /**
     * 验证健康落库失败时跳过缓存清理，避免数据库未更新却断开可用客户端
     */
    @Test
    void shouldSkipCacheClearWhenHealthUpdateFails() {
        Mcp mcp = this.buildMcp(1L, ModelHealthStatusEnum.NORMAL.getValue());
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of(mcp));
        when(mcpClientManager.probeServer(mcp)).thenReturn("探活失败: connect timeout");
        when(mcpDao.updateMcpHealthDB(any(Mcp.class))).thenReturn(0);
        mcpHealthTask.probeAllMcpServers();
        verify(mcpClientManager, never()).disconnect(any());
        verify(agentFactory, never()).clearAllAgentCache();
    }

    /**
     * 验证无启用MCP服务时本轮直接结束，不触发探活与缓存操作
     */
    @Test
    void shouldDoNothingWhenNoEnabledMcp() {
        when(mcpDao.queryMcpConfigList(any(McpQuery.class))).thenReturn(List.of());
        mcpHealthTask.probeAllMcpServers();
        verifyNoInteractions(mcpClientManager);
        verifyNoInteractions(agentFactory);
    }

    /**
     * 构造启用态MCP服务器配置
     * @param id 服务器id
     * @param healthStatus 当前健康状态
     * @return MCP服务器配置
     */
    private Mcp buildMcp(Long id, Integer healthStatus) {
        Mcp mcp = new Mcp();
        mcp.setId(id);
        mcp.setName("测试服务器");
        mcp.setStatus(StatusEnum.NORMAL.getValue());
        mcp.setHealthStatus(healthStatus);
        return mcp;
    }
}