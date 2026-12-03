package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ModelTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.llm.model.factory.ModelFactory;
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 默认视觉模型选取测试
 */
public class ModelFactoryVisionTest {
    private ModelFactory modelFactory;
    private ModelDao modelDao;

    @BeforeEach
    void setUp() {
        modelFactory = spy(new ModelFactory());
        modelDao = mock(ModelDao.class);
        ReflectionTestUtils.setField(modelFactory, "modelDao", modelDao);
    }

    /**
     * 验证视觉模型查询口径为语言类型且支持图片输入且启用全量，选取健康优先权重最高者
     */
    @Test
    void shouldSelectHealthyVisionModelWithHighestWeight() {
        ModelResult abnormalHeavy = this.createModel(1L, 2, 9999);
        ModelResult healthyLight = this.createModel(2L, 1, 200);
        List<ModelResult> modelList = List.of(abnormalHeavy, healthyLight);
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(modelList);
        ChatModel chatModel = mock(ChatModel.class);
        doReturn(chatModel).when(modelFactory).getChatModel(anyLong());
        ChatModel actual = modelFactory.getDefaultVisionChatModel();
        assertSame(chatModel, actual);
        verify(modelFactory).getChatModel(2L);
        ArgumentCaptor<ModelQuery> queryCaptor = ArgumentCaptor.forClass(ModelQuery.class);
        verify(modelDao).queryModelList(queryCaptor.capture());
        ModelQuery query = queryCaptor.getValue();
        assertEquals(ModelTypeEnum.LANGUAGE.getType(), query.getType());
        assertEquals(StatusEnum.NORMAL.getValue(), query.getSupportVision());
        assertEquals(StatusEnum.NORMAL.getValue(), query.getStatus());
        assertEquals(false, query.isPage());
    }

    /**
     * 验证无支持图片输入的启用模型时返回空值交由调用方兜底，不抛异常中断图片解析链路
     */
    @Test
    void shouldReturnNullWhenNoVisionModel() {
        when(modelDao.queryModelList(any(ModelQuery.class))).thenReturn(List.of());
        ChatModel actual = modelFactory.getDefaultVisionChatModel();
        assertNull(actual);
    }

    /**
     * 构造视觉选取模型测试数据
     * @param id 模型id
     * @param healthStatus 健康状态
     * @param weight 权重
     * @return 模型数据
     */
    private ModelResult createModel(Long id, Integer healthStatus, Integer weight) {
        ModelResult model = new ModelResult();
        model.setId(id);
        model.setType(ModelTypeEnum.LANGUAGE.getType());
        model.setName("vision-model-" + id);
        model.setStatus(StatusEnum.NORMAL.getValue());
        model.setSupportVision(StatusEnum.NORMAL.getValue());
        model.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        model.setHealthStatus(healthStatus);
        model.setWeight(weight);
        return model;
    }
}
