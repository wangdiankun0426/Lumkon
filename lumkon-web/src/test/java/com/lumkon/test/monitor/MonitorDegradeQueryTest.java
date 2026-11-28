package com.lumkon.test.monitor;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.monitor.query.MonitorSnapshotQuery;
import com.lumkon.common.bean.monitor.result.MonitorDegradeStatResult;
import com.lumkon.common.bean.monitor.result.MonitorDegradeTrendResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.monitor.MonitorDegradeSnapshotDao;
import com.lumkon.monitor.service.impl.MonitorServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * 降级监控查询服务的权限守护与点位名称补全测试
 */
public class MonitorDegradeQueryTest {
    private MonitorServiceImpl monitorService;
    private MonitorDegradeSnapshotDao degradeSnapshotDao;

    @BeforeEach
    void setUp() {
        monitorService = new MonitorServiceImpl();
        degradeSnapshotDao = mock(MonitorDegradeSnapshotDao.class);
        ReflectionTestUtils.setField(monitorService, "degradeSnapshotDao", degradeSnapshotDao);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证非站点管理员查询点位统计与趋势直接拒绝，不触达DAO
     */
    @Test
    void shouldRejectNonSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        MonitorSnapshotQuery query = new MonitorSnapshotQuery();
        ResultData<List<MonitorDegradeStatResult>> statResult = monitorService.queryDegradePointStats(query);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), statResult.getCode());
        ResultData<List<MonitorDegradeTrendResult>> trendResult = monitorService.queryDegradeTrend(query);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue().intValue(), trendResult.getCode());
        verifyNoInteractions(degradeSnapshotDao);
    }

    /**
     * 验证点位统计补全中文名称，未知点位保持空名，缺省时间范围补近一小时
     */
    @Test
    void shouldSupplyPointNameAndDefaultRange() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        MonitorDegradeStatResult knownStat = new MonitorDegradeStatResult();
        knownStat.setPoint("KB_RERANK_FALLBACK");
        MonitorDegradeStatResult unknownStat = new MonitorDegradeStatResult();
        unknownStat.setPoint("UNKNOWN_POINT");
        List<MonitorDegradeStatResult> stats = List.of(knownStat, unknownStat);
        when(degradeSnapshotDao.queryDegradePointStats(any())).thenReturn(stats);
        ResultData<List<MonitorDegradeStatResult>> result = monitorService.queryDegradePointStats(null);
        assertEquals(ResultData.OK, result.getCode());
        List<MonitorDegradeStatResult> rows = result.getData();
        assertEquals("重排失败回退原序", rows.get(0).getPointName());
        assertNull(rows.get(1).getPointName());
        ArgumentCaptor<MonitorSnapshotQuery> queryCaptor = ArgumentCaptor.forClass(MonitorSnapshotQuery.class);
        verify(degradeSnapshotDao).queryDegradePointStats(queryCaptor.capture());
        MonitorSnapshotQuery filledQuery = queryCaptor.getValue();
        assertTrue(StringUtil.isNotBlank(filledQuery.getStartTime()));
        assertTrue(StringUtil.isNotBlank(filledQuery.getEndTime()));
    }

    /**
     * 验证显式时间范围不被覆盖，趋势查询原样透传DAO结果
     */
    @Test
    void shouldKeepExplicitRangeForTrend() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        MonitorDegradeTrendResult trendRow = new MonitorDegradeTrendResult();
        List<MonitorDegradeTrendResult> trend = List.of(trendRow);
        when(degradeSnapshotDao.queryDegradeTrend(any())).thenReturn(trend);
        MonitorSnapshotQuery query = new MonitorSnapshotQuery();
        query.setStartTime("2026-11-20 00:00:00");
        query.setEndTime("2026-11-20 10:00:00");
        ResultData<List<MonitorDegradeTrendResult>> result = monitorService.queryDegradeTrend(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().size());
        assertEquals("2026-11-20 00:00:00", query.getStartTime());
        assertEquals("2026-11-20 10:00:00", query.getEndTime());
    }
}
