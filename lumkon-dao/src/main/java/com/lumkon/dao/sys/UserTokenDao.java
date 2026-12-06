package com.lumkon.dao.sys;

import com.lumkon.common.bean.sys.entity.UserToken;
import com.lumkon.common.bean.sys.query.UserTokenQuery;
import com.lumkon.common.bean.sys.result.UserTokenResult;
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
 * @since 2026-12-05 23:30:00
 * 用户访问令牌数据访问
 */
public interface UserTokenDao extends BaseDao<UserToken> {

    /**
     * 查询令牌数量
     * @param query 查询参数
     * @return 数量
     */
    int queryUserTokenCount(UserTokenQuery query);

    /**
     * 查询令牌列表
     * @param query 查询参数
     * @return 令牌列表
     */
    List<UserTokenResult> queryUserTokenList(UserTokenQuery query);

    /**
     * 按哈希查询有效令牌
     * @param query 查询参数
     * @return 令牌结果
     */
    UserTokenResult queryUserToken(UserTokenQuery query);

    /**
     * 更新令牌最近使用时间
     * @param id 令牌id
     * @param lastUsedDt 最近使用时间
     * @return 影响行数
     */
    int updateTokenLastUsedDt(@Param("id") Long id, @Param("lastUsedDt") Timestamp lastUsedDt);
}
