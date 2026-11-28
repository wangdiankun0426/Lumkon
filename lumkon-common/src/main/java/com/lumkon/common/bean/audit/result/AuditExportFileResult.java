package com.lumkon.common.bean.audit.result;

import com.lumkon.common.bean.base.BaseResult;
import lombok.Data;
import org.springframework.core.io.Resource;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出文件结果
 */
@Data
public class AuditExportFileResult extends BaseResult {

    /**
     * 导出文件资源
     */
    private Resource resource;

    /**
     * 导出文件名
     */
    private String fileName;

    /**
     * 文件字节大小
     */
    private Long fileSize;
}