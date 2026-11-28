package com.lumkon.manage.auth;

import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.common.bean.base.ResultData;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/3/5 13:37
 */
public interface ILoginService {

    /**
     * 登录
     * @param loginVO
     * @return
     */
    ResultData<Session> login(LoginVO loginVO);

    /**
     * 登出
     * @return
     */
    ResultData<Void> logout();

    /**
     * 强制退出
     * @param loginVO 退出的参数
     * @return 退出结果
     */
    ResultData<Void> forceLogout(LoginVO loginVO);

    /**
     * 查询当前登录会话信息，含权限串集合与动态路由
     * @return 用户会话信息
     */
    ResultData<UserResult> queryLoginSession();
}
