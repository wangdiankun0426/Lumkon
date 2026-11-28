package com.lumkon.test.monitor;

import com.lumkon.dao.monitor.MonitorApiSnapshotDao;
import com.lumkon.dao.monitor.MonitorDegradeSnapshotDao;
import com.lumkon.dao.monitor.MonitorDruidSnapshotDao;
import com.lumkon.dao.monitor.MonitorHostSnapshotDao;
import com.lumkon.dao.monitor.MonitorMqSnapshotDao;
import com.lumkon.dao.monitor.MonitorRedisSnapshotDao;
import com.lumkon.task.MonitorCleanTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * 监控快照过期清理任务的降级快照清理测试
 */
public class MonitorCleanTaskTest {
    private MonitorCleanTask monitorCleanTask;
    private MonitorHostSnapshotDao hostSnapshotDao;
    private MonitorApiSnapshotDao apiSnapshotDao;
    private MonitorRedisSnapshotDao redisSnapshotDao;
    private MonitorMqSnapshotDao mqSnapshotDao;
    private MonitorDruidSnapshotDao druidSnapshotDao;
    private MonitorDegradeSnapshotDao degradeSnapshotDao;

    @BeforeEach
    void setUp() {
        monitorCleanTask = new MonitorCleanTask();
        hostSnapshotDao = mock(MonitorHostSnapshotDao.class);
        apiSnapshotDao = mock(MonitorApiSnapshotDao.class);
        redisSnapshotDao = mock(MonitorRedisSnapshotDao.class);
        mqSnapshotDao = mock(MonitorMqSnapshotDao.class);
        druidSnapshotDao = mock(MonitorDruidSnapshotDao.class);
        degradeSnapshotDao = mock(MonitorDegradeSnapshotDao.class);
        ReflectionTestUtils.setField(monitorCleanTask, "hostSnapshotDao", hostSnapshotDao);
        ReflectionTestUtils.setField(monitorCleanTask, "apiSnapshotDao", apiSnapshotDao);
        ReflectionTestUtils.setField(monitorCleanTask, "redisSnapshotDao", redisSnapshotDao);
        ReflectionTestUtils.setField(monitorCleanTask, "mqSnapshotDao", mqSnapshotDao);
        ReflectionTestUtils.setField(monitorCleanTask, "druidSnapshotDao", druidSnapshotDao);
        ReflectionTestUtils.setField(monitorCleanTask, "degradeSnapshotDao", degradeSnapshotDao);
    }

    /**
     * 验证降级快照按三十天保留期计算截止时间并委托DAO物理删除
     */
    @Test
    void shouldCleanDegradeByRetainDays() {
        when(degradeSnapshotDao.deleteDegradeExpired(any(Date.class))).thenReturn(7);
        monitorCleanTask.cleanExpired();
        ArgumentCaptor<Date> expireCaptor = ArgumentCaptor.forClass(Date.class);
        verify(degradeSnapshotDao).deleteDegradeExpired(expireCaptor.capture());
        Date expireTime = expireCaptor.getValue();
        Date now = new Date();
        assertTrue(expireTime.before(now));
        long retainMillis = 30L * 24 * 60 * 60 * 1000;
        long elapsedMillis = now.getTime() - expireTime.getTime();
        assertTrue(elapsedMillis >= retainMillis - 60000L);
        assertTrue(elapsedMillis <= retainMillis + 60000L);
    }
}
