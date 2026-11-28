package com.lumkon.manage.audit;

import com.lumkon.common.bean.base.ResultData;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计发件箱服务
 */
public interface IAuditOutboxService {

    /**
     * 发布待投递事件
     * @return 发布成功数量
     */
    ResultData<Integer> relayPendingEvents();

    /**
     * 清理已发布事件
     * @return 清理数量
     */
    ResultData<Integer> cleanPublishedEvents();
}
