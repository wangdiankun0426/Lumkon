package com.lumkon.common.bean.sys.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-29 10:00:00
 * 单篇协议文本
 */
@Data
public class AgreementDocResult extends BaseResult {

    /**
     * 协议标题
     */
    private String title;

    /**
     * 单篇协议展示版本号
     */
    private String version;

    /**
     * 更新日期
     */
    private String updateDate;

    /**
     * 协议章节列表
     */
    private List<AgreementSectionResult> sections;
}
