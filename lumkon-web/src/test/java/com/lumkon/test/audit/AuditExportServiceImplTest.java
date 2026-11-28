package com.lumkon.test.audit;

import com.lumkon.common.audit.IAuditEventService;
import com.lumkon.common.audit.IAuditRecorder;
import com.lumkon.common.bean.audit.entity.AuditExportTask;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.audit.result.AuditExportFileResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.audit.AuditProperties;
import com.lumkon.dao.audit.AuditExportTaskDao;
import com.lumkon.manage.audit.impl.AuditExportServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出服务测试
 */
class AuditExportServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-23T05:00:00Z");
    @TempDir
    Path tempDir;
    private AuditExportTaskDao exportTaskDao;
    private IAuditEventService auditEventService;
    private AuditExportServiceImpl exportService;

    @BeforeEach
    void setUp() {
        exportTaskDao = mock(AuditExportTaskDao.class);
        auditEventService = mock(IAuditEventService.class);
        IAuditRecorder auditRecorder = mock(IAuditRecorder.class);
        AuditProperties properties = new AuditProperties();
        properties.setExportPath(tempDir.toString());
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        exportService = new AuditExportServiceImpl();
        ReflectionTestUtils.setField(exportService, "auditExportTaskDao", exportTaskDao);
        ReflectionTestUtils.setField(exportService, "auditEventService", auditEventService);
        ReflectionTestUtils.setField(exportService, "auditRecorder", auditRecorder);
        ReflectionTestUtils.setField(exportService, "auditProperties", properties);
        ReflectionTestUtils.setField(exportService, "auditClock", clock);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证提交导出时服务端强制写入申请人、租户和分类且生成待处理任务
     */
    @Test
    void shouldCreateExportWithServerSideOwnership() {
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        SessionHolder.initLocalSession(session);
        when(exportTaskDao.insertDB(any(AuditExportTask.class))).thenReturn(1);
        AuditEventQuery query = this.createQuery();
        query.setTenantId(999L);
        ResultData<String> result = exportService.createExport(AuditCategoryEnum.AUTH, query);
        ArgumentCaptor<AuditExportTask> captor = ArgumentCaptor.forClass(AuditExportTask.class);
        verify(exportTaskDao).insertDB(captor.capture());
        AuditExportTask task = captor.getValue();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, task.getTenantId());
        assertEquals(201L, task.getApplicantId());
        assertEquals("AUTH", task.getCategory());
        assertEquals("PENDING", task.getStatus());
        assertNotNull(result.getData());
    }

    /**
     * 验证Worker分页读取事件后在临时目录真实生成CSV并标记行数和24小时过期时间
     */
    @Test
    void shouldGenerateCsvFileAndMarkSuccess() throws Exception {
        AuditExportTask task = this.createTask();
        this.stubClaim(task);
        ResultData<PageResult<AuditEventResult>> page = this.createPage(List.of(this.createEvent("event-1")));
        when(auditEventService.pageEventList(eq(AuditCategoryEnum.AUTH), any(AuditEventQuery.class))).thenReturn(page);
        when(exportTaskDao.markSuccess(eq(1L), anyString(), eq(1), anyString(), anyString(), anyLong(), eq(NOW), eq(NOW.plusSeconds(86400)))).thenReturn(1);
        ResultData<Integer> result = exportService.processPendingExports();
        ArgumentCaptor<String> pathCaptor = ArgumentCaptor.forClass(String.class);
        verify(exportTaskDao).markSuccess(eq(1L), anyString(), eq(1), anyString(), pathCaptor.capture(), anyLong(), eq(NOW), eq(NOW.plusSeconds(86400)));
        Path filePath = Path.of(pathCaptor.getValue());
        String content = Files.readString(filePath);
        assertEquals(1, result.getData());
        assertTrue(Files.isRegularFile(filePath));
        assertTrue(content.contains("eventTime,actorName,actionName"));
        assertTrue(content.contains("event-1"));
    }

    /**
     * 验证事件总量超过一万条时任务直接失败且不会生成有效产物
     */
    @Test
    void shouldFailWhenExportLimitExceeded() {
        AuditExportTask task = this.createTask();
        this.stubClaim(task);
        List<AuditEventResult> fullPage = new ArrayList<>();
        for (int index = 0; index < 100; index++) {
            AuditEventResult event = this.createEvent("event-" + index);
            fullPage.add(event);
        }
        ResultData<PageResult<AuditEventResult>> page = this.createPage(fullPage);
        when(auditEventService.pageEventList(eq(AuditCategoryEnum.AUTH), any(AuditEventQuery.class))).thenReturn(page);
        ResultData<Integer> result = exportService.processPendingExports();
        assertEquals(0, result.getData());
        verify(exportTaskDao).markFailed(eq(1L), anyString(), eq(1), anyString());
    }

    /**
     * 验证其他申请人即使知道exportId和租户也不能下载文件
     */
    @Test
    void shouldRejectDownloadByAnotherApplicant() {
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(202L);
        SessionHolder.initLocalSession(session);
        AuditExportTask task = this.createTask();
        String exportId = task.getExportId();
        when(exportTaskDao.queryByExportId(exportId, 103L)).thenReturn(task);
        ResultData<AuditExportFileResult> result = exportService.downloadExport(AuditCategoryEnum.AUTH, exportId);
        assertEquals(ErrorCodeEnum.AUDIT_EXPORT_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 打桩待执行列表与抢占成功
     * @param task 导出任务
     */
    private void stubClaim(AuditExportTask task) {
        when(exportTaskDao.queryClaimableList(NOW, 10)).thenReturn(List.of(task));
        when(exportTaskDao.claim(eq(1L), anyString(), eq(NOW.plusSeconds(300)), eq(NOW))).thenReturn(1);
    }

    /**
     * 构造待执行的认证审计导出任务
     * @return 导出任务
     */
    private AuditExportTask createTask() {
        AuditExportTask task = new AuditExportTask();
        task.setId(1L);
        task.setExportId("123e4567-e89b-42d3-a456-426614174000");
        task.setTenantId(103L);
        task.setApplicantId(201L);
        task.setCategory("AUTH");
        task.setFilterJson(JsonUtil.toString(this.createQuery()));
        task.setStatus("PENDING");
        task.setRetryCount(0);
        return task;
    }

    /**
     * 构造一小时时间范围的查询条件
     * @return 查询条件
     */
    private AuditEventQuery createQuery() {
        AuditEventQuery query = new AuditEventQuery();
        query.setTenantId(103L);
        query.setStartTime(NOW.minusSeconds(3600));
        query.setEndTime(NOW);
        return query;
    }

    /**
     * 构造登录成功事件展示结果
     * @param eventId 事件唯一id
     * @return 事件展示结果
     */
    private AuditEventResult createEvent(String eventId) {
        AuditEventResult event = new AuditEventResult();
        event.setEventId(eventId);
        event.setEventTime(NOW);
        event.setActionName("登录成功");
        event.setResult("SUCCESS");
        return event;
    }

    /**
     * 包装事件列表为成功分页结果
     * @param events 事件列表
     * @return 分页结果
     */
    private ResultData<PageResult<AuditEventResult>> createPage(List<AuditEventResult> events) {
        PageResult<AuditEventResult> page = new PageResult<>();
        page.setRows(events);
        page.setTotal(events.size());
        ResultData<PageResult<AuditEventResult>> result = new ResultData<>();
        result.setData(page);
        result.setCode(ResultData.OK);
        return result;
    }
}
