package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.llm.vo.AgentVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.llm.service.impl.AgentServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 15:30:00
 * 智能体工具调用上限取值校验测试
 */
public class AgentServiceImplTest {

    /**
     * 验证空值放行由构建期取默认，边界值1与100均校验通过
     */
    @Test
    void shouldAcceptValidMaxToolCalls() {
        AgentServiceImpl service = new AgentServiceImpl();
        Boolean nullValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", (Object) null);
        Boolean minValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", 1);
        Boolean maxValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", 100);
        assertTrue(nullValid);
        assertTrue(minValid);
        assertTrue(maxValid);
    }

    /**
     * 验证越界值0、101与负数均校验拒绝
     */
    @Test
    void shouldRejectOutOfRangeMaxToolCalls() {
        AgentServiceImpl service = new AgentServiceImpl();
        Boolean zeroValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", 0);
        Boolean overValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", 101);
        Boolean negativeValid = ReflectionTestUtils.invokeMethod(service, "isMaxToolCallsValid", -1);
        assertFalse(zeroValid);
        assertFalse(overValid);
        assertFalse(negativeValid);
    }

    /**
     * 验证创建智能体时工具调用上限越界直接返回无效参数，不进入后续落库流程
     */
    @Test
    void shouldRejectInvalidMaxToolCallsOnCreate() {
        AgentServiceImpl service = new AgentServiceImpl();
        AgentVO agentVO = new AgentVO();
        agentVO.setName("测试智能体");
        agentVO.setMaxToolCalls(0);
        ResultData<Void> result = service.createAgent(agentVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), result.getCode());
    }

    /**
     * 验证修改智能体时工具调用上限越界直接返回无效参数，不进入后续更新流程
     */
    @Test
    void shouldRejectInvalidMaxToolCallsOnUpdate() {
        AgentServiceImpl service = new AgentServiceImpl();
        AgentVO agentVO = new AgentVO();
        agentVO.setId(1L);
        agentVO.setMaxToolCalls(101);
        ResultData<Void> result = service.updateAgent(agentVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue().intValue(), result.getCode());
    }
}
