package com.lumkon.task;

import com.lumkon.common.audit.IAuditEventService;
import com.lumkon.common.bean.base.ResultData;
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
 * 审计留存清理任务
 */
@Service
public class AuditRetentionTask {

    private static final Logger logger = LoggerFactory.getLogger(AuditRetentionTask.class);
    @Autowired
    private IAuditEventService auditEventService;

    /**
     * 分批清理到期审计事件
     */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanExpiredEvents() {
        ResultData<Integer> result = auditEventService.cleanExpiredEvents();
        if (result == null) {
            logger.error("audit retention clean result empty");
            return;
        }
        int code = result.getCode();
        if (code != ResultData.OK) {
            logger.error("audit retention clean failed, code={}", code);
        }
    }
}
