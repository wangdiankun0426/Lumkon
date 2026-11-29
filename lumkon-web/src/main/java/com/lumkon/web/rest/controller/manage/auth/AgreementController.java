package com.lumkon.web.rest.controller.manage.auth;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.result.AgreementResult;
import com.lumkon.manage.auth.IAgreementService;
import com.lumkon.web.rest.controller.BaseController;
import org.springframework.beans.factory.annotation.Autowired;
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
 * @since 2026-11-29 10:00:00
 * 用户协议查询控制器，免登录供各端登录页与协议页使用
 */
@RestController
@RequestMapping("auth")
public class AgreementController extends BaseController {
    @Autowired
    private IAgreementService agreementService;

    /**
     * 查询用户协议与隐私政策
     * @return 全量协议内容
     */
    @PostMapping("agreement")
    public ResultData<AgreementResult> queryAgreement() {
        return agreementService.queryAgreement();
    }
}
