package com.lumkon.manage.audit.impl;

import com.lumkon.manage.audit.AuditCsvUtil;
import com.lumkon.config.audit.AuditEventFactory;
import com.lumkon.manage.audit.IAuditEventService;
import com.lumkon.config.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.entity.AuditExportTask;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.query.AuditExportTaskQuery;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.audit.result.AuditExportFileResult;
import com.lumkon.common.bean.audit.result.AuditExportTaskResult;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.AuditActionEnum;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditExportStatusEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.audit.AuditProperties;
import com.lumkon.dao.audit.AuditExportTaskDao;
import com.lumkon.manage.BaseService;
import com.lumkon.manage.audit.IAuditExportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出服务实现
 */
@Service
public class AuditExportServiceImpl extends BaseService<AuditExportTaskQuery, AuditExportTaskResult> implements IAuditExportService {

    private static final Logger logger = LoggerFactory.getLogger(AuditExportServiceImpl.class);
    /**
     * 导出取数单页条数
     */
    private static final int EXPORT_PAGE_SIZE = 100;

    /**
     * 任务执行单批条数
     */
    private static final int EXPORT_BATCH_SIZE = 10;

    /**
     * 过期清理单批条数
     */
    private static final int CLEAN_BATCH_SIZE = 100;

    /**
     * 任务最大重试次数
     */
    private static final int MAX_RETRIES = 3;

    /**
     * 单任务最大导出行数
     */
    private static final int MAX_ROWS = 10000;

    /**
     * 导出文件保留小时数
     */
    private static final int EXPIRE_HOURS = 24;

    /**
     * 存储目录月份格式
     */
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM").withZone(ZoneOffset.UTC);

    /**
     * 存储目录日期格式
     */
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd").withZone(ZoneOffset.UTC);

    /**
     * 文件名时间戳格式
     */
    private static final DateTimeFormatter FILE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);
    @Autowired
    private AuditExportTaskDao auditExportTaskDao;
    @Autowired
    private IAuditEventService auditEventService;
    @Autowired
    private IAuditRecorder auditRecorder;
    @Autowired
    private AuditProperties auditProperties;
    @Autowired
    private Clock auditClock;
    /**
     * 当前节点抢占标识
     */
    private final String nodeId = UUID.randomUUID().toString();

    /**
     * 创建异步导出任务
     * @param category 审计分类
     * @param query 查询条件
     * @return 导出任务标识
     */
    @Override
    public ResultData<String> createExport(AuditCategoryEnum category, AuditEventQuery query) {
        ResultData<String> result = new ResultData<>();
        if (category == null || query == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.validTimeRange(query)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        Long applicantId = SessionHolder.getCurrentUserId();
        if (tenantId == null || applicantId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        query.setTenantId(tenantId);
        query.setPageNo(1);
        query.setPageSize(EXPORT_PAGE_SIZE);
        String filterJson = JsonUtil.toString(query);
        AuditExportTask task = new AuditExportTask();
        String exportId = UUID.randomUUID().toString();
        String categoryName = category.name();
        String status = AuditExportStatusEnum.PENDING.name();
        task.setExportId(exportId);
        task.setTenantId(tenantId);
        task.setApplicantId(applicantId);
        task.setCategory(categoryName);
        task.setFilterJson(filterJson);
        task.setStatus(status);
        task.setRetryCount(0);
        int count = auditExportTaskDao.insertDB(task);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        this.recordAction(task, AuditActionEnum.EXPORT_SUBMITTED, AuditResultEnum.SUCCESS, null);
        result.setData(exportId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询申请人导出任务
     * @param category 审计分类
     * @param query 查询条件
     * @return 任务分页
     */
    @Override
    public ResultData<PageResult<AuditExportTaskResult>> pageExportList(AuditCategoryEnum category, AuditExportTaskQuery query) {
        ResultData<PageResult<AuditExportTaskResult>> result = new ResultData<>();
        if (category == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (query == null) {
            query = new AuditExportTaskQuery();
        }
        Integer pageNo = query.getPageNo();
        Integer pageSize = query.getPageSize();
        if (pageNo == null || pageNo < 1 || pageSize == null || pageSize < 1 || pageSize > EXPORT_PAGE_SIZE) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        Long applicantId = SessionHolder.getCurrentUserId();
        if (tenantId == null || applicantId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        String categoryName = category.name();
        query.setApplicantId(applicantId);
        query.setCategory(categoryName);
        PageResult<AuditExportTaskResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 下载导出文件
     * @param category 审计分类
     * @param exportId 导出任务标识
     * @return 文件结果
     */
    @Override
    public ResultData<AuditExportFileResult> downloadExport(AuditCategoryEnum category, String exportId) {
        ResultData<AuditExportFileResult> result = new ResultData<>();
        if (category == null || StringUtil.isBlank(exportId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        Long applicantId = SessionHolder.getCurrentUserId();
        if (tenantId == null || applicantId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        AuditExportTask task = auditExportTaskDao.queryByExportId(exportId, tenantId);
        if (task == null) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EXPORT_NOT_EXIST);
            return result;
        }
        Long taskApplicantId = task.getApplicantId();
        String taskCategory = task.getCategory();
        String categoryName = category.name();
        if (!applicantId.equals(taskApplicantId) || !categoryName.equals(taskCategory)) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EXPORT_NOT_EXIST);
            return result;
        }
        String status = task.getStatus();
        String expiredStatus = AuditExportStatusEnum.EXPIRED.name();
        if (expiredStatus.equals(status)) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EXPORT_EXPIRED);
            return result;
        }
        String successStatus = AuditExportStatusEnum.SUCCESS.name();
        if (!successStatus.equals(status)) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EXPORT_NOT_READY);
            return result;
        }
        Instant expireDt = task.getExpireDt();
        Instant now = Instant.now(auditClock);
        if (expireDt != null && expireDt.isBefore(now)) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EXPORT_EXPIRED);
            return result;
        }
        String filePath = task.getFilePath();
        if (StringUtil.isBlank(filePath)) {
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        Path path = Paths.get(filePath);
        if (!Files.isRegularFile(path)) {
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        FileSystemResource resource = new FileSystemResource(path);
        AuditExportFileResult fileResult = new AuditExportFileResult();
        String fileName = task.getFileName();
        Long fileSize = task.getFileSize();
        fileResult.setResource(resource);
        fileResult.setFileName(fileName);
        fileResult.setFileSize(fileSize);
        this.recordAction(task, AuditActionEnum.EXPORT_DOWNLOADED, AuditResultEnum.SUCCESS, null);
        result.setData(fileResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 处理待执行导出任务
     * @return 成功数量
     */
    @Override
    public ResultData<Integer> processPendingExports() {
        ResultData<Integer> result = new ResultData<>();
        int successCount = 0;
        result.setData(successCount);
        result.setCode(ResultData.OK);
        Instant now = Instant.now(auditClock);
        List<AuditExportTask> tasks = auditExportTaskDao.queryClaimableList(now, EXPORT_BATCH_SIZE);
        if (tasks == null || tasks.isEmpty()) {
            return result;
        }
        for (AuditExportTask candidate : tasks) {
            Instant claimUntil = now.plusSeconds(300);
            Long id = candidate.getId();
            int claimed = auditExportTaskDao.claim(id, nodeId, claimUntil, now);
            if (claimed < 1) {
                continue;
            }
            boolean success = this.processClaimed(candidate);
            if (success) {
                successCount++;
            }
        }
        result.setData(successCount);
        return result;
    }

    /**
     * 清理过期导出文件
     * @return 清理数量
     */
    @Override
    public ResultData<Integer> cleanExpiredExports() {
        ResultData<Integer> result = new ResultData<>();
        Instant now = Instant.now(auditClock);
        List<AuditExportTask> tasks = auditExportTaskDao.queryExpiredList(now, CLEAN_BATCH_SIZE);
        int count = 0;
        if (tasks != null) {
            for (AuditExportTask task : tasks) {
                String filePath = task.getFilePath();
                this.deleteFile(filePath);
                Long id = task.getId();
                count += auditExportTaskDao.markExpired(id);
            }
        }
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询导出任务数量
     * @param query 查询参数
     * @return 任务数量
     */
    @Override
    protected int queryCount(AuditExportTaskQuery query) {
        return auditExportTaskDao.queryTaskCount(query);
    }

    /**
     * 查询导出任务列表
     * @param query 查询参数
     * @return 任务列表
     */
    @Override
    protected List<AuditExportTaskResult> queryList(AuditExportTaskQuery query) {
        return auditExportTaskDao.queryTaskList(query);
    }

    /**
     * 以申请人身份执行已抢占任务并在结束后清理会话
     * @param task 导出任务
     * @return 是否执行成功
     */
    private boolean processClaimed(AuditExportTask task) {
        if (task == null) {
            return false;
        }
        Session workerSession = new Session();
        Long tenantId = task.getTenantId();
        Long applicantId = task.getApplicantId();
        workerSession.setTenantId(tenantId);
        workerSession.setUserId(applicantId);
        Integer accountType = AccountTypeEnum.COMMON.getValue();
        Integer roleType = RoleTypeEnum.COMMON.getValue();
        workerSession.setAccountType(accountType);
        workerSession.setRoleType(roleType);
        SessionHolder.initLocalSession(workerSession);
        try {
            this.processTask(task);
            return true;
        } catch (Exception exception) {
            this.handleFailure(task, exception);
            return false;
        } finally {
            SessionHolder.clearLocalSession();
        }
    }

    /**
     * 生成CSV临时文件并原子落盘后标记任务成功
     * @param task 导出任务
     * @throws Exception 取数或写文件失败
     */
    private void processTask(AuditExportTask task) throws Exception {
        if (task == null) {
            throw new IllegalArgumentException("export task invalid");
        }
        String categoryName = task.getCategory();
        AuditCategoryEnum category = AuditCategoryEnum.valueOf(categoryName);
        String filterJson = task.getFilterJson();
        AuditEventQuery query = JsonUtil.toObject(filterJson, AuditEventQuery.class);
        if (query == null) {
            throw new IllegalArgumentException("export filter invalid");
        }
        Long tenantId = task.getTenantId();
        query.setTenantId(tenantId);
        query.setCategory(categoryName);
        query.setPageNo(1);
        query.setPageSize(EXPORT_PAGE_SIZE);
        Instant now = Instant.now(auditClock);
        String exportPath = auditProperties.getExportPath();
        if (StringUtil.isBlank(exportPath)) {
            throw new IllegalStateException("export path not configured");
        }
        String month = MONTH_FORMAT.format(now);
        String day = DAY_FORMAT.format(now);
        Path basePath = Paths.get(exportPath);
        Path directory = basePath.resolve(month).resolve(day);
        Files.createDirectories(directory);
        String fileName = this.createFileName(task, now);
        Path targetPath = directory.resolve(fileName);
        Path tempPath = directory.resolve(fileName + ".tmp");
        try {
            int rowCount = this.writeExportFile(category, query, tempPath);
            Files.move(tempPath, targetPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            long fileSize = Files.size(targetPath);
            Instant finishedDt = Instant.now(auditClock);
            Instant expireDt = finishedDt.plus(EXPIRE_HOURS, ChronoUnit.HOURS);
            Long id = task.getId();
            String path = targetPath.toString();
            int count = auditExportTaskDao.markSuccess(id, nodeId, rowCount, fileName, path, fileSize, finishedDt, expireDt);
            if (count < 1) {
                throw new IllegalStateException("export task state changed");
            }
            this.recordAction(task, AuditActionEnum.EXPORT_COMPLETED, AuditResultEnum.SUCCESS, null);
        } catch (Exception exception) {
            String tempFilePath = tempPath.toString();
            String targetFilePath = targetPath.toString();
            this.deleteFile(tempFilePath);
            this.deleteFile(targetFilePath);
            throw exception;
        }
    }

    /**
     * 按页码循环取数写入CSV，超过最大行数抛出超限异常
     * @param category 审计分类
     * @param query 查询条件
     * @param tempPath 临时文件路径
     * @return 导出行数
     * @throws IOException 写文件失败
     */
    private int writeExportFile(AuditCategoryEnum category, AuditEventQuery query, Path tempPath) throws IOException {
        if (category == null || query == null || tempPath == null) {
            throw new IllegalArgumentException("export write param invalid");
        }
        int rowCount = 0;
        int pageNo = 1;
        try (BufferedWriter writer = Files.newBufferedWriter(tempPath, StandardCharsets.UTF_8)) {
            writer.write(0xFEFF);
            AuditCsvUtil.writeHeader(writer);
            while (true) {
                query.setPageNo(pageNo);
                ResultData<PageResult<AuditEventResult>> queryResult = auditEventService.pageEventList(category, query);
                if (queryResult == null || queryResult.getCode() != ResultData.OK) {
                    throw new IllegalStateException("audit event query failed");
                }
                PageResult<AuditEventResult> pageResult = queryResult.getData();
                List<AuditEventResult> records = pageResult.getRows();
                if (records == null || records.isEmpty()) {
                    break;
                }
                for (AuditEventResult event : records) {
                    rowCount++;
                    if (rowCount > MAX_ROWS) {
                        throw new BaseException(ErrorCodeEnum.AUDIT_EXPORT_LIMIT_EXCEED);
                    }
                    AuditCsvUtil.writeRow(writer, event);
                }
                if (records.size() < EXPORT_PAGE_SIZE) {
                    break;
                }
                pageNo++;
            }
        }
        return rowCount;
    }

    /**
     * 记录失败原因，超限或达到重试上限置为失败否则等待重试
     * @param task 导出任务
     * @param exception 失败异常
     */
    private void handleFailure(AuditExportTask task, Exception exception) {
        int code = ErrorCodeEnum.SYSTEM_ERROR.getValue();
        if (exception instanceof BaseException baseException && baseException.getCode() != null) {
            code = baseException.getCode();
        }
        String exceptionMessage = exception.getMessage();
        String errorMessage = this.truncate(exceptionMessage, 512);
        Integer currentRetry = task.getRetryCount();
        int retryCount = currentRetry == null ? 1 : currentRetry + 1;
        Long id = task.getId();
        boolean permanent = code == ErrorCodeEnum.AUDIT_EXPORT_LIMIT_EXCEED.getValue() || retryCount >= MAX_RETRIES;
        if (permanent) {
            auditExportTaskDao.markFailed(id, nodeId, retryCount, errorMessage);
            this.recordAction(task, AuditActionEnum.EXPORT_FAILED, AuditResultEnum.FAILURE, errorMessage);
        } else {
            auditExportTaskDao.markRetry(id, nodeId, retryCount, errorMessage);
        }
        String exportId = task.getExportId();
        logger.error("audit export failed, exportId={}, retryCount={}, errMsg={}", exportId, retryCount, errorMessage, exception);
    }

    /**
     * 生成导出文件名
     * @param task 导出任务
     * @param now 当前时间
     * @return 文件名
     */
    private String createFileName(AuditExportTask task, Instant now) {
        String category = task.getCategory();
        category = category.toLowerCase(Locale.ROOT);
        String time = FILE_TIME_FORMAT.format(now);
        String exportId = task.getExportId();
        String suffix = exportId.substring(0, 8);
        return "audit-" + category + "-" + time + "-" + suffix + ".csv";
    }

    /**
     * 删除失败残留文件，删除异常仅记录日志
     * @param filePath 文件路径
     */
    private void deleteFile(String filePath) {
        if (StringUtil.isBlank(filePath)) {
            return;
        }
        try {
            Path path = Paths.get(filePath);
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            String errorMessage = exception.getMessage();
            logger.error("audit export file delete failed, errMsg={}", errorMessage, exception);
        }
    }

    /**
     * 记录导出动作审计事件
     * @param task 导出任务
     * @param action 系统动作
     * @param eventResult 事件结果
     * @param failReason 失败原因
     */
    private void recordAction(AuditExportTask task, AuditActionEnum action, AuditResultEnum eventResult, String failReason) {
        if (task == null || action == null || eventResult == null) {
            return;
        }
        String actionName = action.getAction();
        AuditEvent event = AuditEventFactory.create(AuditCategoryEnum.OPERATE, actionName, eventResult);
        if (event == null) {
            return;
        }
        Long tenantId = task.getTenantId();
        String exportId = task.getExportId();
        event.setTenantId(tenantId);
        event.setResourceType("AUDIT_EXPORT");
        event.setResourceId(exportId);
        event.setFailReason(failReason);
        auditRecorder.record(event);
    }

    /**
     * 校验导出时间范围不超过31天
     * @param query 查询条件
     * @return 是否合法
     */
    private boolean validTimeRange(AuditEventQuery query) {
        Instant startTime = query.getStartTime();
        Instant endTime = query.getEndTime();
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        Instant maxEnd = startTime.plus(31, ChronoUnit.DAYS);
        return !endTime.isAfter(maxEnd);
    }

    /**
     * 截断超长文本
     * @param value 原文本
     * @param maxLength 最大长度
     * @return 截断后文本
     */
    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
