package com.lumkon.monitor.collect;

import com.lumkon.common.bean.monitor.entity.MonitorDegradeSnapshot;
import com.lumkon.common.enums.DegradePointEnum;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 降级点位指标内存累计器
 */
@Component
public class DegradeMetricsCollector {

    private final Map<DegradePointEnum, AtomicLong> totalMap = new ConcurrentHashMap<>();
    private final Map<DegradePointEnum, AtomicLong> degradeMap = new ConcurrentHashMap<>();

    /**
     * 累计一次执行样本
     * @param point 降级点位
     * @param degraded 是否发生降级
     */
    public void record(DegradePointEnum point, boolean degraded) {
        if (point == null) {
            return;
        }
        AtomicLong totalCounter = totalMap.computeIfAbsent(point, key -> new AtomicLong());
        totalCounter.incrementAndGet();
        if (degraded) {
            AtomicLong degradeCounter = degradeMap.computeIfAbsent(point, key -> new AtomicLong());
            degradeCounter.incrementAndGet();
        }
    }

    /**
     * 输出当前分钟快照并清空累计
     * @param nodeKey 节点标识
     * @return 快照列表
     */
    public List<MonitorDegradeSnapshot> flush(String nodeKey) {
        Timestamp snapshotDt = Timestamp.valueOf(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        List<MonitorDegradeSnapshot> snapshotList = new ArrayList<>();
        for (Map.Entry<DegradePointEnum, AtomicLong> entry : totalMap.entrySet()) {
            DegradePointEnum point = entry.getKey();
            AtomicLong totalCounter = entry.getValue();
            long totalCount = totalCounter.get();
            if (totalCount == 0) {
                continue;
            }
            AtomicLong degradeCounter = degradeMap.get(point);
            long degradeCount = degradeCounter == null ? 0 : degradeCounter.get();
            MonitorDegradeSnapshot snapshot = new MonitorDegradeSnapshot();
            snapshot.setNodeKey(nodeKey);
            snapshot.setSnapshotDt(snapshotDt);
            snapshot.setPoint(point.getValue());
            snapshot.setTotalCount((int) totalCount);
            snapshot.setDegradeCount((int) degradeCount);
            snapshotList.add(snapshot);
        }
        totalMap.clear();
        degradeMap.clear();
        return snapshotList;
    }
}
