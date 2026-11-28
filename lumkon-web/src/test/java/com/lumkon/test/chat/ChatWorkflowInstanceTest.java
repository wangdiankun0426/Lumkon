package com.lumkon.test.chat;

import com.lumkon.chat.service.impl.ChatMsgServiceImpl;
import com.lumkon.common.bean.chat.entity.ChatMsgAtt;
import com.lumkon.common.bean.chat.query.ChatMsgAttQuery;
import com.lumkon.common.bean.chat.result.ChatMsgAttResult;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.enums.ChatMsgAttTypeEnum;
import com.lumkon.dao.chat.ChatMsgAttDao;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.verification.VerificationMode;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doAnswer;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 聊天工作流实例附件落库与历史恢复测试
 */
public class ChatWorkflowInstanceTest {

    /**
     * 验证同一实例重复登记时只保存一条WORKFLOW_INSTANCE附件并返回实时卡片数据
     */
    @Test
    void shouldSaveWorkflowInstanceAttWithDedup() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgAttDao stubbedDao = doAnswer(invocation -> {
            ChatMsgAtt att = invocation.getArgument(0);
            att.setId(901L);
            return 1;
        }).when(chatMsgAttDao);
        ChatMsgAtt anyAtt = any(ChatMsgAtt.class);
        stubbedDao.insertDB(anyAtt);
        WfSyncResult execution = new WfSyncResult();
        execution.setInstanceId(100L);
        execution.setTemplateName("翻译流");
        List<WfSyncResult> executions = List.of(execution, execution);
        List<ChatMsgAttResult> results = ReflectionTestUtils.invokeMethod(
                service, "saveWorkflowInstanceAttList", 499L, executions);
        ArgumentCaptor<ChatMsgAtt> attCaptor = ArgumentCaptor.forClass(ChatMsgAtt.class);
        VerificationMode once = times(1);
        ChatMsgAttDao verifiedDao = verify(chatMsgAttDao, once);
        ChatMsgAtt capturedAtt = attCaptor.capture();
        verifiedDao.insertDB(capturedAtt);
        ChatMsgAtt att = attCaptor.getValue();
        Integer expectedMsgAttType = ChatMsgAttTypeEnum.WORKFLOW_INSTANCE.getValue();
        Integer actualMsgAttType = att.getMsgAttType();
        assertEquals(expectedMsgAttType, actualMsgAttType);
        Long actualObjId = att.getObjId();
        assertEquals(100L, actualObjId);
        int resultSize = results.size();
        assertEquals(1, resultSize);
        ChatMsgAttResult firstResult = results.get(0);
        String actualObjName = firstResult.getObjName();
        assertEquals("翻译流", actualObjName);
    }

    /**
     * 验证历史消息按WORKFLOW_INSTANCE类型独立回查并挂载，不与RAG引用和图片附件混用
     */
    @Test
    void shouldSupplyWorkflowInstancesInHistory() {
        ChatMsgServiceImpl service = new ChatMsgServiceImpl();
        ChatMsgAttDao chatMsgAttDao = mock(ChatMsgAttDao.class);
        ReflectionTestUtils.setField(service, "chatMsgAttDao", chatMsgAttDao);
        ChatMsgResult item = new ChatMsgResult();
        item.setId(499L);
        item.setSenderId(20L);
        item.setReceiverId(20L);
        List<ChatMsgResult> list = new ArrayList<>();
        list.add(item);
        ChatMsgAttResult workflowAtt = new ChatMsgAttResult();
        workflowAtt.setMsgId(499L);
        workflowAtt.setObjId(100L);
        workflowAtt.setObjName("翻译流");
        ChatMsgAttDao stubbedDao = doAnswer(invocation -> {
            ChatMsgAttQuery query = invocation.getArgument(0);
            Integer expectedMsgAttType = ChatMsgAttTypeEnum.WORKFLOW_INSTANCE.getValue();
            Integer actualMsgAttType = query.getMsgAttType();
            if (expectedMsgAttType.equals(actualMsgAttType)) {
                return List.of(workflowAtt);
            }
            return new ArrayList<>();
        }).when(chatMsgAttDao);
        ChatMsgAttQuery anyQuery = any(ChatMsgAttQuery.class);
        stubbedDao.queryChatMsgAttList(anyQuery);
        ReflectionTestUtils.invokeMethod(service, "supplyList", list);
        List<ChatMsgAttResult> workflowInstances = item.getWorkflowInstances();
        int instanceCount = workflowInstances.size();
        assertEquals(1, instanceCount);
        ChatMsgAttResult firstInstance = workflowInstances.get(0);
        Long actualObjId = firstInstance.getObjId();
        assertEquals(100L, actualObjId);
        String actualObjName = firstInstance.getObjName();
        assertEquals("翻译流", actualObjName);
    }
}
