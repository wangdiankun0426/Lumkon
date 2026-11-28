package com.lumkon.test.task;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.enums.DegradePointEnum;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.utils.FileUtil;
import com.lumkon.common.utils.OCRUtil;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.monitor.collect.DegradeMetricsCollector;
import com.lumkon.task.service.impl.DocumentTaskServiceImpl;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.openai.OpenAiChatRequestParameters;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
 * 图片文档视觉描述索引与OCR兜底降级测试
 */
public class ImageDescribeTest {
    private DocumentTaskServiceImpl documentTaskService;
    private FileUtil fileUtil;
    private OCRUtil ocrUtil;
    private ModelFactory modelFactory;
    private DegradeMetricsCollector degradeMetricsCollector;
    private DocumentEventDao documentEventDao;
    private DocumentDao documentDao;
    private Path tempDir;
    private Path imagePath;
    private String txtPath;

    @BeforeEach
    void setUp() throws Exception {
        documentTaskService = new DocumentTaskServiceImpl();
        fileUtil = mock(FileUtil.class);
        ocrUtil = mock(OCRUtil.class);
        modelFactory = mock(ModelFactory.class);
        degradeMetricsCollector = mock(DegradeMetricsCollector.class);
        documentEventDao = mock(DocumentEventDao.class);
        documentDao = mock(DocumentDao.class);
        ReflectionTestUtils.setField(documentTaskService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(documentTaskService, "ocrUtil", ocrUtil);
        ReflectionTestUtils.setField(documentTaskService, "modelFactory", modelFactory);
        ReflectionTestUtils.setField(documentTaskService, "degradeMetricsCollector", degradeMetricsCollector);
        ReflectionTestUtils.setField(documentTaskService, "documentEventDao", documentEventDao);
        ReflectionTestUtils.setField(documentTaskService, "documentDao", documentDao);
        tempDir = Files.createTempDirectory("image-describe");
        imagePath = tempDir.resolve("photo.png");
        Files.write(imagePath, new byte[]{1, 2, 3});
        txtPath = tempDir.resolve("photo.txt").toString();
        String imagePathText = imagePath.toString();
        when(fileUtil.getFileExt(imagePathText)).thenReturn("png");
        when(fileUtil.generateTxtFile(imagePathText)).thenReturn(txtPath);
        when(ocrUtil.readImgContent(imagePathText)).thenReturn("OCR原文");
    }

    /**
     * 验证有视觉模型时描述在前拼接OCR原文写入txt，图片以base64加媒体类型随提示词送入模型，
     * 请求级temperature=0且记录未降级样本
     */
    @Test
    void shouldDescribeThenAppendOcr() throws Exception {
        ChatModel chatModel = mock(ChatModel.class);
        when(modelFactory.getDefaultVisionChatModel()).thenReturn(chatModel);
        AiMessage aiMessage = AiMessage.from("视觉描述");
        ChatResponse chatResponse = ChatResponse.builder().aiMessage(aiMessage).build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(chatResponse);
        String imagePathText = imagePath.toString();
        String actualTxtPath = ReflectionTestUtils.invokeMethod(documentTaskService, "describeImage", imagePathText);
        assertEquals(txtPath, actualTxtPath);
        String content = Files.readString(Path.of(txtPath));
        assertEquals("视觉描述\nOCR原文", content);
        verify(degradeMetricsCollector).record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, false);
        ArgumentCaptor<ChatRequest> requestCaptor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(chatModel).chat(requestCaptor.capture());
        ChatRequest chatRequest = requestCaptor.getValue();
        UserMessage userMessage = (UserMessage) chatRequest.messages().get(0);
        List<Content> contents = userMessage.contents();
        assertEquals(2, contents.size());
        assertInstanceOf(TextContent.class, contents.get(0));
        TextContent textContent = (TextContent) contents.get(0);
        assertTrue(textContent.text().contains("图片内容描述"));
        assertInstanceOf(ImageContent.class, contents.get(1));
        ImageContent imageContent = (ImageContent) contents.get(1);
        String expectedBase64 = Base64.getEncoder().encodeToString(new byte[]{1, 2, 3});
        assertEquals(expectedBase64, imageContent.image().base64Data());
        assertEquals("image/png", imageContent.image().mimeType());
        OpenAiChatRequestParameters parameters = (OpenAiChatRequestParameters) chatRequest.parameters();
        assertEquals(0.0, parameters.temperature());
    }

    /**
     * 验证无视觉模型时仅写OCR原文并记录降级样本，不发起模型调用
     */
    @Test
    void shouldFallbackToOcrWhenNoVisionModel() throws Exception {
        when(modelFactory.getDefaultVisionChatModel()).thenReturn(null);
        String imagePathText = imagePath.toString();
        String actualTxtPath = ReflectionTestUtils.invokeMethod(documentTaskService, "describeImage", imagePathText);
        assertEquals(txtPath, actualTxtPath);
        String content = Files.readString(Path.of(txtPath));
        assertEquals("OCR原文", content);
        verify(degradeMetricsCollector).record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, true);
    }

    /**
     * 验证视觉调用异常时回退OCR原文并记录降级样本，图片解析不因模型故障整体失败
     */
    @Test
    void shouldFallbackToOcrWhenVisionError() throws Exception {
        ChatModel chatModel = mock(ChatModel.class);
        when(modelFactory.getDefaultVisionChatModel()).thenReturn(chatModel);
        when(chatModel.chat(any(ChatRequest.class))).thenThrow(new RuntimeException("vision error"));
        String imagePathText = imagePath.toString();
        String actualTxtPath = ReflectionTestUtils.invokeMethod(documentTaskService, "describeImage", imagePathText);
        assertEquals(txtPath, actualTxtPath);
        String content = Files.readString(Path.of(txtPath));
        assertEquals("OCR原文", content);
        verify(degradeMetricsCollector).record(DegradePointEnum.IMAGE_DESCRIBE_FALLBACK, true);
    }

    /**
     * 验证内容任务对图片文档路由到视觉描述分支，事件置为成功且不再走通用文本转换
     */
    @Test
    void shouldRouteImageDocToDescribeInContentTask() throws Exception {
        ChatModel chatModel = mock(ChatModel.class);
        when(modelFactory.getDefaultVisionChatModel()).thenReturn(chatModel);
        AiMessage aiMessage = AiMessage.from("视觉描述");
        ChatResponse chatResponse = ChatResponse.builder().aiMessage(aiMessage).build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(chatResponse);
        DocumentEventResult event = new DocumentEventResult();
        event.setId(1L);
        event.setDocId(9L);
        when(documentEventDao.queryDocumentEventList(any(DocumentEventQuery.class))).thenReturn(List.of(event));
        DocumentResult document = new DocumentResult();
        document.setId(9L);
        String imagePathText = imagePath.toString();
        document.setPath(imagePathText);
        when(documentDao.queryDocumentList(any(DocumentQuery.class))).thenReturn(List.of(document));
        ResultData<Void> result = documentTaskService.executeContentTask().get();
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentEvent> eventCaptor = ArgumentCaptor.forClass(DocumentEvent.class);
        verify(documentEventDao).updateDBById(eventCaptor.capture());
        assertEquals(DocumentEventStatusEnum.SUCCESS.getValue(), eventCaptor.getValue().getContentStatus());
        verify(fileUtil, never()).convertToTxt(anyString());
        String content = Files.readString(Path.of(txtPath));
        assertEquals("视觉描述\nOCR原文", content);
    }

    /**
     * 验证内容任务对非图片文档仍走通用文本转换，不触达OCR与视觉模型
     */
    @Test
    void shouldRouteNonImageDocToConvert() throws Exception {
        Path pdfTxtPath = Files.createTempFile(tempDir, "doc", ".txt");
        Files.writeString(pdfTxtPath, "pdf content");
        String pdfTxtPathText = pdfTxtPath.toString();
        when(fileUtil.getFileExt("doc.pdf")).thenReturn("pdf");
        when(fileUtil.convertToTxt("doc.pdf")).thenReturn(pdfTxtPathText);
        DocumentEventResult event = new DocumentEventResult();
        event.setId(2L);
        event.setDocId(10L);
        when(documentEventDao.queryDocumentEventList(any(DocumentEventQuery.class))).thenReturn(List.of(event));
        DocumentResult document = new DocumentResult();
        document.setId(10L);
        document.setPath("doc.pdf");
        when(documentDao.queryDocumentList(any(DocumentQuery.class))).thenReturn(List.of(document));
        ResultData<Void> result = documentTaskService.executeContentTask().get();
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentEvent> eventCaptor = ArgumentCaptor.forClass(DocumentEvent.class);
        verify(documentEventDao).updateDBById(eventCaptor.capture());
        assertEquals(DocumentEventStatusEnum.SUCCESS.getValue(), eventCaptor.getValue().getContentStatus());
        verify(fileUtil).convertToTxt("doc.pdf");
        verify(ocrUtil, never()).readImgContent(anyString());
        verify(modelFactory, never()).getDefaultVisionChatModel();
    }
}
