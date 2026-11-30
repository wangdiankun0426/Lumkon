package com.lumkon.test.system;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.manage.sys.IMessageService;
import com.lumkon.manage.sys.mq.SystemMessageConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * @since 2026-11-30 21:10:00
 * 系统通知消费者落库与异常语义测试
 */
public class SystemMessageConsumerTest {
    private IMessageService messageService;
    private SystemMessageConsumer consumer;

    @BeforeEach
    void setUp() {
        messageService = mock(IMessageService.class);
        consumer = new SystemMessageConsumer();
        ReflectionTestUtils.setField(consumer, "messageService", messageService);
    }

    /**
     * 验证合法系统通知保存成功后正常返回并由监听容器确认消息
     */
    @Test
    void shouldAcceptValidSysMessage() {
        MessageVO messageVO = new MessageVO();
        messageVO.setType(1);
        messageVO.setTitle("测试通知");
        ResultData<Void> result = new ResultData<>();
        result.setCode(ResultData.OK);
        when(messageService.createMessage(any(MessageVO.class))).thenReturn(result);
        String payload = JsonUtil.toString(messageVO);
        assertDoesNotThrow(() -> consumer.handleSystemMessage(payload));
        verify(messageService).createMessage(any(MessageVO.class));
    }

    /**
     * 验证非法JSON立即进入不重试拒绝分支且不会调用保存服务
     */
    @Test
    void shouldRejectMalformedSysPayload() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.handleSystemMessage("not-json"));
        verifyNoInteractions(messageService);
    }

    /**
     * 验证数据库保存失败时抛出可重试异常交由全局重试配置退避处理
     */
    @Test
    void shouldRetryWhenSysInsertFails() {
        MessageVO messageVO = new MessageVO();
        messageVO.setType(1);
        ResultData<Void> result = new ResultData<>();
        result.setCode(508);
        when(messageService.createMessage(any(MessageVO.class))).thenReturn(result);
        String payload = JsonUtil.toString(messageVO);
        assertThrows(IllegalStateException.class, () -> consumer.handleSystemMessage(payload));
    }
}
