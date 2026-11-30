package com.lumkon.common.bean.dms.result;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * zip整包导入结果回报
 */
@Data
public class ZipImportResult {

    /**
     * 成功创建的文档数量
     **/
    private Integer createdCount = 0;

    /**
     * 新建的分类数量
     **/
    private Integer createdCategoryCount = 0;

    /**
     * 后缀不支持被跳过的文件相对路径
     **/
    private List<String> skippedFiles = new ArrayList<>();

    /**
     * 创建失败的文件相对路径
     **/
    private List<String> failedFiles = new ArrayList<>();
}
