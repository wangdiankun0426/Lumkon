package com.lumkon.test.audit;

import com.lumkon.config.aspectj.annotation.RequiresPermi;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计权限切面测试夹具
 */
public class AuditPermissionFixture {

    /**
     * 模拟审计导出
     */
    @RequiresPermi("audit:auth:export")
    public void exportAudit() {
    }
}
