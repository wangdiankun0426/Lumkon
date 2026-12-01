package com.lumkon.test.config;

import com.lumkon.config.util.IpRegionUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-01 15:10:00
 * IP归属地解析工具测试，验证公网地区解析与非法输入兜底
 */
class IpRegionUtilTest {

    /**
     * 验证公网IPv4可解析出非空地区串，且不残留空占位段和原始分隔符
     */
    @Test
    void shouldResolvePublicIpRegion() {
        String region = IpRegionUtil.getRegion("114.114.114.114");
        assertNotNull(region);
        assertFalse(region.contains("|"));
        assertFalse(region.contains("|0|"));
    }

    /**
     * 验证IP为null或空白时不加载数据文件直接返回null
     */
    @Test
    void shouldReturnNullWhenIpBlank() {
        assertNull(IpRegionUtil.getRegion(null));
        assertNull(IpRegionUtil.getRegion(" "));
    }

    /**
     * 验证非法IP查询失败时返回null且不抛出异常
     */
    @Test
    void shouldReturnNullWhenIpInvalid() {
        assertNull(IpRegionUtil.getRegion("not-an-ip"));
    }
}