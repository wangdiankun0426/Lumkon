package com.lumkon.test.llm;

import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.task.ModelTraceTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 17:00:00
 * LLM调用链路定时落库与过期清理任务测试
 */
public class ModelTraceTaskTest {
    private ModelTraceTask modelTraceTask;
    private ModelTraceRecorder modelTraceRecorder;

    @BeforeEach
    void setUp() {
        modelTraceTask = new ModelTraceTask();
        modelTraceRecorder = mock(ModelTraceRecorder.class);
        ReflectionTestUtils.setField(modelTraceTask, "modelTraceRecorder", modelTraceRecorder);
    }

    /**
     * 验证定时触发时委托采集器执行span队列批量落库
     */
    @Test
    void shouldDelegateFlushToRecorder() {
        modelTraceTask.executeFlush();
        verify(modelTraceRecorder).flush();
    }

    /**
     * 验证清理调度触发时委托采集器物理删除超过保留期的span明细
     */
    @Test
    void shouldDelegateCleanExpiredToRecorder() {
        modelTraceTask.cleanExpired();
        verify(modelTraceRecorder).cleanExpired();
    }
}