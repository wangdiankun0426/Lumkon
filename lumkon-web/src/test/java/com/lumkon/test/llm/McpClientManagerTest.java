package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.common.enums.McpTransportTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.llm.mcp.McpClientManager;
import com.lumkon.llm.security.LlmApiKeyCipher;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import dev.langchain4j.mcp.client.McpClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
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
 * @since 2026-11-20 11:00:00
 * MCP客户端管理器批量连接的降级计数测试
 */
public class McpClientManagerTest {
    private McpClientManager mcpClientManager;
    private LlmApiKeyCipher llmApiKeyCipher;
    private DegradeMetricsCollector degradeMetricsCollector;

    @BeforeEach
    void setUp() {
        mcpClientManager = new McpClientManager();
        llmApiKeyCipher = mock(LlmApiKeyCipher.class);
        degradeMetricsCollector = mock(DegradeMetricsCollector.class);
        ReflectionTestUtils.setField(mcpClientManager, "llmApiKeyCipher", llmApiKeyCipher);
        ReflectionTestUtils.setField(mcpClientManager, "degradeMetricsCollector", degradeMetricsCollector);
    }

    /**
     * 验证启用态服务器密钥为空跳过时计入降级样本
     */
    @Test
    void shouldCountSkipWhenSecretKeyBlank() {
        Mcp mcp = buildMcp(1L);
        mcp.setSecretKey(null);
        List<McpClient> clients = mcpClientManager.connectToServers(List.of(mcp));
        assertTrue(clients.isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.MCP_CONNECT_SKIP, true);
    }

    /**
     * 验证启用态服务器传输类型不支持跳过时计入降级样本
     */
    @Test
    void shouldCountSkipWhenTransportUnsupported() {
        Mcp mcp = buildMcp(1L);
        mcp.setTransport(99);
        List<McpClient> clients = mcpClientManager.connectToServers(List.of(mcp));
        assertTrue(clients.isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.MCP_CONNECT_SKIP, true);
    }

    /**
     * 验证停用服务器与空配置属有意跳过，不计入降级样本
     */
    @Test
    void shouldNotCountDisabledServer() {
        Mcp mcp = buildMcp(1L);
        mcp.setStatus(StatusEnum.ABNORMAL.getValue());
        List<Mcp> mcps = Arrays.asList(mcp, null);
        List<McpClient> clients = mcpClientManager.connectToServers(mcps);
        assertTrue(clients.isEmpty());
        verifyNoInteractions(degradeMetricsCollector);
    }

    /**
     * 验证连接成功计入成功样本并返回客户端
     */
    @Test
    void shouldCountSuccessWhenConnected() {
        McpClientManager spyManager = spy(mcpClientManager);
        Mcp mcp = buildMcp(1L);
        McpClient mcpClient = mock(McpClient.class);
        doReturn(mcpClient).when(spyManager).connectToServer(mcp);
        List<McpClient> clients = spyManager.connectToServers(List.of(mcp));
        assertEquals(1, clients.size());
        assertEquals(mcpClient, clients.get(0));
        verify(degradeMetricsCollector).record(DegradePointEnum.MCP_CONNECT_SKIP, false);
    }

    /**
     * 验证连接抛异常时计入降级样本并继续下一台，不中断批量连接
     */
    @Test
    void shouldCountSkipWhenConnectThrows() {
        McpClientManager spyManager = spy(mcpClientManager);
        Mcp mcp = buildMcp(1L);
        doThrow(new RuntimeException("connect fail")).when(spyManager).connectToServer(mcp);
        List<McpClient> clients = spyManager.connectToServers(List.of(mcp));
        assertTrue(clients.isEmpty());
        verify(degradeMetricsCollector).record(DegradePointEnum.MCP_CONNECT_SKIP, true);
    }

    /**
     * 验证探活配置缺失时返回错误消息不抛异常，null配置与无id配置均被守护拦截
     */
    @Test
    void shouldReturnErrorWhenProbeConfigMissing() {
        String nullError = mcpClientManager.probeServer(null);
        assertEquals("MCP服务配置不存在", nullError);
        String noIdError = mcpClientManager.probeServer(new Mcp());
        assertEquals("MCP服务配置不存在", noIdError);
    }

    /**
     * 验证探活过程抛异常时返回带前缀的错误消息不向上抛出，临时客户端不占用缓存
     */
    @Test
    void shouldProbeFailGracefullyAndKeepCacheEmpty() {
        when(llmApiKeyCipher.decrypt("encryptedKey")).thenThrow(new RuntimeException("decrypt fail"));
        Mcp mcp = buildMcp(1L);
        String errorMessage = mcpClientManager.probeServer(mcp);
        assertNotNull(errorMessage);
        assertTrue(errorMessage.startsWith("探活失败: "));
        Map<?, ?> clientCache = (Map<?, ?>) ReflectionTestUtils.getField(mcpClientManager, "clientCache");
        assertTrue(clientCache.isEmpty());
    }

    /**
     * 构造启用态HTTP传输的MCP服务器配置
     * @param id 服务器id
     * @return MCP服务器配置
     */
    private Mcp buildMcp(Long id) {
        Mcp mcp = new Mcp();
        mcp.setId(id);
        mcp.setName("测试服务器");
        mcp.setStatus(StatusEnum.NORMAL.getValue());
        mcp.setTransport(McpTransportTypeEnum.HTTP.getValue());
        mcp.setSecretKey("encryptedKey");
        mcp.setUrl("http://127.0.0.1:9000/mcp");
        return mcp;
    }
}
