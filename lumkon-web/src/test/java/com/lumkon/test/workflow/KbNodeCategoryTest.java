package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.workflow.engine.executor.KbArchiveExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
 * @since 2026-11-30 22:20:00
 * 工作流归档节点分类参数测试，召回按知识库与图谱级不做分类过滤
 */
public class KbNodeCategoryTest {
    private static final Long OWNER_KB_ID = 100000000014L;
    private KbArchiveExecutor kbArchiveExecutor;
    private IDocumentService documentService;

    @BeforeEach
    void setUp() {
        kbArchiveExecutor = new KbArchiveExecutor();
        documentService = mock(IDocumentService.class);
        ReflectionTestUtils.setField(kbArchiveExecutor, "documentService", documentService);
    }

    /**
     * 验证归档节点携带分类id时以三参归档，categoryId=0归一为null即根级
     */
    @Test
    void shouldArchiveWithCategoryAndZeroMeansRoot() {
        ResultData<Long> ok = new ResultData<>();
        ok.setCode(ResultData.OK);
        ok.setData(900000000009L);
        when(documentService.fileDocument(any(Long.class), any(Long.class), any(Long.class))).thenReturn(ok);
        Map<String, Object> config = new HashMap<>();
        config.put("knowledgeId", OWNER_KB_ID);
        config.put("fileCode", "700000000007");
        config.put("categoryId", 300000000019L);
        kbArchiveExecutor.execute("node1", config, new HashMap<>(), new HashMap<>(), new HashMap<>());
        verify(documentService).fileDocument(700000000007L, OWNER_KB_ID, 300000000019L);

        ResultData<Long> ok2 = new ResultData<>();
        ok2.setCode(ResultData.OK);
        ok2.setData(910000000009L);
        when(documentService.fileDocument(any(Long.class), any(Long.class), eq(null))).thenReturn(ok2);
        Map<String, Object> rootConfig = new HashMap<>();
        rootConfig.put("knowledgeId", OWNER_KB_ID);
        rootConfig.put("fileCode", "710000000007");
        rootConfig.put("categoryId", 0L);
        kbArchiveExecutor.execute("node2", rootConfig, new HashMap<>(), new HashMap<>(), new HashMap<>());
        verify(documentService).fileDocument(710000000007L, OWNER_KB_ID, null);
    }

    /**
     * 验证归档节点无分类配置时透传null，行为与历史一致
     */
    @Test
    void shouldArchiveNullCategoryWhenAbsent() {
        ResultData<Long> ok = new ResultData<>();
        ok.setCode(ResultData.OK);
        ok.setData(920000000009L);
        when(documentService.fileDocument(any(Long.class), any(Long.class), any())).thenReturn(ok);
        Map<String, Object> config = new HashMap<>();
        config.put("knowledgeId", OWNER_KB_ID);
        config.put("fileCode", "720000000007");
        kbArchiveExecutor.execute("node3", config, new HashMap<>(), new HashMap<>(), new HashMap<>());
        verify(documentService).fileDocument(720000000007L, OWNER_KB_ID, null);
        assertNull(config.get("categoryIds"));
    }
}
