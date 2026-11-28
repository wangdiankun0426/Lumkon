package com.lumkon.common.bean.audit.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计动作目录项
 */
@Data
public class AuditActionResult extends BaseResult {

    /**
     * 动作编码
     */
    private String action;

    /**
     * 动作名称
     */
    private String actionName;
}