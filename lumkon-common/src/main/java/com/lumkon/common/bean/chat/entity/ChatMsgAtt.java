package com.lumkon.common.bean.chat.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-21 16:30:00
 * 聊天消息附件
 */
@Data
public class ChatMsgAtt extends BaseEntity {

    /**
     * 聊天消息id
     */
    private Long msgId;

    /**
     * 消息附件类型 ChatMsgAttTypeEnum
     */
    private Integer msgAttType;

    /**
     * 关联对象id
     */
    private Long objId;

    /**
     * 关联对象名称
     */
    private String objName;
}
