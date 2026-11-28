package com.lumkon.common.bean.chat.vo;

import com.lumkon.common.bean.base.BaseVO;
import com.lumkon.common.bean.chat.entity.ChatMsg;
import com.lumkon.common.bean.chat.result.ChatMsgAttResult;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/14 20:53
 */
@Data
public class DataContentVO extends BaseVO {

    /**
     * 动作类型 MsgActionEnum
     */
    private Integer action;

    /**
     * 消息体
     */
    private ChatMsg chatMsg;

    /**
     * RAG参考文档附件列表
     */
    private List<ChatMsgAttResult> references;

    /**
     * 用户图片附件id列表
     */
    private List<Long> imageIds;

    /**
     * 工作流实例附件列表
     */
    private List<ChatMsgAttResult> workflowInstances;

}
