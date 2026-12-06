package com.lumkon.dms.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import org.springframework.web.multipart.MultipartFile;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 文档服务，供 Word 等桌面客户端按凭证下载与回存
 */
public interface ILocalOfficeService {

    /**
     * 准备本地 Office 编辑，校验文档并签发凭证
     * @param docId 文档id
     * @return 编辑凭证
     */
    ResultData<LocalOfficeTicket> prepare(Long docId);

    /**
     * 按凭证下载文档副本
     * @param token 编辑凭证
     * @return 文档结果
     */
    ResultData<DocumentResult> download(String token);

    /**
     * 按凭证上传保存并生成新版本
     * @param token 编辑凭证
     * @param file 上传文件
     * @param name 文档名称，为空时取上传文件名
     * @param versionNo 客户端保存前持有的版本号，为空时取凭证记录的版本
     * @return 新版本号
     */
    ResultData<Integer> upload(String token, MultipartFile file, String name, Integer versionNo);

    /**
     * 释放编辑凭证
     * @param token 编辑凭证
     * @return 释放结果
     */
    ResultData<Void> release(String token);

    /**
     * 分页查询可编辑文档
     * @param query 查询参数
     * @return 文档列表
     */
    ResultData<PageResult<DocumentResult>> pageDocumentList(DocumentQuery query);
}
