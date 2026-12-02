package com.lumkon.flow.util;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FlowTypeEnum;
import com.lumkon.config.redis.RedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-01 10:00:00
 * 流程编号生成器，按租户与日期独立计数
 */
@Component
public class FlowInstanceNoGenerator {
    private final static DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final static String SERIAL_FORMAT = "%03d";
    private final static long KEY_EXPIRE_SECONDS = 2L * 24 * 60 * 60;

    @Autowired
    private RedisService redisService;

    /**
     * 生成当前日期的流程编号
     * @param tenantId 租户id
     * @param flowType 流程类型
     * @return 流程编号
     */
    public String generate(Long tenantId, Integer flowType) {
        LocalDate today = LocalDate.now();
        return this.generate(tenantId, flowType, today);
    }

    /**
     * 生成指定日期的流程编号，类型前缀区分流程类型，流水号超过三位时按实际位数继续递增
     * @param tenantId 租户id
     * @param flowType 流程类型
     * @param date 编号日期
     * @return 流程编号
     */
    public String generate(Long tenantId, Integer flowType, LocalDate date) {
        if (tenantId == null || date == null) {
            throw new BaseException(ErrorCodeEnum.INVALID_PARAM);
        }
        String prefix = FlowTypeEnum.indexOf(flowType).getPrefix();
        String datePart = date.format(DATE_FORMATTER);
        String key = ObjectCacheKey.FLOW_INSTANCE_NO + tenantId + "_" + prefix + "_" + datePart;
        long sequence = redisService.incr(key, 1);
        if (sequence == 1) {
            redisService.expire(key, KEY_EXPIRE_SECONDS);
        }
        String serial = String.format(SERIAL_FORMAT, sequence);
        return prefix + datePart + serial;
    }
}