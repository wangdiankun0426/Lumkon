package com.lumkon.llm.image;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.dms.AttachmentDao;
import dev.langchain4j.data.message.ImageContent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 10:00:00
 * 聊天图片加载器，校验归属并构造多模态图片内容
 */
@Component
public class ChatImageLoader {
    private static final Logger logger = LoggerFactory.getLogger(ChatImageLoader.class);
    /**
     * 单条消息图片数量上限
     */
    public static final int MAX_IMAGE_COUNT = 3;
    @Autowired
    private AttachmentDao attachmentDao;

    /**
     * 校验图片附件存在且归属当前用户
     * @param imageIds 图片附件id列表
     * @param userId 用户id
     * @return 校验结果
     */
    public ResultData<Void> validateImages(List<Long> imageIds, Long userId) {
        ResultData<Void> result = new ResultData<>();
        if (imageIds == null || imageIds.isEmpty() || userId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (imageIds.size() > MAX_IMAGE_COUNT) {
            result.setErrorCode(ErrorCodeEnum.CHAT_IMAGE_OVER_LIMIT);
            return result;
        }
        for (Long imageId : imageIds) {
            AttachmentResult attachment = this.queryOwnedImage(imageId, userId);
            if (attachment == null) {
                result.setErrorCode(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST);
                return result;
            }
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 加载图片附件为多模态图片内容
     * @param imageIds 图片附件id列表
     * @param userId 用户id
     * @return 图片内容列表
     */
    public ResultData<List<ImageContent>> loadImageContents(List<Long> imageIds, Long userId) {
        ResultData<List<ImageContent>> result = new ResultData<>();
        ResultData<Void> validateResult = this.validateImages(imageIds, userId);
        if (validateResult.getCode() != ResultData.OK) {
            result.setCode(validateResult.getCode());
            result.setMessage(validateResult.getMessage());
            return result;
        }
        List<ImageContent> contents = new ArrayList<>();
        for (Long imageId : imageIds) {
            AttachmentResult attachment = this.queryOwnedImage(imageId, userId);
            File file = new File(attachment.getPath());
            if (!file.exists()) {
                logger.error("loadImageContents file not exist, attId={}", imageId);
                result.setErrorCode(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST);
                return result;
            }
            byte[] bytes;
            try {
                bytes = Files.readAllBytes(file.toPath());
            } catch (Exception e) {
                logger.error("loadImageContents read file error, attId={}", imageId, e);
                result.setErrorCode(ErrorCodeEnum.CHAT_IMAGE_NOT_EXIST);
                return result;
            }
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String mimeType = this.resolveMimeType(attachment.getExt());
            ImageContent imageContent = ImageContent.from(base64, mimeType);
            contents.add(imageContent);
        }
        result.setData(contents);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询归属当前用户的图片附件
     * @param imageId 附件id
     * @param userId 用户id
     * @return 附件结果，不存在或非本人或非图片返回null
     */
    private AttachmentResult queryOwnedImage(Long imageId, Long userId) {
        if (imageId == null) {
            return null;
        }
        AttachmentQuery query = new AttachmentQuery();
        query.setId(imageId);
        AttachmentResult attachment = attachmentDao.queryAttachment(query);
        if (attachment == null || !userId.equals(attachment.getOwnerId())) {
            return null;
        }
        String mimeType = this.resolveMimeType(attachment.getExt());
        if (mimeType == null) {
            return null;
        }
        return attachment;
    }

    /**
     * 按附件后缀解析图片媒体类型
     * @param ext 文件后缀
     * @return 媒体类型，非支持格式返回null
     */
    private String resolveMimeType(String ext) {
        if (ext == null) {
            return null;
        }
        String lowerExt = ext.toLowerCase();
        return switch (lowerExt) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> null;
        };
    }
}
