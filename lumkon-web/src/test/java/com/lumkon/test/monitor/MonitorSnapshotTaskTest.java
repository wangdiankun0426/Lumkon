package com.lumkon.test.monitor;

import com.lumkon.common.bean.monitor.entity.MonitorDegradeSnapshot;
import com.lumkon.dao.monitor.MonitorDegradeSnapshotDao;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import com.lumkon.task.MonitorSnapshotTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 11:00:00
 * 监控快照定时采集任务的降级快照落库测试
 */
public class MonitorSnapshotTaskTest {
    private MonitorSnapshotTask monitorSnapshotTask;
    private DegradeMetricsCollector degradeMetricsCollector;
    private MonitorDegradeSnapshotDao degradeSnapshotDao;

    @BeforeEach
    void setUp() {
        monitorSnapshotTask = new MonitorSnapshotTask();
        degradeMetricsCollector = mock(DegradeMetricsCollector.class);
        degradeSnapshotDao = mock(MonitorDegradeSnapshotDao.class);
        ReflectionTestUtils.setField(monitorSnapshotTask, "degradeMetricsCollector", degradeMetricsCollector);
        ReflectionTestUtils.setField(monitorSnapshotTask, "degradeSnapshotDao", degradeSnapshotDao);
    }

    /**
     * 验证刷出的降级快照逐条走审计插入落库
     */
    @Test
    void shouldFlushAndInsertDegradeSnapshots() {
        MonitorDegradeSnapshot firstSnapshot = new MonitorDegradeSnapshot();
        firstSnapshot.setPoint("KB_QA_HIT");
        MonitorDegradeSnapshot secondSnapshot = new MonitorDegradeSnapshot();
        secondSnapshot.setPoint("KB_RERANK_FALLBACK");
        List<MonitorDegradeSnapshot> snapshotList = List.of(firstSnapshot, secondSnapshot);
        when(degradeMetricsCollector.flush("node1")).thenReturn(snapshotList);
        ReflectionTestUtils.invokeMethod(monitorSnapshotTask, "saveDegradeSnapshot", "node1");
        verify(degradeSnapshotDao).insertDB(firstSnapshot);
        verify(degradeSnapshotDao).insertDB(secondSnapshot);
    }

    /**
     * 验证刷出异常时吞掉异常不影响整轮快照采集，落库不被触发
     */
    @Test
    void shouldSwallowDegradeFlushError() {
        when(degradeMetricsCollector.flush("node1")).thenThrow(new RuntimeException("flush fail"));
        ReflectionTestUtils.invokeMethod(monitorSnapshotTask, "saveDegradeSnapshot", "node1");
        verify(degradeSnapshotDao, never()).insertDB(any());
    }
}
