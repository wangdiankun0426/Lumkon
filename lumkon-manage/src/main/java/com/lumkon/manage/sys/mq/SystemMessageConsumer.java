package com.lumkon.manage.sys.mq;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.constant.MqQueueKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.sys.IMessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Argument;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 21:00:00
 * 系统通知消息消费者，落库消息中心
 */
@Component
public class SystemMessageConsumer {
    private final static Logger logger = LoggerFactory.getLogger(SystemMessageConsumer.class);
    @Autowired
    private IMessageService messageService;

    /**
     * 消费系统通知消息，启动时自动声明队列与绑定并挂载死信路由
     * @param msg 消息内容
     */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = MqQueueKey.SYS_MSG, arguments = {
                    @Argument(name = "x-dead-letter-exchange", value = MqQueueKey.LUMKON_DLX),
                    @Argument(name = "x-dead-letter-routing-key", value = MqQueueKey.SYS_MSG_KEY)
            }),
            exchange = @Exchange(value = MqQueueKey.LUMKON_EXCHANGE, type = ExchangeTypes.DIRECT),
            key = MqQueueKey.SYS_MSG_KEY
    ))
    public void handleSystemMessage(String msg) {
        if (StringUtil.isBlank(msg)) {
            throw new AmqpRejectAndDontRequeueException("sys message payload empty");
        }
        MessageVO messageVO;
        try {
            messageVO = JsonUtil.toObject(msg, MessageVO.class);
        } catch (RuntimeException exception) {
            logger.warn("sys message payload invalid");
            throw new AmqpRejectAndDontRequeueException("sys message payload invalid");
        }
        if (messageVO == null) {
            throw new AmqpRejectAndDontRequeueException("sys message required field missing");
        }
        ResultData<Void> result = messageService.createMessage(messageVO);
        if (result == null) {
            throw new IllegalStateException("sys message service empty result");
        }
        int code = result.getCode();
        if (code == ResultData.OK) {
            return;
        }
        if (code == ErrorCodeEnum.INVALID_PARAM.getValue()) {
            logger.warn("sys message rejected, code={}", code);
            throw new AmqpRejectAndDontRequeueException("sys message rejected");
        }
        logger.error("sys message insert failed, code={}", code);
        throw new IllegalStateException("sys message insert failed");
    }
}
