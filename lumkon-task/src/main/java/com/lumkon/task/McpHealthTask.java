package com.lumkon.task;

import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.bean.llm.query.McpQuery;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ModelHealthStatusEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.mcp.McpClientManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 18:00:00
 * MCP服务健康定时探活任务，探活结果落库供面板展示，健康翻转时清理失效客户端与Agent缓存
 */
@Service
public class McpHealthTask {
    private static final Logger logger = LoggerFactory.getLogger(McpHealthTask.class);
    private static final long PROBE_INTERVAL_MS = 300000L;
    private static final long PROBE_INITIAL_DELAY_MS = 60000L;
    @Autowired
    private McpDao mcpDao;
    @Autowired
    private McpClientManager mcpClientManager;
    @Autowired
    private AgentFactory agentFactory;

    /**
     * 周期探活全部启用MCP服务并更新健康状态
     */
    @Scheduled(fixedDelay = PROBE_INTERVAL_MS, initialDelay = PROBE_INITIAL_DELAY_MS)
    public void probeAllMcpServers() {
        McpQuery query = new McpQuery();
        query.setStatus(StatusEnum.NORMAL.getValue());
        query.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        query.setPage(false);
        List<Mcp> mcpList = mcpDao.queryMcpConfigList(query);
        if (CollectionUtil.isEmpty(mcpList)) {
            return;
        }
        for (Mcp mcp : mcpList) {
            try {
                this.probeAndUpdate(mcp);
            } catch (RuntimeException e) {
                Long mcpId = mcp.getId();
                String errorMessage = e.getMessage();
                logger.warn("mcp probe round error, mcpId={}, errMsg={}", mcpId, errorMessage);
            }
        }
    }

    /**
     * 探活单个MCP服务并落库，健康翻转时断开缓存客户端并清Agent缓存
     * @param mcp MCP服务配置
     */
    private void probeAndUpdate(Mcp mcp) {
        if (mcp == null || mcp.getId() == null) {
            return;
        }
        Long mcpId = mcp.getId();
        String errorMessage = mcpClientManager.probeServer(mcp);
        Integer currentHealth = mcp.getHealthStatus();
        Integer targetHealth;
        if (errorMessage == null) {
            targetHealth = ModelHealthStatusEnum.NORMAL.getValue();
        } else {
            targetHealth = ModelHealthStatusEnum.ABNORMAL.getValue();
        }
        Mcp health = new Mcp();
        health.setId(mcpId);
        health.setHealthStatus(targetHealth);
        Timestamp now = new Timestamp(System.currentTimeMillis());
        health.setLastCheckDt(now);
        health.setLastError(errorMessage);
        int count = mcpDao.updateMcpHealthDB(health);
        if (count < 1) {
            logger.warn("mcp health update skipped, mcpId={}", mcpId);
            return;
        }
        if (!targetHealth.equals(currentHealth)) {
            mcpClientManager.disconnect(mcpId);
            agentFactory.clearAllAgentCache();
            logger.info("mcp health flipped, mcpId={}, healthStatus={}", mcpId, targetHealth);
        }
    }
}
