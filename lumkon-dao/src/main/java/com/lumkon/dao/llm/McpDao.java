package com.lumkon.dao.llm;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.bean.llm.query.McpQuery;
import com.lumkon.common.bean.llm.result.McpResult;
import com.lumkon.dao.BaseDao;

import java.sql.Timestamp;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/07/19 15:20:00
 */
public interface McpDao extends BaseDao<Mcp> {

    /**
     * 插入数据
     * @param mcp 数据对象
     * @return 影响行数
     */
    @Override
    int insert(Mcp mcp);

    /**
     * 删除数据
     * @param mcp 数据对象
     * @return 影响行数
     */
    @Override
    int deleteById(Mcp mcp);

    /**
     * 修改数据
     * @param mcp 数据对象
     * @return 影响行数
     */
    @Override
    int updateById(Mcp mcp);

    /**
     * 查询数量
     * @param query 查询条件
     * @return 数量
     */
    int queryMcpCount(McpQuery query);

    /**
     * 查询列表
     * @param query 查询条件
     * @return 列表
     */
    List<McpResult> queryMcpList(McpQuery query);

    /**
     * 查询单条
     * @param query 查询条件
     * @return 单条数据
     */
    McpResult queryMcp(McpQuery query);

    /**
     * 查询单条运行时配置，包含独立密钥密文
     * @param query 查询条件
     * @return MCP配置
     */
    Mcp queryMcpConfig(McpQuery query);

    /**
     * 查询运行时配置列表，包含独立密钥密文
     * @param query 查询条件
     * @return MCP配置列表
     */
    List<Mcp> queryMcpConfigList(McpQuery query);

    /**
     * 更新探活健康结果，自动填充修改人和时间
     * @param mcp 数据对象，健康状态、探活时间、错误信息无条件覆盖，错误信息传null即清空
     * @return 更新条数
     */
    default int updateMcpHealthDB(Mcp mcp) {
        if (mcp == null) {
            return 0;
        }
        if (mcp.getId() == null) {
            return -1;
        }
        if (mcp.getUpdatedBy() == null) {
            Long updatedBy = SessionHolder.getCurrentUserId();
            mcp.setUpdatedBy(updatedBy);
        }
        if (mcp.getUpdatedDt() == null) {
            long updatedTime = System.currentTimeMillis();
            Timestamp updatedDt = new Timestamp(updatedTime);
            mcp.setUpdatedDt(updatedDt);
        }
        int count = updateMcpHealth(mcp);
        return count;
    }

    /**
     * 更新探活健康结果，健康状态、探活时间、错误信息无条件覆盖，错误信息传null即清空
     * @param mcp 数据对象
     * @return 更新条数
     */
    int updateMcpHealth(Mcp mcp);
}
