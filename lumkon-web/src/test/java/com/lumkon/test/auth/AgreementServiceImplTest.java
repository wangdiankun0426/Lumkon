package com.lumkon.test.auth;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.result.AgreementResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.manage.auth.impl.AgreementServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-29 10:00:00
 * 用户协议查询服务测试
 */
class AgreementServiceImplTest {

    /**
     * 打包在主资源目录的真实协议路径
     */
    private static final String REAL_RESOURCE = "agreement/agreement.json";

    /**
     * 协议整体版本号，与资源文件保持一致
     */
    private static final String AGREEMENT_VERSION = "1.1.0";

    private AgreementServiceImpl agreementService;

    @BeforeEach
    void setUp() {
        agreementService = new AgreementServiceImpl();
    }

    /**
     * 验证真实协议资源加载成功，版本号与两篇协议的标题、章节非空
     */
    @Test
    void shouldQueryAgreementFromResource() {
        ResultData<AgreementResult> result = agreementService.queryAgreement();
        assertEquals(ResultData.OK, result.getCode());
        AgreementResult data = result.getData();
        assertNotNull(data);
        assertEquals(AGREEMENT_VERSION, data.getVersion());
        assertEquals("用户服务协议", data.getService().getTitle());
        assertEquals("隐私政策", data.getPrivacy().getTitle());
        assertNotNull(data.getService().getUpdateDate());
        assertNotNull(data.getPrivacy().getUpdateDate());
        assertTrue(!data.getService().getSections().isEmpty());
        assertTrue(!data.getPrivacy().getSections().isEmpty());
        assertNotNull(data.getService().getSections().get(0).getParagraphs());
    }

    /**
     * 验证二次调用命中内存缓存，返回同一协议实例
     */
    @Test
    void shouldReturnCachedInstanceOnSecondQuery() {
        ResultData<AgreementResult> first = agreementService.queryAgreement();
        ResultData<AgreementResult> second = agreementService.queryAgreement();
        assertEquals(ResultData.OK, first.getCode());
        assertSame(first.getData(), second.getData());
    }

    /**
     * 验证资源文件不存在时返回系统异常且不返回数据
     */
    @Test
    void shouldFailWhenResourceMissing() {
        ReflectionTestUtils.setField(agreementService, "agreementResource", "agreement/agreement-not-exist.json");
        ResultData<AgreementResult> result = agreementService.queryAgreement();
        assertEquals(ErrorCodeEnum.SYSTEM_ERROR.getValue(), result.getCode());
        assertNull(result.getData());
    }

    /**
     * 验证资源文件为非法json时返回系统异常且不缓存
     */
    @Test
    void shouldFailWhenResourceBroken() {
        ReflectionTestUtils.setField(agreementService, "agreementResource", "agreement/agreement-broken.json");
        ResultData<AgreementResult> result = agreementService.queryAgreement();
        assertEquals(ErrorCodeEnum.SYSTEM_ERROR.getValue(), result.getCode());
        assertNull(result.getData());
    }

    /**
     * 验证资源结构缺少版本号与隐私政策时校验不通过返回系统异常
     */
    @Test
    void shouldFailWhenContentIncomplete() {
        ReflectionTestUtils.setField(agreementService, "agreementResource", "agreement/agreement-incomplete.json");
        ResultData<AgreementResult> result = agreementService.queryAgreement();
        assertEquals(ErrorCodeEnum.SYSTEM_ERROR.getValue(), result.getCode());
        assertNull(result.getData());
    }

    /**
     * 验证加载失败后资源恢复即自动重试成功，失败结果未被缓存毒化
     */
    @Test
    void shouldRecoverAfterFailure() {
        ReflectionTestUtils.setField(agreementService, "agreementResource", "agreement/agreement-broken.json");
        ResultData<AgreementResult> failed = agreementService.queryAgreement();
        assertEquals(ErrorCodeEnum.SYSTEM_ERROR.getValue(), failed.getCode());
        ReflectionTestUtils.setField(agreementService, "agreementResource", REAL_RESOURCE);
        ResultData<AgreementResult> recovered = agreementService.queryAgreement();
        assertEquals(ResultData.OK, recovered.getCode());
        assertNotNull(recovered.getData());
    }
}
