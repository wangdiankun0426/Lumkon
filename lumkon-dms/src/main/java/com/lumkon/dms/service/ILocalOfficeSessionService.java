package com.lumkon.dms.service;

import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 编辑会话服务，负责编辑凭证的签发、校验与释放
 */
public interface ILocalOfficeSessionService {

    /**
     * 签发编辑凭证
     * @param docId 文档id
     * @param versionNo 当前版本号
     * @param name 文档名称
     * @param ext 拓展名
     * @param size 文件大小
     * @return 编辑凭证，缓存写入失败返回 null
     */
    LocalOfficeTicket issueTicket(Long docId, Integer versionNo, String name, String ext, Long size);

    /**
     * 校验并续期编辑凭证
     * @param token 编辑凭证
     * @return 凭证内容，失效返回 null
     */
    LocalOfficeTicket resolveTicket(String token);

    /**
     * 释放编辑凭证
     * @param token 编辑凭证
     */
    void release(String token);

    /**
     * 保存成功后把凭证里记录的版本号推进到新版本，作为下次保存的冲突基线
     * @param token 编辑凭证
     * @param versionNo 新版本号
     */
    void refreshVersion(String token, Integer versionNo);
}
