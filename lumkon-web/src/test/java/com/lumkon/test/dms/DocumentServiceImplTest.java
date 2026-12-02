package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dms.service.impl.DocumentServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * @since 2026-12-02 14:00:00
 * 个人资料库文档服务测试，校验事件重置状态
 */
public class DocumentServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long DOC_ID = 900000000009L;
    private final static Long EVENT_ID = 1L;
    private DocumentServiceImpl documentService;
    private DocumentDao documentDao;
    private DocumentEventDao documentEventDao;

    @BeforeEach
    void setUp() {
        documentService = new DocumentServiceImpl();
        documentDao = mock(DocumentDao.class);
        documentEventDao = mock(DocumentEventDao.class);
        ReflectionTestUtils.setField(documentService, "documentDao", documentDao);
        ReflectionTestUtils.setField(documentService, "documentEventDao", documentEventDao);
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(103L);
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 本人资料库文档详情可正常返回
     */
    @Test
    void shouldAllowPersonalDocumentDetailOfOwner() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument(USER_ID));
        DocumentQuery query = new DocumentQuery();
        query.setId(DOC_ID);
        ResultData<DocumentResult> result = documentService.queryDocumentDetail(query);
        assertEquals(ResultData.OK, result.getCode());
    }

    /**
     * 个人资料库重置事件时保持向量化与图谱未执行
     */
    @Test
    void shouldResetPersonalEventWithoutVectorAndGraph() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument(USER_ID));
        DocumentEventResult eventResult = new DocumentEventResult();
        eventResult.setId(EVENT_ID);
        eventResult.setDocId(DOC_ID);
        when(documentEventDao.queryDocumentEvent(any(DocumentEventQuery.class))).thenReturn(eventResult);
        when(documentEventDao.updateDBById(any(DocumentEvent.class))).thenReturn(1);
        ResultData<Void> result = documentService.batchResetEvent(List.of(DOC_ID));
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentEvent> captor = ArgumentCaptor.forClass(DocumentEvent.class);
        verify(documentEventDao).updateDBById(captor.capture());
        DocumentEvent saved = captor.getValue();
        assertEquals(DocumentEventStatusEnum.PENDING.getValue(), saved.getContentStatus());
        assertEquals(DocumentEventStatusEnum.PENDING.getValue(), saved.getChunkStatus());
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getVectorStatus());
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getGraphStatus());
    }

    /**
     * 构建个人资料库文档
     * @param prtId 归属用户id
     * @return 文档记录
     */
    private DocumentResult buildDocument(Long prtId) {
        DocumentResult document = new DocumentResult();
        document.setId(DOC_ID);
        document.setDocumentType(ObjectTypeEnum.USER.getValue());
        document.setPrtId(prtId);
        return document;
    }
}