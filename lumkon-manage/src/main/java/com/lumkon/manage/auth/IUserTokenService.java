package com.lumkon.manage.auth;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.query.UserTokenQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.result.UserTokenResult;
import com.lumkon.common.bean.sys.vo.UserTokenVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 用户访问令牌服务
 */
public interface IUserTokenService {

    /**
     * 创建访问令牌，明文只在创建时返回一次
     * @param userTokenVO 令牌参数
     * @return 明文令牌
     */
    ResultData<String> createToken(UserTokenVO userTokenVO);

    /**
     * 分页查询我的访问令牌
     * @param query 查询参数
     * @return 令牌列表
     */
    ResultData<PageResult<UserTokenResult>> pageTokenList(UserTokenQuery query);

    /**
     * 吊销访问令牌
     * @param userTokenVO 令牌参数
     * @return 吊销结果
     */
    ResultData<Void> revokeToken(UserTokenVO userTokenVO);

    /**
     * 用明文令牌换取登录会话
     * @param rawToken 明文令牌
     * @return 会话，令牌无效返回 null
     */
    Session resolveSession(String rawToken);

    /**
     * 查询当前令牌对应的用户信息
     * @return 用户信息
     */
    ResultData<UserResult> queryTokenUser();
}
