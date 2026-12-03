package com.lumkon.dms.service;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 14:00:00
 * OnlyOffice 编辑会话服务
 */
public interface IOnlyOfficeSessionService {

    /**
     * 获取或创建文档编辑会话key
     * @param docId 文档id
     * @return 编辑会话文档key
     */
    String resolveEditSessionKey(Long docId);

    /**
     * 判断文档key是否属于当前编辑会话
     * @param docId 文档id
     * @param documentKey 文档key
     * @return 匹配返回true
     */
    boolean matchesEditSession(Long docId, String documentKey);

    /**
     * 续期文档编辑会话
     * @param docId 文档id
     */
    void renewEditSession(Long docId);

    /**
     * 清理文档编辑会话
     * @param docId 文档id
     */
    void clearEditSession(Long docId);
}