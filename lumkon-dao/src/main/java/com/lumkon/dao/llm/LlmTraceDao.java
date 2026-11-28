package com.lumkon.dao.llm;

import com.lumkon.common.bean.llm.entity.LlmTrace;
import com.lumkon.common.bean.llm.query.LlmTraceQuery;
import com.lumkon.common.bean.llm.result.LlmTraceResult;
import com.lumkon.common.bean.llm.result.LlmTraceSpanResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路span明细DAO，明细表只追加写，不提供单条insert，批量写入走insertBatch
 */
public interface LlmTraceDao extends BaseDao<LlmTrace> {

    /**
     * 批量新增span明细
     * @param list span明细
     * @return 新增条数
     */
    int insertBatch(@Param("list") List<LlmTrace> list);

    /**
     * 查询链路数量，按traceId分组计数，status按整条链路是否有失败span过滤
     * @param query 查询参数
     * @return 链路数量
     */
    int queryTraceCount(LlmTraceQuery query);

    /**
     * 查询链路聚合列表，按traceId分组汇总span数、耗时与token，status按整条链路是否有失败span过滤
     * @param query 查询参数
     * @return 链路聚合列表
     */
    List<LlmTraceResult> queryTraceList(LlmTraceQuery query);

    /**
     * 查询单条链路的全部span明细，按开始时间升序，status按单个span状态过滤，不分页
     * @param query 查询参数
     * @return span明细列表
     */
    List<LlmTraceSpanResult> queryTraceSpanList(LlmTraceQuery query);

    /**
     * 物理删除过期span明细
     * @param expireTime 过期时间界限
     * @return 删除条数
     */
    int deleteTraceExpired(@Param("expireTime") Date expireTime);
}
