package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.config.aspectj.aspect.LogPrintAspect;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 运行日志脱敏测试
 */
class LogPrintAspectTest {

    /**
     * 验证登录返回的Session对象在运行日志中被整体替换而不会输出会话凭证
     */
    @Test
    void shouldMaskSessionReturnValue() {
        LogPrintAspect aspect = new LogPrintAspect();
        ResultData<Session> result = new ResultData<>();
        Session session = new Session();
        session.setSessionId("raw-session-id");
        result.setData(session);
        Object sanitized = ReflectionTestUtils.invokeMethod(aspect, "sanitizeReturnValue", result);
        assertEquals("[Session]", sanitized);
    }

    /**
     * 验证登录入参在运行日志中被整体替换而不会输出密码和验证码
     */
    @Test
    void shouldMaskLoginArgument() {
        LogPrintAspect aspect = new LogPrintAspect();
        LoginVO loginVO = new LoginVO();
        loginVO.setPassword("plain-password");
        loginVO.setValidateValue("123456");
        Object sanitized = ReflectionTestUtils.invokeMethod(aspect, "sanitizeArg", loginVO);
        assertEquals("[LoginVO]", sanitized);
    }
}
