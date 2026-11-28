package com.lumkon.manage.audit;

import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.query.AuditExportTaskQuery;
import com.lumkon.common.bean.audit.result.AuditExportFileResult;
import com.lumkon.common.bean.audit.result.AuditExportTaskResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.AuditCategoryEnum;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出服务
 */
public interface IAuditExportService {

    /**
     * 创建异步导出任务
     * @param category 审计分类
     * @param query 查询条件
     * @return 导出任务标识
     */
    ResultData<String> createExport(AuditCategoryEnum category, AuditEventQuery query);

    /**
     * 查询申请人导出任务
     * @param category 审计分类
     * @param query 查询条件
     * @return 任务分页
     */
    ResultData<PageResult<AuditExportTaskResult>> pageExportList(AuditCategoryEnum category, AuditExportTaskQuery query);

    /**
     * 下载导出文件
     * @param category 审计分类
     * @param exportId 导出任务标识
     * @return 文件结果
     */
    ResultData<AuditExportFileResult> downloadExport(AuditCategoryEnum category, String exportId);

    /**
     * 处理待执行导出任务
     * @return 成功数量
     */
    ResultData<Integer> processPendingExports();

    /**
     * 清理过期导出文件
     * @return 清理数量
     */
    ResultData<Integer> cleanExpiredExports();
}
