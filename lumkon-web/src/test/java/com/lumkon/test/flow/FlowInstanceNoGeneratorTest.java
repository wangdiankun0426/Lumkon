package com.lumkon.test.flow;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FlowTypeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.flow.util.FlowInstanceNoGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 10:00:00
 * 流程编号生成器测试，覆盖类型前缀、租户与类型隔离、日期切换与超限扩展
 */
public class FlowInstanceNoGeneratorTest {
    private final static DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final static Long TENANT_ID = 103L;
    private final static Long OTHER_TENANT_ID = 104L;
    private final static Integer FLOW_TYPE_NORMAL = FlowTypeEnum.NORMAL.getValue();
    private final static Integer FLOW_TYPE_KB_ARCHIVE = FlowTypeEnum.KB_ARCHIVE.getValue();
    private final static Integer FLOW_TYPE_UNKNOWN = 99;
    private final static LocalDate TEST_DATE = LocalDate.of(2026, 12, 2);
    private final static long KEY_EXPIRE_SECONDS = 2L * 24 * 60 * 60;
    private FlowInstanceNoGenerator generator;
    private RedisService redisService;

    @BeforeEach
    void setUp() {
        generator = new FlowInstanceNoGenerator();
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(generator, "redisService", redisService);
    }

    /**
     * 同一租户同一类型同一天连续生成时前缀固定、流水号递增，只在首次生成时设置两天过期
     */
    @Test
    void shouldIncreaseSerialForSameTenantTypeAndDate() {
        String key = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        when(redisService.incr(key, 1)).thenReturn(1L, 2L);
        String firstNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        String secondNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        assertEquals("NL20261202001", firstNo);
        assertEquals("NL20261202002", secondNo);
        verify(redisService, times(1)).expire(key, KEY_EXPIRE_SECONDS);
    }

    /**
     * 不同流程类型使用不同前缀和独立计数键，同一天各自从001开始
     */
    @Test
    void shouldIsolateSerialBetweenFlowTypes() {
        String normalKey = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        String archiveKey = this.buildKey(TENANT_ID, FlowTypeEnum.KB_ARCHIVE.getPrefix(), TEST_DATE);
        when(redisService.incr(normalKey, 1)).thenReturn(1L);
        when(redisService.incr(archiveKey, 1)).thenReturn(1L);
        String normalNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        String archiveNo = generator.generate(TENANT_ID, FLOW_TYPE_KB_ARCHIVE, TEST_DATE);
        assertEquals("NL20261202001", normalNo);
        assertEquals("KA20261202001", archiveNo);
    }

    /**
     * 不同租户使用独立计数键，同类型同日各自从001开始
     */
    @Test
    void shouldIsolateSerialBetweenTenants() {
        String tenantKey = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        String otherTenantKey = this.buildKey(OTHER_TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        when(redisService.incr(tenantKey, 1)).thenReturn(1L);
        when(redisService.incr(otherTenantKey, 1)).thenReturn(1L);
        String tenantNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        String otherTenantNo = generator.generate(OTHER_TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        assertEquals("NL20261202001", tenantNo);
        assertEquals("NL20261202001", otherTenantNo);
    }

    /**
     * 同一租户同类型跨天使用不同计数键，新日期从001重新开始
     */
    @Test
    void shouldRestartSerialOnNextDay() {
        LocalDate nextDate = TEST_DATE.plusDays(1);
        String todayKey = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        String nextDayKey = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), nextDate);
        when(redisService.incr(todayKey, 1)).thenReturn(8L);
        when(redisService.incr(nextDayKey, 1)).thenReturn(1L);
        String todayNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        String nextDayNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, nextDate);
        assertEquals("NL20261202008", todayNo);
        assertEquals("NL20261203001", nextDayNo);
    }

    /**
     * 当天流水号超过999时按实际位数继续递增，不截断
     */
    @Test
    void shouldExpandSerialBeyondThreeDigits() {
        String key = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        when(redisService.incr(key, 1)).thenReturn(1000L);
        String instanceNo = generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, TEST_DATE);
        assertEquals("NL202612021000", instanceNo);
    }

    /**
     * 未知流程类型按普通流程前缀生成，避免编号缺失
     */
    @Test
    void shouldFallbackUnknownTypeToNormalPrefix() {
        String key = this.buildKey(TENANT_ID, FlowTypeEnum.NORMAL.getPrefix(), TEST_DATE);
        when(redisService.incr(key, 1)).thenReturn(1L);
        String instanceNo = generator.generate(TENANT_ID, FLOW_TYPE_UNKNOWN, TEST_DATE);
        assertEquals("NL20261202001", instanceNo);
    }

    /**
     * 租户id为空时拒绝生成并抛出参数错误，不访问Redis
     */
    @Test
    void shouldRejectNullTenant() {
        BaseException exception = assertThrows(BaseException.class, () -> generator.generate(null, FLOW_TYPE_NORMAL, TEST_DATE));
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), exception.getCode());
        verifyNoInteractions(redisService);
    }

    /**
     * 日期为空时拒绝生成并抛出参数错误，不访问Redis
     */
    @Test
    void shouldRejectNullDate() {
        BaseException exception = assertThrows(BaseException.class, () -> generator.generate(TENANT_ID, FLOW_TYPE_NORMAL, null));
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), exception.getCode());
        verifyNoInteractions(redisService);
    }

    /**
     * 构建租户、类型与日期的计数键
     * @param tenantId 租户id
     * @param prefix 类型前缀
     * @param date 编号日期
     * @return 计数键
     */
    private String buildKey(Long tenantId, String prefix, LocalDate date) {
        String datePart = date.format(DATE_FORMATTER);
        return ObjectCacheKey.FLOW_INSTANCE_NO + tenantId + "_" + prefix + "_" + datePart;
    }
}