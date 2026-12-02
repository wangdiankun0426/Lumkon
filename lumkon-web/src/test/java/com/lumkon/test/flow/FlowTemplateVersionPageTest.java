package com.lumkon.test.flow;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.flow.query.FlowTemplateQuery;
import com.lumkon.common.bean.flow.query.FlowTemplateVersionQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
import com.lumkon.common.bean.flow.result.FlowTemplateVersionResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.flow.FlowTemplateDao;
import com.lumkon.dao.flow.FlowTemplateVersionDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.flow.service.impl.TemplateVersionServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-12-02 16:00:00
 * 流程模板版本分页测试，校验模板归属校验与有效版本过滤
 */
public class FlowTemplateVersionPageTest {
    private final static Long TEMPLATE_ID = 20L;
    private final static Long TENANT_ID = 103L;
    private final static Long VERSION_ID = 30L;
    private final static String REV_NUM = "1.0";
    private TemplateVersionServiceImpl versionService;
    private FlowTemplateVersionDao templateVersionDao;
    private FlowTemplateDao templateDao;

    @BeforeEach
    void setUp() {
        versionService = new TemplateVersionServiceImpl();
        templateVersionDao = mock(FlowTemplateVersionDao.class);
        templateDao = mock(FlowTemplateDao.class);
        ReflectionTestUtils.setField(versionService, "templateversionDao", templateVersionDao);
        ReflectionTestUtils.setField(versionService, "templateDao", templateDao);
        ReflectionTestUtils.setField(versionService, "userDao", mock(UserDao.class));
        Session session = new Session();
        session.setUserId(201L);
        session.setTenantId(TENANT_ID);
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 模板归属校验通过后返回有效版本分页列表
     */
    @Test
    void shouldPageVersionsAfterTemplateScopeCheck() {
        when(templateDao.queryTemplate(any(FlowTemplateQuery.class))).thenReturn(this.buildTemplateResult());
        when(templateVersionDao.queryTemplateVersionCount(any(FlowTemplateVersionQuery.class))).thenReturn(1);
        when(templateVersionDao.queryTemplateVersionList(any(FlowTemplateVersionQuery.class))).thenReturn(List.of(this.buildVersionResult()));
        FlowTemplateVersionQuery query = this.buildQuery();
        ResultData<PageResult<FlowTemplateVersionResult>> result = versionService.pageTemplateVersionList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertNotNull(result.getData());
        assertEquals(1, result.getData().getTotal());
        assertEquals(VERSION_ID, result.getData().getRows().get(0).getId());
        verify(templateDao).queryTemplate(any(FlowTemplateQuery.class));
    }

    /**
     * 模板不存在于当前租户时返回模板不存在，不查询版本
     */
    @Test
    void shouldRejectVersionPageWhenTemplateAbsent() {
        when(templateDao.queryTemplate(any(FlowTemplateQuery.class))).thenReturn(null);
        ResultData<PageResult<FlowTemplateVersionResult>> result = versionService.pageTemplateVersionList(this.buildQuery());
        assertEquals(ErrorCodeEnum.FLOW_TEMPLATE_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 缺少模板 id 时返回参数错误
     */
    @Test
    void shouldRejectVersionPageWithoutTemplateId() {
        FlowTemplateVersionQuery query = new FlowTemplateVersionQuery();
        ResultData<PageResult<FlowTemplateVersionResult>> result = versionService.pageTemplateVersionList(query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
    }

    /**
     * 构建版本分页查询参数
     * @return 查询参数
     */
    private FlowTemplateVersionQuery buildQuery() {
        FlowTemplateVersionQuery query = new FlowTemplateVersionQuery();
        query.setTemplateId(TEMPLATE_ID);
        query.setPageNo(1);
        query.setPageSize(10);
        return query;
    }

    /**
     * 构建流程模板记录
     * @return 流程模板记录
     */
    private FlowTemplateResult buildTemplateResult() {
        FlowTemplateResult templateResult = new FlowTemplateResult();
        templateResult.setId(TEMPLATE_ID);
        templateResult.setTenantId(TENANT_ID);
        return templateResult;
    }

    /**
     * 构建流程模板版本记录
     * @return 版本记录
     */
    private FlowTemplateVersionResult buildVersionResult() {
        FlowTemplateVersionResult versionResult = new FlowTemplateVersionResult();
        versionResult.setId(VERSION_ID);
        versionResult.setTemplateId(TEMPLATE_ID);
        versionResult.setRevNum(REV_NUM);
        return versionResult;
    }
}