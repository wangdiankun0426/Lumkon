package com.lumkon.config.audit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计时钟配置
 */
@Configuration
public class AuditTimeConfig {

    /**
     * 创建UTC时钟
     * @return UTC时钟
     */
    @Bean
    public Clock auditClock() {
        return Clock.systemUTC();
    }
}
