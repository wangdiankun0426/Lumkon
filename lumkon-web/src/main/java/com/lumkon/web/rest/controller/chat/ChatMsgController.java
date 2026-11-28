package com.lumkon.web.rest.controller.chat;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.chat.query.ChatMsgQuery;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.common.bean.chat.vo.ChatMsgVO;
import com.lumkon.chat.service.IChatMsgService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/17 20:53
 */
@RestController
@RequestMapping("chat/msg")
public class ChatMsgController {

    @Autowired
    private IChatMsgService chatMsgService;

    /**
     * 查询未读消息列表
     * @param query 查询参数
     * @return 列表
     */
    @RequiresPermi("chat:msg:query")
    @GetMapping("noReadList")
    public ResultData<List<ChatMsgResult>> queryNoReadChatMsgList(ChatMsgQuery query) {
        return chatMsgService.queryNoReadChatMsgList(query);
    }

    /**
     * 分页查询列表
     * @param query 查询参数
     * @return 列表
     */
    @RequiresPermi("chat:msg:query")
    @GetMapping("pageList")
    public ResultData<PageResult<ChatMsgResult>> pageChatMsgList(ChatMsgQuery query) {
        return chatMsgService.pageChatMsgList(query);
    }

    /**
     * 重试失败消息
     * @param chatMsgVO 聊天消息，id为失败消息id
     * @return 结果
     */
    @PostMapping("retry")
    public ResultData<Void> retryChatMsg(ChatMsgVO chatMsgVO) {
        return chatMsgService.retryChatMsg(chatMsgVO);
    }
}
