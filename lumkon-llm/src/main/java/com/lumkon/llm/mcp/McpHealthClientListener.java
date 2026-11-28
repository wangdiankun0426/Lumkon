package com.lumkon.llm.mcp;

import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.enums.ModelHealthStatusEnum;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.llm.agent.AgentFactory;
import dev.langchain4j.mcp.client.McpCallContext;
import dev.langchain4j.mcp.client.McpClientListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Timestamp;
import java.util.concurrent.atomic.AtomicLong;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 15:00:00
 * MCP客户端健康监听器
 * 传输级失败即时标异常并限频落库，工具变更通知清Agent缓存；恢复与翻转清理仍由定时探活负责
 */
public class McpHealthClientListener implements McpClientListener {

    private final static Logger logger = LoggerFactory.getLogger(McpHealthClientListener.class);

    /**
     * 健康落库最小间隔毫秒，防止连续失败写风暴
     */
    private static final long WRITE_INTERVAL_MS = 60000L;

    /**
     * 错误信息最大长度
     */
    private static final int MAX_ERROR_LENGTH = 500;

    private final Long serverId;
    private final McpDao mcpDao;
    private final AgentFactory agentFactory;

    /**
     * 上次健康落库时间
     */
    private final AtomicLong lastHealthWriteMs = new AtomicLong(0L);

    public McpHealthClientListener(Long serverId, McpDao mcpDao, AgentFactory agentFactory) {
        this.serverId = serverId;
        this.mcpDao = mcpDao;
        this.agentFactory = agentFactory;
    }

    @Override
    public void onInitializeError(McpCallContext context, Throwable error) {
        this.markAbnormal("初始化失败: ", error);
    }

    @Override
    public void onExecuteToolError(McpCallContext context, Throwable error) {
        this.markAbnormal("工具执行失败: ", error);
    }

    @Override
    public void onToolsListError(McpCallContext context, Throwable error) {
        this.markAbnormal("工具列表获取失败: ", error);
    }

    @Override
    public void onPingError(McpCallContext context, Throwable error) {
        this.markAbnormal("心跳失败: ", error);
    }

    @Override
    public void onNotificationToolsListChanged() {
        try {
            agentFactory.clearAllAgentCache();
            logger.info("mcp tools list changed, agent cache cleared, serverId={}", serverId);
        } catch (Exception e) {
            logger.warn("mcp tools list changed clear agent cache error, serverId={}", serverId, e);
        }
    }

    /**
     * 限频标记服务异常并落库，落库失败不影响主链路
     * @param prefix 错误信息前缀
     * @param error 传输级异常
     */
    private void markAbnormal(String prefix, Throwable error) {
        long now = System.currentTimeMillis();
        long last = lastHealthWriteMs.get();
        if (now - last < WRITE_INTERVAL_MS) {
            return;
        }
        if (!lastHealthWriteMs.compareAndSet(last, now)) {
            return;
        }
        try {
            String message = null;
            if (error != null) {
                message = error.getMessage();
                if (message == null) {
                    message = error.getClass().getSimpleName();
                }
            }
            if (message == null) {
                message = "未知错误";
            }
            String lastError = prefix + message;
            if (lastError.length() > MAX_ERROR_LENGTH) {
                lastError = lastError.substring(0, MAX_ERROR_LENGTH);
            }
            Mcp health = new Mcp();
            health.setId(serverId);
            health.setHealthStatus(ModelHealthStatusEnum.ABNORMAL.getValue());
            health.setLastError(lastError);
            Timestamp checkDt = new Timestamp(now);
            health.setLastCheckDt(checkDt);
            mcpDao.updateMcpHealthDB(health);
            logger.warn("mcp marked abnormal by client listener, serverId={}, lastError={}", serverId, lastError);
        } catch (Exception e) {
            logger.warn("mcp mark abnormal error, serverId={}", serverId, e);
        }
    }
}