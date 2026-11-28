package com.lumkon.test.llm;

import com.lumkon.common.enums.ModelErrorTypeEnum;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.AgentToolLimitException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:30:00
 * Agent工具循环守卫计数与超限测试
 */
public class AgentToolGuardTest {

    /**
     * 验证总上限允许N次放行、第N+1次抛出不可重试的超限异常且携带中文总上限提示
     */
    @Test
    void shouldAllowUpToTotalLimitAndRejectNext() {
        AgentToolGuard guard = new AgentToolGuard();
        for (int i = 0; i < 3; i++) {
            int index = i;
            assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"i\":" + index + "}", 3));
        }
        AgentToolLimitException exception = assertThrows(AgentToolLimitException.class,
                () -> guard.check(1L, "tool", "{\"i\":3}", 3));
        assertEquals(ModelErrorTypeEnum.INVALID, exception.getErrorType());
        assertFalse(exception.isRetryable());
        assertEquals("工具调用已达上限，本次回答已终止", exception.getUserMessage());
    }

    /**
     * 验证同工具同参数连续调用允许5次、第6次抛出连续超限异常且携带中文重复调用提示
     */
    @Test
    void shouldRejectSixthConsecutiveSameCall() {
        AgentToolGuard guard = new AgentToolGuard();
        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"q\":\"a\"}", 20));
        }
        AgentToolLimitException exception = assertThrows(AgentToolLimitException.class,
                () -> guard.check(1L, "tool", "{\"q\":\"a\"}", 20));
        assertEquals("检测到重复工具调用，本次回答已终止", exception.getUserMessage());
    }

    /**
     * 验证中间插入不同参数调用后连续计数重置，原参数重新累计5次仍放行、第6次才拒绝
     */
    @Test
    void shouldResetConsecutiveWhenCallChanges() {
        AgentToolGuard guard = new AgentToolGuard();
        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"q\":\"a\"}", 20));
        }
        assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"q\":\"b\"}", 20));
        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"q\":\"a\"}", 20));
        }
        assertThrows(AgentToolLimitException.class,
                () -> guard.check(1L, "tool", "{\"q\":\"a\"}", 20));
    }

    /**
     * 验证reset后计数清零，已达总上限的会话重置后可重新放行满额调用
     */
    @Test
    void shouldClearCountOnReset() {
        AgentToolGuard guard = new AgentToolGuard();
        guard.check(1L, "tool", "{\"i\":1}", 2);
        guard.check(1L, "tool", "{\"i\":2}", 2);
        guard.reset(1L);
        assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"i\":1}", 2));
        assertDoesNotThrow(() -> guard.check(1L, "tool", "{\"i\":2}", 2));
    }

    /**
     * 验证不同memoryId计数互相隔离，一个会话超限不影响另一个会话放行
     */
    @Test
    void shouldIsolateMemoryIds() {
        AgentToolGuard guard = new AgentToolGuard();
        guard.check(1L, "tool", "{\"i\":1}", 1);
        assertThrows(AgentToolLimitException.class,
                () -> guard.check(1L, "tool", "{\"i\":2}", 1));
        assertDoesNotThrow(() -> guard.check(2L, "tool", "{\"i\":1}", 1));
    }

    /**
     * 验证memoryId为空时跳过计数，连续大量调用也不触发超限
     */
    @Test
    void shouldSkipNullMemoryId() {
        AgentToolGuard guard = new AgentToolGuard();
        for (int i = 0; i < 30; i++) {
            assertDoesNotThrow(() -> guard.check(null, "tool", "{\"q\":\"a\"}", 1));
        }
    }

    /**
     * 验证参数JSON串为空时按同一调用标识累计，连续5次放行、第6次拒绝
     */
    @Test
    void shouldTolerateNullArguments() {
        AgentToolGuard guard = new AgentToolGuard();
        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> guard.check(1L, "tool", null, 20));
        }
        assertThrows(AgentToolLimitException.class,
                () -> guard.check(1L, "tool", null, 20));
    }
}
