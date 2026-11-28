package com.lumkon.dao.monitor;

import com.lumkon.common.bean.monitor.entity.MonitorDegradeSnapshot;
import com.lumkon.common.bean.monitor.query.MonitorSnapshotQuery;
import com.lumkon.common.bean.monitor.result.MonitorDegradeStatResult;
import com.lumkon.common.bean.monitor.result.MonitorDegradeTrendResult;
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
 * @since 2026-11-20 10:00:00
 * 降级监控快照DAO
 */
public interface MonitorDegradeSnapshotDao extends BaseDao<MonitorDegradeSnapshot> {

    /**
     * 查询降级点位聚合统计，按降级次数倒排
     * @param query 查询参数
     * @return 点位统计
     */
    List<MonitorDegradeStatResult> queryDegradePointStats(MonitorSnapshotQuery query);

    /**
     * 查询降级分钟趋势
     * @param query 查询参数
     * @return 分钟趋势
     */
    List<MonitorDegradeTrendResult> queryDegradeTrend(MonitorSnapshotQuery query);

    /**
     * 物理删除过期快照
     * @param expireTime 过期时间界限
     * @return 删除条数
     */
    int deleteDegradeExpired(@Param("expireTime") Date expireTime);
}
