package com.lumkon.test.flow;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.flow.entity.FlowTemplateFavorite;
import com.lumkon.common.bean.flow.query.FlowTemplateQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
import com.lumkon.common.bean.flow.vo.FlowTemplateFavoriteVO;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.dao.flow.FlowTemplateDao;
import com.lumkon.dao.flow.FlowTemplateFavoriteDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.flow.service.impl.TemplateServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 14:20:00
 * 流程模板收藏服务测试，校验幂等收藏、取消收藏与列表查询
 */
class TemplateServiceImplTest {

    private static final Long USER_ID = 201L;
    private static final Long TENANT_ID = 103L;
    private static final Long TEMPLATE_ID = 110000000011L;
    private TemplateServiceImpl templateService;
    private FlowTemplateDao templateDao;
    private FlowTemplateFavoriteDao templateFavoriteDao;

    @BeforeEach
    void setUp() {
        templateService = new TemplateServiceImpl();
        templateDao = mock(FlowTemplateDao.class);
        templateFavoriteDao = mock(FlowTemplateFavoriteDao.class);
        UserDao userDao = mock(UserDao.class);
        ReflectionTestUtils.setField(templateService, "templateDao", templateDao);
        ReflectionTestUtils.setField(templateService, "templateFavoriteDao", templateFavoriteDao);
        ReflectionTestUtils.setField(templateService, "userDao", userDao);
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 收藏已开启模板时按当前用户与模板租户新增收藏记录
     */
    @Test
    void shouldCreateFavoriteForActiveTemplate() {
        when(templateDao.queryTemplate(any(FlowTemplateQuery.class))).thenReturn(this.buildTemplate(StatusEnum.NORMAL.getValue()));
        when(templateFavoriteDao.queryFavorite(USER_ID, TEMPLATE_ID)).thenReturn(null);
        when(templateFavoriteDao.insertDB(any(FlowTemplateFavorite.class))).thenReturn(1);
        ResultData<Void> result = templateService.favoriteTemplate(this.buildFavoriteVO());
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<FlowTemplateFavorite> captor = ArgumentCaptor.forClass(FlowTemplateFavorite.class);
        verify(templateFavoriteDao).insertDB(captor.capture());
        FlowTemplateFavorite saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertEquals(TEMPLATE_ID, saved.getTemplateId());
        assertEquals(TENANT_ID, saved.getTenantId());
    }

    /**
     * 重复收藏已失效记录时恢复为有效且不新增记录
     */
    @Test
    void shouldReactivateDeletedFavorite() {
        when(templateDao.queryTemplate(any(FlowTemplateQuery.class))).thenReturn(this.buildTemplate(StatusEnum.NORMAL.getValue()));
        FlowTemplateFavorite existing = new FlowTemplateFavorite();
        existing.setId(9L);
        existing.setDeleteFlag(DeleteFlagEnum.DELETED.getValue());
        when(templateFavoriteDao.queryFavorite(USER_ID, TEMPLATE_ID)).thenReturn(existing);
        when(templateFavoriteDao.updateDBById(any(FlowTemplateFavorite.class))).thenReturn(1);
        ResultData<Void> result = templateService.favoriteTemplate(this.buildFavoriteVO());
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<FlowTemplateFavorite> captor = ArgumentCaptor.forClass(FlowTemplateFavorite.class);
        verify(templateFavoriteDao).updateDBById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertEquals(1, captor.getValue().getDeleteFlag());
        verify(templateFavoriteDao, never()).insertDB(any(FlowTemplateFavorite.class));
    }

    /**
     * 已关闭模板不允许收藏
     */
    @Test
    void shouldRejectFavoriteForClosedTemplate() {
        when(templateDao.queryTemplate(any(FlowTemplateQuery.class))).thenReturn(this.buildTemplate(StatusEnum.ABNORMAL.getValue()));
        ResultData<Void> result = templateService.favoriteTemplate(this.buildFavoriteVO());
        assertEquals(ErrorCodeEnum.FLOW_TEMPLATE_NOT_EXIST.getValue(), result.getCode());
        verifyNoInteractions(templateFavoriteDao);
    }

    /**
     * 取消收藏时逻辑删除有效收藏记录
     */
    @Test
    void shouldUnfavoriteExistingFavorite() {
        FlowTemplateFavorite existing = new FlowTemplateFavorite();
        existing.setId(9L);
        existing.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        when(templateFavoriteDao.queryFavorite(USER_ID, TEMPLATE_ID)).thenReturn(existing);
        when(templateFavoriteDao.deleteDBById(any(FlowTemplateFavorite.class))).thenReturn(1);
        ResultData<Void> result = templateService.unfavoriteTemplate(this.buildFavoriteVO());
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<FlowTemplateFavorite> captor = ArgumentCaptor.forClass(FlowTemplateFavorite.class);
        verify(templateFavoriteDao).deleteDBById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
    }

    /**
     * 收藏列表返回当前用户收藏的模板并标记收藏状态
     */
    @Test
    void shouldQueryFavoriteTemplateList() {
        FlowTemplateResult row = new FlowTemplateResult();
        row.setId(TEMPLATE_ID);
        row.setName("请假流程");
        row.setStatus(StatusEnum.NORMAL.getValue());
        when(templateFavoriteDao.queryFavoriteTemplateList(USER_ID, TENANT_ID)).thenReturn(List.of(row));
        when(templateFavoriteDao.queryFavoriteTemplateIds(USER_ID, TENANT_ID)).thenReturn(List.of(TEMPLATE_ID));
        ResultData<List<FlowTemplateResult>> result = templateService.queryFavoriteTemplateList();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().size());
        assertEquals("请假流程", result.getData().get(0).getName());
        assertTrue(result.getData().get(0).getFavorite());
    }

    /**
     * 模板分页列表按当前用户收藏结果回填收藏标记
     */
    @Test
    void shouldMarkFavoriteInPageList() {
        FlowTemplateResult row = new FlowTemplateResult();
        row.setId(TEMPLATE_ID);
        row.setName("请假流程");
        row.setStatus(StatusEnum.NORMAL.getValue());
        when(templateDao.queryTemplateCount(any(FlowTemplateQuery.class))).thenReturn(1);
        when(templateDao.queryTemplateList(any(FlowTemplateQuery.class))).thenReturn(List.of(row));
        when(templateFavoriteDao.queryFavoriteTemplateIds(USER_ID, TENANT_ID)).thenReturn(List.of(TEMPLATE_ID));
        ResultData<PageResult<FlowTemplateResult>> result = templateService.pageTemplateList(new FlowTemplateQuery());
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().getRows().size());
        assertTrue(result.getData().getRows().get(0).getFavorite());
    }

    /**
     * 构造收藏参数
     * @return 收藏参数
     */
    private FlowTemplateFavoriteVO buildFavoriteVO() {
        FlowTemplateFavoriteVO favoriteVO = new FlowTemplateFavoriteVO();
        favoriteVO.setTemplateId(TEMPLATE_ID);
        return favoriteVO;
    }

    /**
     * 构造模板查询结果
     * @param status 模板状态
     * @return 模板结果
     */
    private FlowTemplateResult buildTemplate(Integer status) {
        FlowTemplateResult template = new FlowTemplateResult();
        template.setId(TEMPLATE_ID);
        template.setTenantId(TENANT_ID);
        template.setStatus(status);
        template.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        return template;
    }
}