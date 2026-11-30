package com.lumkon.test.enums;

import com.lumkon.common.enums.ErrorCodeEnum;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 17:30:00
 * 错误码枚举唯一性回归测试
 */
public class ErrorCodeEnumTest {

    /**
     * 验证全枚举状态码互不重复，同码会让 indexOf 反查被先声明者永久遮蔽
     */
    @Test
    void shouldHaveUniqueErrorCode() {
        Set<Integer> usedCodes = new HashSet<>();
        for (ErrorCodeEnum item : ErrorCodeEnum.values()) {
            Integer value = item.getValue();
            boolean added = usedCodes.add(value);
            if (!added) {
                fail("duplicate error code: " + value);
            }
        }
    }

    /**
     * 验证 607 与 611 修正后可各自反查到对应枚举，邮箱不存在与未知登录类型语义互不串扰
     */
    @Test
    void shouldResolveEmailAndLoginTypeCodes() {
        ErrorCodeEnum emailEnum = ErrorCodeEnum.indexOf(607);
        ErrorCodeEnum loginTypeEnum = ErrorCodeEnum.indexOf(611);
        assertEquals(ErrorCodeEnum.EMAIL_NOT_EXIST, emailEnum);
        assertEquals(ErrorCodeEnum.LOGIN_TYPE_UNKNOWN, loginTypeEnum);
    }
}
