package com.lumkon.web.rest.controller.manage.auth;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.query.UserTokenQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.result.UserTokenResult;
import com.lumkon.common.bean.sys.vo.UserTokenVO;
import com.lumkon.manage.auth.IUserTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 用户访问令牌接口，供个人设置页管理插件令牌
 */
@RestController
@RequestMapping("sys/userToken")
public class UserTokenController {
    @Autowired
    private IUserTokenService userTokenService;

    /**
     * 校验访问令牌并返回当前用户
     * @return 用户信息
     */
    @GetMapping("verify")
    public ResultData<UserResult> verifyToken() {
        return userTokenService.queryTokenUser();
    }

    /**
     * 创建访问令牌，明文只在响应中返回一次
     * @param userTokenVO 令牌参数
     * @return 明文令牌
     */
    @PostMapping("create")
    public ResultData<String> createToken(UserTokenVO userTokenVO) {
        return userTokenService.createToken(userTokenVO);
    }

    /**
     * 分页查询我的访问令牌
     * @param query 查询参数
     * @return 令牌列表
     */
    @GetMapping("pageList")
    public ResultData<PageResult<UserTokenResult>> pageTokenList(UserTokenQuery query) {
        return userTokenService.pageTokenList(query);
    }

    /**
     * 吊销访问令牌
     * @param userTokenVO 令牌参数
     * @return 吊销结果
     */
    @PostMapping("revoke")
    public ResultData<Void> revokeToken(UserTokenVO userTokenVO) {
        return userTokenService.revokeToken(userTokenVO);
    }
}
