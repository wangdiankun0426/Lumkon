package com.lumkon.dms.service;

import com.lumkon.common.bean.base.ResultData;

import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-09-17 15:00:00
 * OnlyOffice 在线编辑服务
 */
public interface IOnlyOfficeService {

    /**
     * 查询预览编辑器配置
     * @param id 文档或附件id
     * @param versionId 历史版本id
     * @param source 来源类型
     * @return 编辑器配置
     */
    ResultData<Map<String, Object>> queryViewConfig(Long id, Long versionId, String source);

    /**
     * 查询编辑编辑器配置
     * @param id 文档id
     * @return 编辑器配置
     */
    ResultData<Map<String, Object>> queryEditConfig(Long id);

    /**
     * 下载编辑文件
     * @param id 文档id
     * @param ext 文件后缀
     * @param token 下载凭证
     * @return 文件信息
     */
    ResultData<Map<String, Object>> downloadFile(Long id, String ext, String token);

    /**
     * 处理保存回调
     * @param id 文档id
     * @param ext 文件后缀
     * @param token 下载凭证
     * @param body 回调内容
     * @return 回调响应
     */
    Map<String, Object> handleCallback(Long id, String ext, String token, Map<String, Object> body);
}