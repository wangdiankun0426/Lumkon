package com.lumkon.manage.auth;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.sys.result.AgreementResult;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-29 10:00:00
 * 用户协议与隐私政策查询服务
 */
public interface IAgreementService {

    /**
     * 查询全量用户协议与隐私政策
     * @return 协议内容
     */
    ResultData<AgreementResult> queryAgreement();
}
