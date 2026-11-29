package com.lumkon.common.bean.sys.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-29 10:00:00
 * 用户协议与隐私政策全量内容
 */
@Data
public class AgreementResult extends BaseResult {

    /**
     * 协议整体版本号，本地同意凭证按此版本失效
     */
    private String version;

    /**
     * 用户服务协议
     */
    private AgreementDocResult service;

    /**
     * 隐私政策
     */
    private AgreementDocResult privacy;
}
