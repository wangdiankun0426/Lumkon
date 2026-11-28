package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计差异上下文
 */
public final class AuditDiffContext {

    /**
     * 线程级差异上下文栈
     */
    private static final ThreadLocal<Deque<AuditDiffSnapshot>> CONTEXT = new ThreadLocal<>();

    private AuditDiffContext() {
    }

    /**
     * 压入业务操作差异上下文
     */
    public static void push() {
        Deque<AuditDiffSnapshot> stack = CONTEXT.get();
        if (stack == null) {
            stack = new ArrayDeque<>();
            CONTEXT.set(stack);
        }
        AuditDiffSnapshot snapshot = new AuditDiffSnapshot();
        stack.push(snapshot);
    }

    /**
     * 弹出当前业务操作差异
     * @return 差异快照
     */
    public static AuditDiffSnapshot pop() {
        Deque<AuditDiffSnapshot> stack = CONTEXT.get();
        if (stack == null) {
            return null;
        }
        AuditDiffSnapshot snapshot = stack.poll();
        if (stack.isEmpty()) {
            CONTEXT.remove();
        }
        return snapshot;
    }

    /**
     * 记录变更前白名单字段
     * @param beforeValue 变更前字段
     */
    public static void captureBefore(Map<String, Object> beforeValue) {
        AuditDiffSnapshot snapshot = current();
        if (snapshot == null) {
            return;
        }
        Map<String, Object> snapshotValue = beforeValue == null ? null : new LinkedHashMap<>(beforeValue);
        snapshot.setBeforeValue(snapshotValue);
    }

    /**
     * 记录变更后白名单字段
     * @param afterValue 变更后字段
     */
    public static void captureAfter(Map<String, Object> afterValue) {
        AuditDiffSnapshot snapshot = current();
        if (snapshot == null) {
            return;
        }
        Map<String, Object> snapshotValue = afterValue == null ? null : new LinkedHashMap<>(afterValue);
        snapshot.setAfterValue(snapshotValue);
    }

    /**
     * 记录资源快照
     * @param resourceType 资源类型
     * @param resourceId 资源id
     * @param resourceName 资源名称
     */
    public static void captureResource(String resourceType, String resourceId, String resourceName) {
        AuditDiffSnapshot snapshot = current();
        if (snapshot == null) {
            return;
        }
        snapshot.setResourceType(resourceType);
        snapshot.setResourceId(resourceId);
        snapshot.setResourceName(resourceName);
    }

    /**
     * 标记事务内已录制事件
     * @param eventId 事件标识
     */
    public static void markRecorded(String eventId) {
        AuditDiffSnapshot snapshot = current();
        if (snapshot == null) {
            return;
        }
        snapshot.setRecordedEventId(eventId);
    }

    /**
     * 获取当前差异快照
     * @return 差异快照
     */
    public static AuditDiffSnapshot snapshot() {
        return current();
    }

    /**
     * 取栈顶差异快照
     * @return 差异快照，栈空返回null
     */
    private static AuditDiffSnapshot current() {
        Deque<AuditDiffSnapshot> stack = CONTEXT.get();
        return stack == null ? null : stack.peek();
    }
}
