package com.lumkon.common.bean.workflow.holder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 工作流调用链上下文，跨同步节点执行传播并检测循环调用
 */
public final class WorkflowCallStackHolder {
    private static final ThreadLocal<List<Long>> CALL_CHAIN = new ThreadLocal<>();

    private WorkflowCallStackHolder() {
    }

    /**
     * 获取当前调用链副本
     * @return 调用链
     */
    public static List<Long> getCallChain() {
        List<Long> callChain = CALL_CHAIN.get();
        if (callChain == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(callChain);
    }

    /**
     * 设置当前调用链
     * @param callChain 调用链
     */
    public static void setCallChain(List<Long> callChain) {
        if (callChain == null || callChain.isEmpty()) {
            CALL_CHAIN.remove();
            return;
        }
        CALL_CHAIN.set(new ArrayList<>(callChain));
    }

    /**
     * 清除当前调用链
     */
    public static void clear() {
        CALL_CHAIN.remove();
    }

    /**
     * 包装节点任务并传播调用链
     * @param action 节点任务
     * @param <T> 返回值类型
     * @return 包装后的节点任务
     */
    public static <T> Callable<T> wrap(Callable<T> action) {
        if (action == null) {
            throw new IllegalArgumentException("节点任务不能为空");
        }
        List<Long> captured = getCallChain();
        return () -> {
            List<Long> previous = getCallChain();
            setCallChain(captured);
            try {
                return action.call();
            } finally {
                setCallChain(previous);
            }
        };
    }
}
