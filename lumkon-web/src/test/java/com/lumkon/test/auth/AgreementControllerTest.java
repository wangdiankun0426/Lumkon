package com.lumkon.test.auth;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.result.AgreementResult;
import com.lumkon.manage.auth.IAgreementService;
import com.lumkon.web.rest.controller.manage.auth.AgreementController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertSame;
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
 * @since 2026-11-29 10:00:00
 * 用户协议查询入口测试
 */
class AgreementControllerTest {

    private IAgreementService agreementService;
    private AgreementController agreementController;

    @BeforeEach
    void setUp() {
        agreementService = mock(IAgreementService.class);
        agreementController = new AgreementController();
        ReflectionTestUtils.setField(agreementController, "agreementService", agreementService);
    }

    /**
     * 验证控制器原样委托并返回服务层同一结果实例
     */
    @Test
    void shouldDelegateToService() {
        ResultData<AgreementResult> serviceResult = new ResultData<>();
        serviceResult.setCode(ResultData.OK);
        when(agreementService.queryAgreement()).thenReturn(serviceResult);
        ResultData<AgreementResult> result = agreementController.queryAgreement();
        assertSame(serviceResult, result);
        verify(agreementService).queryAgreement();
    }
}
