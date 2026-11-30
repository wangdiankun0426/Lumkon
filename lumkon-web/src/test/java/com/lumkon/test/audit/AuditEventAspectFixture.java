package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.config.aspectj.annotation.AuditEvent;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 23:58:00
 * 审计切面夹具，提供带 @AuditEvent 注解的方法供反射取注解
 */
public class AuditEventAspectFixture {

    /**
     * 角色修改审计方法，注解声明操作类型
     * @return 空结果
     */
    @AuditEvent(eventType = AuditEventEnum.ROLE_UPDATE)
    public ResultData<Void> updateRole() {
        return new ResultData<>();
    }

    /**
     * 仅成功记录的登录审计方法
     * @return 空结果
     */
    @AuditEvent(eventType = AuditEventEnum.LOGIN_SUCCESS, onlySuccess = true)
    public ResultData<Void> loginOnlySuccess() {
        return new ResultData<>();
    }
}
