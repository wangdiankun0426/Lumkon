package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.config.aspectj.annotation.LogOperate;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计操作切面测试夹具
 */
public class AuditOperateFixture {

    /**
     * 模拟角色修改
     * @return 修改结果
     */
    @LogOperate(operateType = OperateTypeEnum.ROLE_UPDATE)
    public ResultData<Void> updateRole() {
        return new ResultData<>();
    }

    /**
     * 模拟用户详情
     * @return 详情结果
     */
    @LogOperate(operateType = OperateTypeEnum.USER_DETAIL)
    public ResultData<Void> queryUserDetail() {
        return new ResultData<>();
    }
}
