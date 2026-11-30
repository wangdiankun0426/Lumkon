package com.lumkon.test.llm;

import com.lumkon.common.bean.llm.dto.ModelInfo;
import com.lumkon.llm.model.custom.RerankModel;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 15:00:00
 * 排序模型接口地址拼接测试
 */
public class RerankModelTest {
    private static final Integer RERANK_TYPE = 3;

    /**
     * 验证厂商地址以复数 reranks 完整重排路径结尾时直连使用，不再追加 /rerank 后缀
     */
    @Test
    void shouldUseUrlAsIsWhenEndsWithReranks() {
        String apiUrl = "https://cn-beijing.maas.qianwenaiapi.com/compatible-api/v1/reranks";
        RerankModel rerankModel = this.createRerankModel(apiUrl);
        Object rerankUrl = ReflectionTestUtils.getField(rerankModel, "rerankUrl");
        assertEquals(apiUrl, rerankUrl);
    }

    /**
     * 验证厂商地址以单数 rerank 完整重排路径结尾时直连使用，不再追加后缀
     */
    @Test
    void shouldUseUrlAsIsWhenEndsWithRerank() {
        String apiUrl = "https://api.example.com/v1/rerank";
        RerankModel rerankModel = this.createRerankModel(apiUrl);
        Object rerankUrl = ReflectionTestUtils.getField(rerankModel, "rerankUrl");
        assertEquals(apiUrl, rerankUrl);
    }

    /**
     * 验证以版本号结尾的普通网关基址仍追加 /rerank 后缀，存量厂商行为不变
     */
    @Test
    void shouldAppendRerankWhenBaseUrlEndsWithVersion() {
        String apiUrl = "https://api.siliconflow.cn/v1";
        RerankModel rerankModel = this.createRerankModel(apiUrl);
        Object rerankUrl = ReflectionTestUtils.getField(rerankModel, "rerankUrl");
        assertEquals("https://api.siliconflow.cn/v1/rerank", rerankUrl);
    }

    /**
     * 构造排序模型实例
     * @param apiUrl 厂商接口地址
     * @return 排序模型
     */
    private RerankModel createRerankModel(String apiUrl) {
        ModelInfo modelInfo = new ModelInfo(1L, "qwen3.7-text-rerank", 10L, RERANK_TYPE);
        Duration timeout = Duration.ofSeconds(5);
        return new RerankModel(apiUrl, "sk-test", modelInfo, timeout);
    }
}
