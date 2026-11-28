package com.lumkon.test.system;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.sys.IMessageService;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.rabbitmq.MqConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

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
 * @since 2026-11-24 09:40:00
 * mq消息消费者系统通知与死信测试
 */
class MqConsumerTest {

    private IMessageService messageService;
    private MqConsumer mqConsumer;

    @BeforeEach
    void setUp() {
        messageService = mock(IMessageService.class);
        mqConsumer = new MqConsumer();
        ReflectionTestUtils.setField(mqConsumer, "messageService", messageService);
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
        assertDoesNotThrow(() -> mqConsumer.handleSystemMessage(payload));
        verify(messageService).createMessage(any(MessageVO.class));
    }

    /**
     * 验证非法JSON立即进入不重试拒绝分支且不会调用保存服务
     */
    @Test
    void shouldRejectMalformedSysPayload() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> mqConsumer.handleSystemMessage("not-json"));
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
        assertThrows(IllegalStateException.class, () -> mqConsumer.handleSystemMessage(payload));
    }

    /**
     * 验证携带死信头信息的消息能解析来源队列与原因并正常确认
     */
    @Test
    void shouldLogDeadLetterWithDeathInfo() {
        MessageProperties properties = new MessageProperties();
        Map<String, Object> death = Map.of("queue", "sysMsg", "reason", "rejected");
        List<Map<String, Object>> deathList = List.of(death);
        properties.setHeader("x-death", deathList);
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        Message message = new Message(body, properties);
        assertDoesNotThrow(() -> mqConsumer.handleDeadMessage(message));
    }

    /**
     * 验证缺失死信头信息的消息走兜底日志分支且不抛异常避免死信循环
     */
    @Test
    void shouldLogDeadLetterWithoutDeathInfo() {
        MessageProperties properties = new MessageProperties();
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        Message message = new Message(body, properties);
        assertDoesNotThrow(() -> mqConsumer.handleDeadMessage(message));
    }
}