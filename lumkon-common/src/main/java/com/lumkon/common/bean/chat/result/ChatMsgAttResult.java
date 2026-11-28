package com.lumkon.common.bean.chat.result;

import com.lumkon.common.bean.base.BaseResult;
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
public class ChatMsgAttResult extends BaseResult {

    /**
     * 聊天消息id
     */
    private Long msgId;

    /**
     * 消息附件类型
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
