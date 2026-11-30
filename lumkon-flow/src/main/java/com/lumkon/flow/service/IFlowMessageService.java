package com.lumkon.flow.service;

import com.lumkon.common.bean.base.ResultData;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/8/6 21:34
 */
public interface IFlowMessageService {

    /**
     * 发送流程通知
     * @param instanceId
     * @param msgType
     * @return
     */
    ResultData<Void> sendFlowNotice(String instanceId, Integer msgType);
}
