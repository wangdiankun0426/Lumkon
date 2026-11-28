package com.lumkon.test.system;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.sys.DepartmentDao;
import com.lumkon.manage.sys.impl.DepartmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 18:00:00
 * 部门code三位分段生成与溢出守护测试
 */
public class DepartmentCodeTest {
    private DepartmentServiceImpl departmentService;
    private RedisService redisService;
    private DepartmentDao departmentDao;

    @BeforeEach
    void setUp() {
        departmentService = new DepartmentServiceImpl();
        redisService = mock(RedisService.class);
        departmentDao = mock(DepartmentDao.class);
        ReflectionTestUtils.setField(departmentService, "redisService", redisService);
        ReflectionTestUtils.setField(departmentService, "departmentDao", departmentDao);
    }

    /**
     * 验证空部门id直接返回null不触发计数
     */
    @Test
    void shouldReturnNullForNullDeptId() {
        String code = ReflectionTestUtils.invokeMethod(departmentService, "genDepartmentCode", (Object) null);
        assertNull(code);
    }

    /**
     * 验证常规计数生成三位code段
     */
    @Test
    void shouldGenerateThreeDigitCode() {
        when(redisService.incr(anyString(), eq(1L))).thenReturn(5L);
        String code = ReflectionTestUtils.invokeMethod(departmentService, "genDepartmentCode", 100L);
        assertEquals("005", code);
    }

    /**
     * 验证计数归零时从库中最大code末三位恢复计数后继续递增
     */
    @Test
    void shouldRecoverCounterFromMaxCode() {
        when(redisService.incr(anyString(), eq(1L))).thenReturn(1L, 8L);
        when(departmentDao.getMaxCode(100L)).thenReturn("001007");
        String code = ReflectionTestUtils.invokeMethod(departmentService, "genDepartmentCode", 100L);
        assertEquals("008", code);
        verify(redisService).setObj(anyString(), eq(7));
    }

    /**
     * 验证计数超过999抛出子部门数量已达上限，避免产出四位code段
     */
    @Test
    void shouldThrowWhenCounterExhausted() {
        when(redisService.incr(anyString(), eq(1L))).thenReturn(1000L);
        BaseException exception = assertThrows(BaseException.class,
                () -> ReflectionTestUtils.invokeMethod(departmentService, "genDepartmentCode", 100L));
        assertEquals(ErrorCodeEnum.DEPT_CODE_EXHAUSTED.getValue(), exception.getCode());
    }

    /**
     * 验证恢复计数后仍超过999同样抛出上限异常
     */
    @Test
    void shouldThrowWhenRecoveredCounterExhausted() {
        when(redisService.incr(anyString(), eq(1L))).thenReturn(1L, 1000L);
        when(departmentDao.getMaxCode(100L)).thenReturn("001999");
        BaseException exception = assertThrows(BaseException.class,
                () -> ReflectionTestUtils.invokeMethod(departmentService, "genDepartmentCode", 100L));
        assertEquals(ErrorCodeEnum.DEPT_CODE_EXHAUSTED.getValue(), exception.getCode());
    }
}