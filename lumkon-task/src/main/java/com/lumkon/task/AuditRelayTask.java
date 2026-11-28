package com.lumkon.task;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.manage.audit.IAuditOutboxService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
 * @since 2026-11-23 13:18:40
 * 审计发件箱调度任务
 */
@Service
public class AuditRelayTask {

    private static final Logger logger = LoggerFactory.getLogger(AuditRelayTask.class);
    @Autowired
    private IAuditOutboxService auditOutboxService;

    /**
     * 发布待投递审计事件
     */
    @Scheduled(fixedDelay = 5000)
    public void relayEvents() {
        ResultData<Integer> result = auditOutboxService.relayPendingEvents();
        if (result == null) {
            logger.error("audit relay result empty");
            return;
        }
        int code = result.getCode();
        if (code != ResultData.OK) {
            logger.error("audit relay failed, code={}", code);
        }
    }

    /**
     * 清理已发布发件箱记录
     */
    @Scheduled(cron = "0 20 3 * * ?")
    public void cleanPublishedEvents() {
        ResultData<Integer> result = auditOutboxService.cleanPublishedEvents();
        if (result == null) {
            logger.error("audit outbox clean result empty");
            return;
        }
        int code = result.getCode();
        if (code != ResultData.OK) {
            logger.error("audit outbox clean failed, code={}", code);
        }
    }
}
