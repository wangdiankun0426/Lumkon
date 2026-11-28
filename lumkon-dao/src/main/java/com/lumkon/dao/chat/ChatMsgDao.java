package com.lumkon.dao.chat;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.chat.entity.ChatMsg;
import com.lumkon.common.bean.chat.query.ChatMsgQuery;
import com.lumkon.common.bean.chat.result.ChatMsgResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;

import java.sql.Timestamp;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/15 13:10
 */
public interface ChatMsgDao extends BaseDao<ChatMsg> {
    /**
     * 插入数据
     * @param chatMsg
     * @return
     */
    @Override
    int insert(ChatMsg chatMsg);

    /**
     * 根据id修改
     * @param chatMsg
     * @return
     */
    @Override
    int updateById(ChatMsg chatMsg);

    /**
     * 查询单条
     * @param query
     * @return
     */
    ChatMsgResult queryChatMsg(ChatMsgQuery query);

    /**
     * 查询列表
     * @param query
     * @return
     */
    List<ChatMsgResult> queryChatMsgList(ChatMsgQuery query);

    /**
     * 查询数量
     * @param query
     * @return
     */
    int queryChatMsgCount(ChatMsgQuery query);

    /**
     * 按空间删除消息
     * @param spaceId 空间id
     * @param updatedBy 修改人id
     * @return 删除条数
     */
    int deleteBySpaceId(@Param("spaceId") Long spaceId, @Param("updatedBy") Long updatedBy);

    /**
     * 更新重试结果，自动填充修改人和时间
     * @param chatMsg 消息，消息内容、错误分类、链路id无条件覆盖，传null即清空
     * @return 更新条数
     */
    default int updateRetryResultDB(ChatMsg chatMsg) {
        if (chatMsg == null) {
            return 0;
        }
        if (chatMsg.getId() == null) {
            return -1;
        }
        if (chatMsg.getUpdatedBy() == null) {
            Long updatedBy = SessionHolder.getCurrentUserId();
            chatMsg.setUpdatedBy(updatedBy);
        }
        if (chatMsg.getUpdatedDt() == null) {
            long updatedTime = System.currentTimeMillis();
            Timestamp updatedDt = new Timestamp(updatedTime);
            chatMsg.setUpdatedDt(updatedDt);
        }
        int count = updateRetryResult(chatMsg);
        return count;
    }

    /**
     * 更新重试结果，消息内容、错误分类、链路id无条件覆盖，传null即清空
     * @param chatMsg 消息
     * @return 更新条数
     */
    int updateRetryResult(ChatMsg chatMsg);
}
