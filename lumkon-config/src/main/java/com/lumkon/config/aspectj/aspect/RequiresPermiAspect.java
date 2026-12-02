package com.lumkon.config.aspectj.aspect;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.constant.AspectOrder;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-13 16:00:00
 * 操作权限切面，按权限串校验当前用户，无权限直接拦截
 */
@Aspect
@Component
@Order(AspectOrder.ROLE_PERMISSION)
public class RequiresPermiAspect {
    private final static Logger logger = LoggerFactory.getLogger(RequiresPermiAspect.class);
    /**
     * 站点管理员通配权限串
     */
    private static final String ALL_PERMISSION = "*:*:*";

    /**
     * 切点
     */
    @Pointcut("@annotation(com.lumkon.config.aspectj.annotation.RequiresPermi)")
    public void pointcut() {}

    /**
     * 方法之前校验操作权限，拒绝行为不记录审计
     */
    @Before(value = "pointcut()")
    public void doBefore(JoinPoint joinPoint) {
        RequiresPermi annotation = getAnnotation(joinPoint);
        if (annotation == null) {
            return;
        }
        String[] permsList = annotation.value();
        if (permsList.length == 0) {
            throw new BaseException(ErrorCodeEnum.NO_PERMISSION);
        }
        // 未登录快速失败
        Long userId = SessionHolder.getCurrentUserId();
        if (userId == null) {
            throw new BaseException(ErrorCodeEnum.NOT_LOGIN);
        }
        // 系统管理员放行
        if (SessionHolder.isSysAdmin()) {
            return;
        }
        Set<String> permissions = SessionHolder.getCurrentPermissions();
        for (String perms : permsList) {
            if (StringUtil.isNotBlank(perms) && hasPermission(permissions, perms)) {
                return;
            }
        }
        logger.warn("permission denied, userId={}, perms={}", userId, Arrays.toString(permsList));
        throw new BaseException(ErrorCodeEnum.NO_PERMISSION);
    }

    /**
     * 判断权限集合是否命中目标权限串或通配权限
     * @param permissions 权限集合
     * @param perms 目标权限串
     * @return 命中返回true
     */
    private boolean hasPermission(Set<String> permissions, String perms) {
        if (CollectionUtil.isEmpty(permissions)) {
            return false;
        }
        if (permissions.contains(ALL_PERMISSION)) {
            return true;
        }
        return permissions.contains(perms);
    }

    /**
     * 获取方法上的操作权限注解
     * @param joinPoint 连接点
     * @return 注解
     */
    private RequiresPermi getAnnotation(JoinPoint joinPoint) {
        Signature signature = joinPoint.getSignature();
        MethodSignature methodSignature = (MethodSignature) signature;
        Method method = methodSignature.getMethod();
        if (method != null) {
            return method.getAnnotation(RequiresPermi.class);
        }
        return null;
    }
}
