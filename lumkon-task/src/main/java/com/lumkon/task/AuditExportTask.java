package com.lumkon.task;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.manage.audit.IAuditExportService;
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
 * 审计导出调度任务
 */
@Service
public class AuditExportTask {

    private static final Logger logger = LoggerFactory.getLogger(AuditExportTask.class);
    @Autowired
    private IAuditExportService auditExportService;

    /**
     * 处理待执行导出任务
     */
    @Scheduled(fixedDelay = 10000)
    public void processExports() {
        ResultData<Integer> result = auditExportService.processPendingExports();
        if (result == null) {
            logger.error("audit export process result empty");
            return;
        }
        int code = result.getCode();
        if (code != ResultData.OK) {
            logger.error("audit export process failed, code={}", code);
        }
    }

    /**
     * 清理过期导出文件
     */
    @Scheduled(cron = "0 40 3 * * ?")
    public void cleanExpiredExports() {
        ResultData<Integer> result = auditExportService.cleanExpiredExports();
        if (result == null) {
            logger.error("audit export clean result empty");
            return;
        }
        int code = result.getCode();
        if (code != ResultData.OK) {
            logger.error("audit export clean failed, code={}", code);
        }
    }
}
