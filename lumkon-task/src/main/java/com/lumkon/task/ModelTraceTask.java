package com.lumkon.task;

import com.lumkon.llm.trace.ModelTraceRecorder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路定时落库与过期清理任务
 */
@Service
public class ModelTraceTask {
    @Autowired
    private ModelTraceRecorder modelTraceRecorder;

    /**
     * 每10秒执行一次
     * span队列批量落库
     */
    @Scheduled(fixedDelay = 10000)
    public void executeFlush() {
        modelTraceRecorder.flush();
    }

    /**
     * 每天凌晨3点10分物理删除过期span明细
     */
    @Scheduled(cron = "0 10 3 * * ?")
    public void cleanExpired() {
        modelTraceRecorder.cleanExpired();
    }
}
