package com.lumkon.test.task;

import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.entity.KgRelation;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.task.service.impl.DocumentTaskServiceImpl;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.input.Prompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-11-21 10:00:00
 * 知识图谱抽取确定性请求与跨文档去重测试
 */
public class DocumentTaskDedupTest {
    private DocumentTaskServiceImpl documentTaskService;

    @BeforeEach
    void setUp() {
        documentTaskService = new DocumentTaskServiceImpl();
    }

    /**
     * 验证抽取请求携带请求级temperature=0覆盖模型默认值，且提示词文本完整送入模型
     */
    @Test
    void shouldChatExtractWithZeroTemperature() {
        ChatModel chatModel = mock(ChatModel.class);
        AiMessage aiMessage = AiMessage.from("[]");
        ChatResponse chatResponse = ChatResponse.builder().aiMessage(aiMessage).build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(chatResponse);
        Prompt prompt = Prompt.from("抽取提示词文本");
        String response = ReflectionTestUtils.invokeMethod(documentTaskService, "chatExtract", chatModel, prompt);
        assertEquals("[]", response);
        ArgumentCaptor<ChatRequest> captor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(chatModel).chat(captor.capture());
        ChatRequest request = captor.getValue();
        Double temperature = request.parameters().temperature();
        assertEquals(0.0, temperature.doubleValue());
        assertEquals(1, request.messages().size());
    }

    /**
     * 验证同名命中存量实体时复用存量id不再入库，未命中的保持id为空待新增
     */
    @Test
    void shouldReuseExistingEntityIdByName() {
        KgEntity reused = new KgEntity();
        reused.setName("Lumkon平台");
        KgEntity fresh = new KgEntity();
        fresh.setName("知识库");
        List<KgEntity> entities = new ArrayList<>();
        entities.add(reused);
        entities.add(fresh);
        KgEntityResult existing = new KgEntityResult();
        existing.setId(11L);
        existing.setName("Lumkon平台");
        Map<String, KgEntityResult> existingMap = new HashMap<>();
        existingMap.put("Lumkon平台", existing);
        int reusedCount = ReflectionTestUtils.invokeMethod(documentTaskService, "mergeExistingEntities", entities, existingMap);
        assertEquals(1, reusedCount);
        assertEquals(11L, reused.getId());
        assertNull(fresh.getId());
    }

    /**
     * 验证命中存量三元组键的关系被移除，未命中的保留待入库
     */
    @Test
    void shouldSkipExistingRelationTriple() {
        KgRelation existingRelation = this.buildRelation(11L, 12L, "支持");
        KgRelation freshRelation = this.buildRelation(11L, 13L, "属于");
        List<KgRelation> relations = new ArrayList<>();
        relations.add(existingRelation);
        relations.add(freshRelation);
        Set<String> existingKeys = new HashSet<>();
        existingKeys.add("11_12_支持");
        int skippedCount = ReflectionTestUtils.invokeMethod(documentTaskService, "filterExistingRelations", relations, existingKeys);
        assertEquals(1, skippedCount);
        assertEquals(1, relations.size());
        assertEquals("属于", relations.get(0).getRelationType());
    }

    /**
     * 构造指定头尾实体与类型的关系
     * @param headEntityId 头实体 id
     * @param tailEntityId 尾实体 id
     * @param relationType 关系类型
     * @return 关系
     */
    private KgRelation buildRelation(Long headEntityId, Long tailEntityId, String relationType) {
        KgRelation relation = new KgRelation();
        relation.setHeadEntityId(headEntityId);
        relation.setTailEntityId(tailEntityId);
        relation.setRelationType(relationType);
        return relation;
    }
}
