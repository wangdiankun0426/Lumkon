package com.lumkon.common.bean.monitor.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 降级监控快照
 */
@Data
public class MonitorDegradeSnapshot extends BaseEntity {

    /**
     * 节点标识
     */
    private String nodeKey;

    /**
     * 快照时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp snapshotDt;

    /**
     * 降级点位编码
     */
    private String point;

    /**
     * 样本总数
     */
    private Integer totalCount;

    /**
     * 降级次数
     */
    private Integer degradeCount;
}
