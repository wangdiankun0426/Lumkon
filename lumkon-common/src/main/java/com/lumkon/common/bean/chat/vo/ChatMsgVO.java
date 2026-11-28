package com.lumkon.common.bean.chat.vo;

import com.lumkon.common.bean.base.BaseVO;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/14 20:54
 */
@Data
public class ChatMsgVO extends BaseVO {

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 发送人
     */
    private Long senderId;

    /**
     * 接收人
     */
    private Long receiverId;

    /**
     * 消息
     */
    private String message;

    ///**
    // * 签收状态 -1 未签收 1 已签收
    // */
    //private Integer signStatus = -1;

    /**
     * 阅读状态 -1 未读 1 已读
     */
    private Integer readStatus = -1;

    /**
     * 模型id
     */
    private Long modelId;

    /**
     * 重试复用的失败消息id
     */
    private Long retryMsgId;

    /**
     * 用户图片附件id列表
     */
    private List<Long> imageIds;
}
