package com.spark.web.rest.controller.manage.audit;

import com.spark.common.audit.IAuditEventService;
import com.spark.common.bean.audit.query.AuditEventQuery;
import com.spark.common.bean.audit.query.AuditExportTaskQuery;
import com.spark.common.bean.audit.result.AuditActionResult;
import com.spark.common.bean.audit.result.AuditEventResult;
import com.spark.common.bean.audit.result.AuditExportFileResult;
import com.spark.common.bean.audit.result.AuditExportTaskResult;
import com.spark.common.bean.base.PageResult;
import com.spark.common.bean.base.ResultData;
import com.spark.common.enums.AuditCategoryEnum;
import com.spark.common.enums.ErrorCodeEnum;
import com.spark.common.utils.StringUtil;
import com.spark.config.aspectj.annotation.RequiresPermi;
import com.spark.manage.audit.IAuditExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 15:40:00
 * 审计中心控制器
 */
@RestController
@RequestMapping("audit")
public class AuditController {

    @Autowired
    private IAuditEventService auditEventService;
    @Autowired
    private IAuditExportService auditExportService;

    /**
     * 查询认证审计列表
     * @param query 查询参数
     * @return 事件分页
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/pageList")
    public ResultData<PageResult<AuditEventResult>> pageAuditAuthList(AuditEventQuery query) {
        if (query == null) {
            return this.invalidParam();
        }
        return auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
    }

    /**
     * 查询操作审计列表
     * @param query 查询参数
     * @return 事件分页
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/pageList")
    public ResultData<PageResult<AuditEventResult>> pageAuditOperateList(AuditEventQuery query) {
        if (query == null) {
            return this.invalidParam();
        }
        return auditEventService.pageEventList(AuditCategoryEnum.OPERATE, query);
    }

    /**
     * 查询认证审计详情
     * @param eventId 事件标识
     * @return 事件详情
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/detail")
    public ResultData<AuditEventResult> queryAuditAuthDetail(String eventId) {
        if (StringUtil.isBlank(eventId)) {
            return this.invalidParam();
        }
        return auditEventService.queryEventDetail(AuditCategoryEnum.AUTH, eventId);
    }

    /**
     * 查询操作审计详情
     * @param eventId 事件标识
     * @return 事件详情
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/detail")
    public ResultData<AuditEventResult> queryAuditOperateDetail(String eventId) {
        if (StringUtil.isBlank(eventId)) {
            return this.invalidParam();
        }
        return auditEventService.queryEventDetail(AuditCategoryEnum.OPERATE, eventId);
    }

    /**
     * 查询认证动作目录
     * @return 动作目录
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/actionList")
    public ResultData<List<AuditActionResult>> queryAuditAuthActionList() {
        return auditEventService.queryActionList(AuditCategoryEnum.AUTH);
    }

    /**
     * 查询操作动作目录
     * @return 动作目录
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/actionList")
    public ResultData<List<AuditActionResult>> queryAuditOperateActionList() {
        return auditEventService.queryActionList(AuditCategoryEnum.OPERATE);
    }

    /**
     * 创建认证审计导出
     * @param query 查询参数
     * @return 导出任务标识
     */
    @RequiresPermi("audit:auth:export")
    @PostMapping("auth/export")
    public ResultData<String> createAuditAuthExport(AuditEventQuery query) {
        if (query == null) {
            return this.invalidParam();
        }
        return auditExportService.createExport(AuditCategoryEnum.AUTH, query);
    }

    /**
     * 创建操作审计导出
     * @param query 查询参数
     * @return 导出任务标识
     */
    @RequiresPermi("audit:operate:export")
    @PostMapping("operate/export")
    public ResultData<String> createAuditOperateExport(AuditEventQuery query) {
        if (query == null) {
            return this.invalidParam();
        }
        return auditExportService.createExport(AuditCategoryEnum.OPERATE, query);
    }

    /**
     * 查询认证审计导出任务
     * @param query 查询参数
     * @return 导出任务分页
     */
    @RequiresPermi("audit:auth:export")
    @GetMapping("auth/export/pageList")
    public ResultData<PageResult<AuditExportTaskResult>> pageAuditAuthExportList(AuditExportTaskQuery query) {
        return auditExportService.pageExportList(AuditCategoryEnum.AUTH, query);
    }

    /**
     * 查询操作审计导出任务
     * @param query 查询参数
     * @return 导出任务分页
     */
    @RequiresPermi("audit:operate:export")
    @GetMapping("operate/export/pageList")
    public ResultData<PageResult<AuditExportTaskResult>> pageAuditOperateExportList(AuditExportTaskQuery query) {
        return auditExportService.pageExportList(AuditCategoryEnum.OPERATE, query);
    }

    /**
     * 下载认证审计导出文件
     * @param exportId 导出任务标识
     * @return 文件响应
     */
    @RequiresPermi("audit:auth:export")
    @GetMapping("auth/export/download")
    public ResponseEntity<?> downloadAuditAuthExport(String exportId) {
        if (StringUtil.isBlank(exportId)) {
            return this.invalidDownload();
        }
        return this.download(AuditCategoryEnum.AUTH, exportId);
    }

    /**
     * 下载操作审计导出文件
     * @param exportId 导出任务标识
     * @return 文件响应
     */
    @RequiresPermi("audit:operate:export")
    @GetMapping("operate/export/download")
    public ResponseEntity<?> downloadAuditOperateExport(String exportId) {
        if (StringUtil.isBlank(exportId)) {
            return this.invalidDownload();
        }
        return this.download(AuditCategoryEnum.OPERATE, exportId);
    }

    /**
     * 下载导出文件并设置附件响应头
     * @param category 审计分类
     * @param exportId 导出任务标识
     * @return 文件响应
     */
    private ResponseEntity<?> download(AuditCategoryEnum category, String exportId) {
        ResultData<AuditExportFileResult> result = auditExportService.downloadExport(category, exportId);
        if (result.getCode() != ResultData.OK) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
        }
        AuditExportFileResult file = result.getData();
        String fileName = file.getFileName();
        ContentDisposition disposition = ContentDisposition.attachment().filename(fileName).build();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(disposition);
        MediaType mediaType = MediaType.parseMediaType("text/csv;charset=UTF-8");
        headers.setContentType(mediaType);
        Long fileSize = file.getFileSize();
        if (fileSize != null) {
            headers.setContentLength(fileSize);
        }
        Resource resource = file.getResource();
        return new ResponseEntity<>(resource, headers, HttpStatus.OK);
    }

    /**
     * 构造参数非法结果
     * @param <T> 数据类型
     * @return 参数非法结果
     */
    private <T> ResultData<T> invalidParam() {
        ResultData<T> result = new ResultData<>();
        result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
        return result;
    }

    /**
     * 构造下载参数非法响应
     * @return 参数非法响应
     */
    private ResponseEntity<?> invalidDownload() {
        ResultData<AuditExportFileResult> result = new ResultData<>();
        result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(result);
    }
}
