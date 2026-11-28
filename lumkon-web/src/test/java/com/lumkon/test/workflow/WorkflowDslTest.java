package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.workflow.entity.WfTemplate;
import com.lumkon.common.bean.workflow.entity.WfTemplateVersion;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.bean.workflow.vo.WfTemplateVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.workflow.service.impl.WorkflowServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 19:00:00
 * 工作流DSL导出导入测试
 */
public class WorkflowDslTest {
    private WorkflowServiceImpl workflowService;
    private WfTemplateDao templateDao;
    private WfTemplateVersionDao templateVersionDao;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        workflowService = new WorkflowServiceImpl();
        templateDao = mock(WfTemplateDao.class);
        templateVersionDao = mock(WfTemplateVersionDao.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(workflowService, "templateDao", templateDao);
        ReflectionTestUtils.setField(workflowService, "templateVersionDao", templateVersionDao);
        ReflectionTestUtils.setField(workflowService, "redisService", redisService);
        when(redisService.getValue(anyString())).thenReturn("100");
        when(redisService.incr(anyString(), eq(100L))).thenReturn(200L);
        Session session = new Session();
        session.setUserId(101L);
        session.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证导出的YAML包含模板信息与DAG结构，可被SafeConstructor安全回读且中文不被转义
     */
    @Test
    void shouldExportYamlWithDagAndGlobalVars() {
        WfTemplateResult templateResult = this.buildTemplateResult();
        WfTemplateVersionResult versionResult = this.buildVersionResult();
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(templateResult);
        when(templateVersionDao.queryVersion(any(WfTemplateVersionQuery.class))).thenReturn(versionResult);
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setId(217L);
        ResultData<String> result = workflowService.exportWorkflow(templateVO);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(217L, result.getObjId());
        String dsl = result.getData();
        assertTrue(dsl.contains("name: 测试工作流"));
        LoaderOptions loaderOptions = new LoaderOptions();
        SafeConstructor safeConstructor = new SafeConstructor(loaderOptions);
        Yaml yaml = new Yaml(safeConstructor);
        Map<String, Object> loaded = yaml.load(dsl);
        assertEquals("测试工作流", loaded.get("name"));
        Map<?, ?> dag = (Map<?, ?>) loaded.get("dag");
        List<?> nodes = (List<?>) dag.get("nodes");
        assertEquals(1, nodes.size());
        Map<?, ?> globalVars = (Map<?, ?>) loaded.get("globalVars");
        assertEquals("北京", globalVars.get("city"));
    }

    /**
     * 验证导出模板不存在时返回工作流不存在错误，不产出YAML
     */
    @Test
    void shouldRejectExportWhenTemplateMissing() {
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(null);
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setId(217L);
        ResultData<String> result = workflowService.exportWorkflow(templateVO);
        assertEquals(ErrorCodeEnum.WORKFLOW_NOT_FOUND.getValue(), result.getCode());
    }

    /**
     * 验证导出模板缺少当前版本id时返回版本不存在错误
     */
    @Test
    void shouldRejectExportWhenVersionMissing() {
        WfTemplateResult templateResult = this.buildTemplateResult();
        templateResult.setRevId(null);
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(templateResult);
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setId(217L);
        ResultData<String> result = workflowService.exportWorkflow(templateVO);
        assertEquals(ErrorCodeEnum.WORKFLOW_VERSION_NOT_FOUND.getValue(), result.getCode());
    }

    /**
     * 验证导入守护矩阵：dsl为空返回无效参数，非法YAML、缺name、缺dag、空dag、非Map结构均返回DSL无效，且不创建任何模板与版本
     */
    @Test
    void shouldRejectImportWithInvalidDsl() {
        WfTemplateVO blankVO = new WfTemplateVO();
        blankVO.setDsl(" ");
        ResultData<Void> blankResult = workflowService.importWorkflow(blankVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), blankResult.getCode());
        String[] invalidDslList = {"{ unclosed", "name: 缺少dag", "dag:\n  nodes: []", "name: 空dag\ndag: {}", "- 列表结构"};
        for (String invalidDsl : invalidDslList) {
            WfTemplateVO templateVO = new WfTemplateVO();
            templateVO.setDsl(invalidDsl);
            ResultData<Void> result = workflowService.importWorkflow(templateVO);
            assertEquals(ErrorCodeEnum.WORKFLOW_DSL_INVALID.getValue(), result.getCode());
        }
        verify(templateDao, never()).insertDB(any());
        verify(templateVersionDao, never()).insertDB(any());
    }

    /**
     * 验证导入成功新建模板：状态强制停用、不绑定输入表单，DAG与全局变量写入初始版本并回填新模板id
     */
    @Test
    void shouldImportAsDisabledTemplateWithoutForm() {
        this.mockImportCreateChain();
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setDsl(this.buildImportDsl());
        ResultData<Void> result = workflowService.importWorkflow(templateVO);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(217L, result.getObjId());
        ArgumentCaptor<WfTemplate> templateCaptor = ArgumentCaptor.forClass(WfTemplate.class);
        verify(templateDao).insertDB(templateCaptor.capture());
        assertEquals("导入工作流", templateCaptor.getValue().getName());
        assertEquals(StatusEnum.ABNORMAL.getValue(), templateCaptor.getValue().getStatus());
        assertNull(templateCaptor.getValue().getFormId());
        ArgumentCaptor<WfTemplateVersion> versionCaptor = ArgumentCaptor.forClass(WfTemplateVersion.class);
        verify(templateVersionDao).updateDBById(versionCaptor.capture());
        assertEquals(301L, versionCaptor.getValue().getId());
        String dagJson = versionCaptor.getValue().getDagJson();
        Map<String, Object> dagMap = JsonUtil.toMap(dagJson);
        assertNotNull(dagMap.get("nodes"));
        assertTrue(versionCaptor.getValue().getGlobalVars().contains("北京"));
    }

    /**
     * 验证非站点管理员导入时新模板强制归属当前租户，不允许跨租户落地
     */
    @Test
    void shouldForceTenantOnImportForNonSysAdmin() {
        Session session = new Session();
        session.setUserId(102L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setTenantId(9L);
        SessionHolder.initLocalSession(session);
        this.mockImportCreateChain();
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setDsl(this.buildImportDsl());
        ResultData<Void> result = workflowService.importWorkflow(templateVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<WfTemplate> templateCaptor = ArgumentCaptor.forClass(WfTemplate.class);
        verify(templateDao).insertDB(templateCaptor.capture());
        assertEquals(9L, templateCaptor.getValue().getTenantId());
    }

    /**
     * 验证导入时初始版本落库失败抛出业务异常，交由入口事务回滚已创建的模板与版本
     */
    @Test
    void shouldThrowWhenImportVersionUpdateFails() {
        this.mockImportCreateChain();
        when(templateVersionDao.updateDBById(any(WfTemplateVersion.class))).thenReturn(0);
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setDsl(this.buildImportDsl());
        assertThrows(BaseException.class, () -> workflowService.importWorkflow(templateVO));
    }

    /**
     * 构造导入成功所需的创建链路mock：初始版本插入回填id、模板插入成功、按新模板id查到版本id、版本更新成功
     */
    private void mockImportCreateChain() {
        when(templateVersionDao.insertDB(any(WfTemplateVersion.class))).thenAnswer(invocation -> {
            WfTemplateVersion version = invocation.getArgument(0);
            version.setId(301L);
            return 1;
        });
        when(templateDao.insertDB(any(WfTemplate.class))).thenReturn(1);
        WfTemplateResult templateResult = new WfTemplateResult();
        templateResult.setId(217L);
        templateResult.setRevId(301L);
        when(templateDao.queryTemplate(any(WfTemplateQuery.class))).thenReturn(templateResult);
        when(templateVersionDao.updateDBById(any(WfTemplateVersion.class))).thenReturn(1);
    }

    /**
     * 构造导出用模板结果
     * @return 模板结果
     */
    private WfTemplateResult buildTemplateResult() {
        WfTemplateResult templateResult = new WfTemplateResult();
        templateResult.setId(217L);
        templateResult.setName("测试工作流");
        templateResult.setDescription("导出测试");
        templateResult.setStatus(StatusEnum.NORMAL.getValue());
        templateResult.setRevId(301L);
        return templateResult;
    }

    /**
     * 构造导出用版本结果
     * @return 版本结果
     */
    private WfTemplateVersionResult buildVersionResult() {
        WfTemplateVersionResult versionResult = new WfTemplateVersionResult();
        versionResult.setRevNum("0.3");
        versionResult.setDagJson("{\"nodes\":[{\"id\":\"start\",\"type\":\"start\"}],\"sequences\":[]}");
        versionResult.setGlobalVars("{\"city\":\"北京\"}");
        return versionResult;
    }

    /**
     * 构造合法导入DSL文本
     * @return DSL文本
     */
    private String buildImportDsl() {
        return """
                name: 导入工作流
                description: 导入描述
                status: 1
                revNum: '0.3'
                dag:
                  nodes:
                  - id: start
                    type: start
                  sequences: []
                globalVars:
                  city: 北京
                """;
    }
}