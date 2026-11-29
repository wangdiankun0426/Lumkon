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
 * 协议章节
 */
@Data
public class AgreementSectionResult extends BaseResult {

    /**
     * 章节标题
     */
    private String heading;

    /**
     * 章节段落列表
     */
    private List<String> paragraphs;
}
