package com.lumkon.config.aspectj.annotation;

import com.lumkon.common.enums.AuditEventEnum;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 23:55:00
 * 审计事件采集注解，标记的方法返回后由切片按操作类型构造审计事件投递；业务挂载过自定义事件时以挂载为准
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditEvent {

    /**
     * 审计操作类型
     * @return 操作类型枚举
     */
    AuditEventEnum eventType();

    /**
     * 为true时仅业务返回成功才记录审计事件，登录场景屏蔽失败记录
     * @return 是否仅成功记录
     */
    boolean onlySuccess() default false;
}
