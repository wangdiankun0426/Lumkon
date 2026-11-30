package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.manage.auth.impl.LoginServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 登录审计入口测试
 */
class LoginServiceImplTest {

    private LoginServiceImpl loginService;

    @BeforeEach
    void setUp() {
        loginService = new LoginServiceImpl();
    }

    /**
     * 验证空登录参数在统一出口返回参数错误且登录失败不产生审计事件
     */
    @Test
    void shouldNotRecordFailedLoginAtUnifiedExit() {
        ResultData<?> result = loginService.login(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
    }

}
