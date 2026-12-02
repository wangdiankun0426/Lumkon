package com.lumkon.test.flow;

import com.lumkon.common.bean.flow.query.FlowInstanceQuery;
import com.lumkon.common.bean.flow.result.FlowInstanceCopyResult;
import com.lumkon.common.bean.flow.result.FlowInstanceResult;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
import com.lumkon.common.bean.flow.result.FlowTemplateVersionResult;
import com.lumkon.common.enums.FlowTypeEnum;
import com.lumkon.dao.flow.FlowInstanceDao;
import com.lumkon.dao.flow.FlowTemplateDao;
import com.lumkon.dao.flow.FlowTemplateVersionDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.flow.service.impl.FlowInstanceCopyServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 11:00:00
 * 抄送列表数据补全测试，校验版本号按流程实例的模板版本补全
 */
public class FlowInstanceCopySupplyListTest {
    private final static Long INSTANCE_ID = 10L;
    private final static Long TEMPLATE_ID = 20L;
    private final static Long TEMPLATE_REV_ID = 30L;
    private final static String INSTANCE_NAME = "采购申请";
    private final static String INSTANCE_NO = "NL20261202001";
    private final static String REV_NUM = "V2.0";
    private final static Integer INSTANCE_STATUS = 2;
    private final static Integer INSTANCE_LEVEL = 1;
    private FlowInstanceCopyServiceImpl instanceCopyService;
    private FlowInstanceDao instanceDao;
    private FlowTemplateDao templateDao;
    private FlowTemplateVersionDao templateVersionDao;

    @BeforeEach
    void setUp() {
        instanceCopyService = new FlowInstanceCopyServiceImpl();
        instanceDao = mock(FlowInstanceDao.class);
        templateDao = mock(FlowTemplateDao.class);
        templateVersionDao = mock(FlowTemplateVersionDao.class);
        UserDao userDao = mock(UserDao.class);
        ReflectionTestUtils.setField(instanceCopyService, "instanceDao", instanceDao);
        ReflectionTestUtils.setField(instanceCopyService, "templateDao", templateDao);
        ReflectionTestUtils.setField(instanceCopyService, "templateVersionDao", templateVersionDao);
        ReflectionTestUtils.setField(instanceCopyService, "userDao", userDao);
    }

    /**
     * 抄送记录对应的实例存在模板版本时，按模板版本id补全版本号
     */
    @Test
    void shouldSupplyRevNumFromTemplateVersion() {
        FlowInstanceCopyResult copyResult = this.buildCopyResult();
        when(instanceDao.queryInstanceList(any(FlowInstanceQuery.class))).thenReturn(List.of(this.buildInstanceResult(TEMPLATE_REV_ID)));
        when(templateDao.queryTemplateList(any())).thenReturn(List.of(this.buildTemplateResult()));
        when(templateVersionDao.queryTemplateVersionList(any())).thenReturn(List.of(this.buildTemplateVersionResult()));
        ReflectionTestUtils.invokeMethod(instanceCopyService, "supplyList", List.of(copyResult));
        assertEquals(REV_NUM, copyResult.getRevNum());
        assertEquals(INSTANCE_NO, copyResult.getInstanceNo());
    }

    /**
     * 实例缺少模板版本id时不查询模板版本，版本号保持为空
     */
    @Test
    void shouldKeepRevNumEmptyWhenTemplateRevIdAbsent() {
        FlowInstanceCopyResult copyResult = this.buildCopyResult();
        when(instanceDao.queryInstanceList(any(FlowInstanceQuery.class))).thenReturn(List.of(this.buildInstanceResult(null)));
        when(templateDao.queryTemplateList(any())).thenReturn(List.of(this.buildTemplateResult()));
        ReflectionTestUtils.invokeMethod(instanceCopyService, "supplyList", List.of(copyResult));
        assertNull(copyResult.getRevNum());
        assertEquals(INSTANCE_NAME, copyResult.getName());
        verifyNoInteractions(templateVersionDao);
    }

    /**
     * 构建抄送列表记录
     * @return 抄送列表记录
     */
    private FlowInstanceCopyResult buildCopyResult() {
        FlowInstanceCopyResult copyResult = new FlowInstanceCopyResult();
        copyResult.setInstanceId(INSTANCE_ID);
        return copyResult;
    }

    /**
     * 构建流程实例记录
     * @param templateRevId 模板版本id
     * @return 流程实例记录
     */
    private FlowInstanceResult buildInstanceResult(Long templateRevId) {
        FlowInstanceResult instanceResult = new FlowInstanceResult();
        instanceResult.setId(INSTANCE_ID);
        instanceResult.setTemplateId(TEMPLATE_ID);
        instanceResult.setTemplateRevId(templateRevId);
        instanceResult.setName(INSTANCE_NAME);
        instanceResult.setInstanceNo(INSTANCE_NO);
        instanceResult.setStatus(INSTANCE_STATUS);
        instanceResult.setLevel(INSTANCE_LEVEL);
        return instanceResult;
    }

    /**
     * 构建流程模板记录
     * @return 流程模板记录
     */
    private FlowTemplateResult buildTemplateResult() {
        FlowTemplateResult templateResult = new FlowTemplateResult();
        templateResult.setId(TEMPLATE_ID);
        templateResult.setType(FlowTypeEnum.NORMAL.getValue());
        return templateResult;
    }

    /**
     * 构建流程模板版本记录
     * @return 流程模板版本记录
     */
    private FlowTemplateVersionResult buildTemplateVersionResult() {
        FlowTemplateVersionResult versionResult = new FlowTemplateVersionResult();
        versionResult.setId(TEMPLATE_REV_ID);
        versionResult.setRevNum(REV_NUM);
        return versionResult;
    }
}