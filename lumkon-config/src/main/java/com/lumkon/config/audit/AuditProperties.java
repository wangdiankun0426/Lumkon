package com.lumkon.config.audit;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "audit")
public class AuditProperties {

    /**
     * 导出文件存储目录
     */
    private String exportPath;
}
