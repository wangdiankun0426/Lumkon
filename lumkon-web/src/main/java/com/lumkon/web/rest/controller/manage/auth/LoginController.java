package com.lumkon.web.rest.controller.manage.auth;

import com.lumkon.common.bean.audit.result.OnlineSessionResult;
import com.lumkon.common.bean.base.BaseQuery;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.vo.LoginVO;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.entity.ValidateCode;
import com.lumkon.common.bean.sys.entity.EncryptKey;
import com.lumkon.manage.auth.IEncryptKeyService;
import com.lumkon.web.rest.controller.BaseController;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.manage.auth.ILoginValidateService;
import com.lumkon.manage.auth.ILoginService;
import com.lumkon.manage.auth.IOnlineSessionService;
import jakarta.servlet.http.HttpServletRequest;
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
 * @since 2024/3/4 22:29
 */
@RestController
@RequestMapping("auth")
public class LoginController extends BaseController {
    @Autowired
    private ILoginService loginService;
    @Autowired
    private ILoginValidateService loginValidateService;
    @Autowired
    private IEncryptKeyService encryptKeyService;
    @Autowired
    private IOnlineSessionService onlineSessionService;

    /**
     * 加密密钥
     * @return 一次性密钥
     */
    @PostMapping("encryptKey")
    public ResultData<EncryptKey> queryEncryptKey() {
        return encryptKeyService.generateEncryptKey();
    }

    /**
     * 获取验证码
     * @return 验证码
     */
    @GetMapping("validateCode")
    public ResultData<ValidateCode> queryValidateCode() {
        return loginValidateService.generateValidateCode();
    }

    /**
     * 获取短信验证码
     * @return 验证码
     */
    @GetMapping("smsCode")
    public ResultData<ValidateCode> querySmsCode(LoginVO loginVO) {
        return loginValidateService.generateSmsCode(loginVO);
    }

    /**
     * 获取邮箱验证码
     * @return 验证码
     */
    @GetMapping("emailCode")
    public ResultData<ValidateCode> queryEmailCode(LoginVO loginVO) {
        return loginValidateService.generateEmailCode(loginVO);
    }

    /**
     * 登录
     *
     * @param request 请求对象
     * @param loginVO 登录参数
     * @return 登录结果
     */
    @PostMapping("login")
    public ResultData<Session> login(HttpServletRequest request, LoginVO loginVO) {
        if (loginVO == null) {
            loginVO = new LoginVO();
        }
        loginVO.setTenantId(null);
        String ipAddress = super.getIpAddress(request);
        loginVO.setIpaddress(ipAddress);
        return loginService.login(loginVO);
    }

    /**
     * 登出
     * @return 登出结果
     */
    @PostMapping("logout")
    public ResultData<Void> logout() {
        return loginService.logout();
    }

    /**
     * 查询在线会话
     * @param query 分页参数
     * @return 在线会话分页
     */
    @RequiresPermi("log:login:query")
    @GetMapping("session/pageList")
    public ResultData<PageResult<OnlineSessionResult>> pageOnlineSessionList(BaseQuery query) {
        return onlineSessionService.queryOnlineSessionList(query);
    }

    /**
     * 强制退出
     * @param loginVO 退出的参数
     * @return 退出结果
     */
    @RequiresPermi("log:login:forceLogout")
    @PostMapping("forceLogout")
    public ResultData<Void> forceLogout(LoginVO loginVO) {
        return loginService.forceLogout(loginVO);
    }

    /**
     * 查询用户session
     * @return 验证码
     */
    @GetMapping("session")
    public ResultData<UserResult> session() {
        return loginService.queryLoginSession();
    }
}
