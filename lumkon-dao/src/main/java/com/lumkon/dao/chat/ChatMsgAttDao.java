package com.lumkon.dao.chat;

import com.lumkon.common.bean.chat.entity.ChatMsgAtt;
import com.lumkon.common.bean.chat.query.ChatMsgAttQuery;
import com.lumkon.common.bean.chat.result.ChatMsgAttResult;
import com.lumkon.dao.BaseDao;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-21 16:30:00
 */
public interface ChatMsgAttDao extends BaseDao<ChatMsgAtt> {

    /**
     * 批量插入
     * @param list 附件列表
     * @return 插入条数
     */
    int batchInsert(List<ChatMsgAtt> list);

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    List<ChatMsgAttResult> queryChatMsgAttList(ChatMsgAttQuery query);
}
