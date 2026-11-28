package com.lumkon.test.monitor;

import com.lumkon.common.bean.monitor.entity.MonitorDegradeSnapshot;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 11:00:00
 * 降级点位指标内存累计器的累计与快照输出测试
 */
public class DegradeMetricsCollectorTest {
    private DegradeMetricsCollector degradeMetricsCollector;

    @BeforeEach
    void setUp() {
        degradeMetricsCollector = new DegradeMetricsCollector();
    }

    /**
     * 验证按点位累计样本与降级次数，快照字段完整且时间截断到分钟
     */
    @Test
    void shouldAccumulateAndFlush() {
        degradeMetricsCollector.record(DegradePointEnum.KB_QA_HIT, true);
        degradeMetricsCollector.record(DegradePointEnum.KB_QA_HIT, false);
        degradeMetricsCollector.record(DegradePointEnum.KB_RERANK_FALLBACK, true);
        List<MonitorDegradeSnapshot> snapshotList = degradeMetricsCollector.flush("node1");
        assertEquals(2, snapshotList.size());
        MonitorDegradeSnapshot qaSnapshot = findByPoint(snapshotList, DegradePointEnum.KB_QA_HIT.getValue());
        assertEquals("node1", qaSnapshot.getNodeKey());
        assertEquals(2, qaSnapshot.getTotalCount());
        assertEquals(1, qaSnapshot.getDegradeCount());
        assertEquals(0, qaSnapshot.getSnapshotDt().toLocalDateTime().getSecond());
        assertEquals(0, qaSnapshot.getSnapshotDt().toLocalDateTime().getNano());
        MonitorDegradeSnapshot rerankSnapshot = findByPoint(snapshotList, DegradePointEnum.KB_RERANK_FALLBACK.getValue());
        assertEquals(1, rerankSnapshot.getTotalCount());
        assertEquals(1, rerankSnapshot.getDegradeCount());
    }

    /**
     * 验证快照输出后累计清空，第二次刷出为空
     */
    @Test
    void shouldClearAfterFlush() {
        degradeMetricsCollector.record(DegradePointEnum.KG_RETRIEVE_ERROR, true);
        List<MonitorDegradeSnapshot> firstFlush = degradeMetricsCollector.flush("node1");
        assertEquals(1, firstFlush.size());
        List<MonitorDegradeSnapshot> secondFlush = degradeMetricsCollector.flush("node1");
        assertTrue(secondFlush.isEmpty());
    }

    /**
     * 验证无样本或点位为空时不产生快照
     */
    @Test
    void shouldSkipZeroSample() {
        List<MonitorDegradeSnapshot> emptyFlush = degradeMetricsCollector.flush("node1");
        assertTrue(emptyFlush.isEmpty());
        degradeMetricsCollector.record(null, true);
        List<MonitorDegradeSnapshot> nullPointFlush = degradeMetricsCollector.flush("node1");
        assertTrue(nullPointFlush.isEmpty());
    }

    /**
     * 验证全部成功样本的降级次数为零
     */
    @Test
    void shouldCountZeroDegradeWhenAllSuccess() {
        degradeMetricsCollector.record(DegradePointEnum.KG_SEMANTIC_FALLBACK, false);
        degradeMetricsCollector.record(DegradePointEnum.KG_SEMANTIC_FALLBACK, false);
        List<MonitorDegradeSnapshot> snapshotList = degradeMetricsCollector.flush("node1");
        assertEquals(1, snapshotList.size());
        MonitorDegradeSnapshot snapshot = snapshotList.get(0);
        assertEquals(2, snapshot.getTotalCount());
        assertEquals(0, snapshot.getDegradeCount());
    }

    /**
     * 按点位编码查找快照
     * @param snapshotList 快照列表
     * @param point 点位编码
     * @return 快照
     */
    private MonitorDegradeSnapshot findByPoint(List<MonitorDegradeSnapshot> snapshotList, String point) {
        for (MonitorDegradeSnapshot snapshot : snapshotList) {
            if (point.equals(snapshot.getPoint())) {
                return snapshot;
            }
        }
        return null;
    }
}
