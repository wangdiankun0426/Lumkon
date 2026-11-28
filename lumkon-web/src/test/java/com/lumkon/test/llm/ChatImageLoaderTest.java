package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.dms.AttachmentDao;
import com.lumkon.llm.image.ChatImageLoader;
import dev.langchain4j.data.message.ImageContent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 聊天图片加载器归属校验与多模态内容构造测试
 */
public class ChatImageLoaderTest {
    private ChatImageLoader chatImageLoader;
    private AttachmentDao attachmentDao;

    @BeforeEach
    void setUp() {
        chatImageLoader = new ChatImageLoader();
        attachmentDao = mock(AttachmentDao.class);
        ReflectionTestUtils.setField(chatImageLoader, "attachmentDao", attachmentDao);
    }

    /**
     * 验证空列表、空用户id返回参数非法，超过3张返回数量超限，均不触达附件查询
     */
    @Test
    void shouldRejectInvalidParamsAndOverLimit() {
        ResultData<Void> nullList = chatImageLoader.validateImages(null, 20L);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), nullList.getCode());
        ResultData<Void> emptyList = chatImageLoader.validateImages(List.of(), 20L);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), emptyList.getCode());
        ResultData<Void> nullUser = chatImageLoader.validateImages(List.of(701L), null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), nullUser.getCode());
        List<Long> overLimit = List.of(701L, 702L, 703L, 704L);
        ResultData<Void> over = chatImageLoader.validateImages(overLimit, 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_OVER_LIMIT.getValue(), over.getCode());
    }

    /**
     * 验证附件不存在、归属他人、后缀非图片时校验均返回图片不存在，防止越权引用他人附件
     */
    @Test
    void shouldRejectMissingOrForeignOrNonImageAttachment() {
        when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(null);
        ResultData<Void> missing = chatImageLoader.validateImages(List.of(701L), 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST.getValue(), missing.getCode());
        AttachmentResult foreign = this.createAttachment(701L, 99L, "png", "/tmp/a.png");
        when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(foreign);
        ResultData<Void> notOwner = chatImageLoader.validateImages(List.of(701L), 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST.getValue(), notOwner.getCode());
        AttachmentResult gif = this.createAttachment(701L, 20L, "gif", "/tmp/a.gif");
        when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(gif);
        ResultData<Void> nonImage = chatImageLoader.validateImages(List.of(701L), 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST.getValue(), nonImage.getCode());
    }

    /**
     * 验证本人图片附件校验通过，加载后构造base64与媒体类型正确的图片内容
     */
    @Test
    void shouldLoadOwnedPngAsImageContent() throws Exception {
        Path imagePath = Files.createTempFile("chat-image", ".png");
        byte[] imageBytes = new byte[]{1, 2, 3, 4};
        Files.write(imagePath, imageBytes);
        try {
            String pathText = imagePath.toString();
            AttachmentResult attachment = this.createAttachment(701L, 20L, "png", pathText);
            when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(attachment);
            ResultData<List<ImageContent>> result = chatImageLoader.loadImageContents(List.of(701L), 20L);
            assertEquals(ResultData.OK, result.getCode());
            List<ImageContent> contents = result.getData();
            assertEquals(1, contents.size());
            ImageContent imageContent = contents.get(0);
            String expectedBase64 = Base64.getEncoder().encodeToString(imageBytes);
            assertEquals(expectedBase64, imageContent.image().base64Data());
            assertEquals("image/png", imageContent.image().mimeType());
        } finally {
            Files.deleteIfExists(imagePath);
        }
    }

    /**
     * 验证jpg附件按image/jpeg构造内容，大小写后缀均可识别
     */
    @Test
    void shouldResolveJpegMimeType() throws Exception {
        Path imagePath = Files.createTempFile("chat-image", ".jpg");
        Files.write(imagePath, new byte[]{5, 6});
        try {
            String pathText = imagePath.toString();
            AttachmentResult attachment = this.createAttachment(702L, 20L, "JPG", pathText);
            when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(attachment);
            ResultData<List<ImageContent>> result = chatImageLoader.loadImageContents(List.of(702L), 20L);
            assertEquals(ResultData.OK, result.getCode());
            ImageContent imageContent = result.getData().get(0);
            assertEquals("image/jpeg", imageContent.image().mimeType());
        } finally {
            Files.deleteIfExists(imagePath);
        }
    }

    /**
     * 验证附件记录存在但磁盘文件缺失时加载返回图片不存在，不构造残缺内容
     */
    @Test
    void shouldRejectWhenFileMissingOnDisk() {
        AttachmentResult attachment = this.createAttachment(701L, 20L, "png", "/not/exist/image.png");
        when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(attachment);
        ResultData<List<ImageContent>> result = chatImageLoader.loadImageContents(List.of(701L), 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 验证加载入口复用校验守护，数量超限时错误码与提示原样传播且不读文件
     */
    @Test
    void shouldPropagateValidateErrorOnLoad() {
        List<Long> overLimit = List.of(701L, 702L, 703L, 704L);
        ResultData<List<ImageContent>> result = chatImageLoader.loadImageContents(overLimit, 20L);
        assertEquals(ErrorCodeEnum.CHAT_IMAGE_OVER_LIMIT.getValue(), result.getCode());
    }

    /**
     * 构造图片附件测试数据
     * @param id 附件id
     * @param ownerId 归属人id
     * @param ext 文件后缀
     * @param path 存储路径
     * @return 附件数据
     */
    private AttachmentResult createAttachment(Long id, Long ownerId, String ext, String path) {
        AttachmentResult attachment = new AttachmentResult();
        attachment.setId(id);
        attachment.setOwnerId(ownerId);
        attachment.setExt(ext);
        attachment.setPath(path);
        return attachment;
    }
}
