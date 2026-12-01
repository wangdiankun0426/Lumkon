package com.lumkon.config.util;

import com.lumkon.common.utils.StringUtil;
import org.lionsoul.ip2region.xdb.Searcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-01 15:00:00
 * IP归属地解析工具，基于类路径下的离线数据文件解析来源IP地区
 */
public final class IpRegionUtil {

    private final static Logger logger = LoggerFactory.getLogger(IpRegionUtil.class);

    /**
     * 数据文件路径
     */
    private static final String DATA_FILE = "ip2region/ip2region.xdb";

    /**
     * 地区分隔正则
     */
    private static final String REGION_SPLIT_REGEX = "\\|";

    /**
     * 空地区占位值
     */
    private static final String EMPTY_REGION = "0";

    /**
     * 地区连接符
     */
    private static final String REGION_JOINER = "/";

    /**
     * 检索器实例
     */
    private static volatile Searcher searcher;

    /**
     * 数据文件装载失败标记
     */
    private static volatile boolean loadFailed;

    private IpRegionUtil() {
    }

    /**
     * 解析IP归属地
     * @param ip IP地址
     * @return 地区串，无法解析时返回null
     */
    public static String getRegion(String ip) {
        if (StringUtil.isBlank(ip)) {
            return null;
        }
        Searcher current = getSearcher();
        if (current == null) {
            return null;
        }
        String region;
        try {
            region = current.search(ip.trim());
        } catch (Exception exception) {
            logger.debug("ip region search failed, ip={}", ip, exception);
            return null;
        }
        return formatRegion(region);
    }

    /**
     * 装载数据文件并创建检索器，装载失败只记录一次日志
     * @return 检索器，装载失败返回null
     */
    private static Searcher getSearcher() {
        Searcher current = searcher;
        if (current != null) {
            return current;
        }
        if (loadFailed) {
            return null;
        }
        synchronized (IpRegionUtil.class) {
            if (searcher != null) {
                return searcher;
            }
            if (loadFailed) {
                return null;
            }
            Searcher created = createSearcher();
            if (created == null) {
                loadFailed = true;
                return null;
            }
            searcher = created;
            return created;
        }
    }

    /**
     * 从类路径读取数据文件创建检索器
     * @return 检索器，读取失败返回null
     */
    private static Searcher createSearcher() {
        ClassLoader classLoader = IpRegionUtil.class.getClassLoader();
        try (InputStream inputStream = classLoader.getResourceAsStream(DATA_FILE)) {
            if (inputStream == null) {
                logger.error("ip region data file missing, path={}", DATA_FILE);
                return null;
            }
            byte[] content = inputStream.readAllBytes();
            return Searcher.newWithBuffer(content);
        } catch (IOException exception) {
            logger.error("ip region data file read failed, path={}", DATA_FILE, exception);
            return null;
        }
    }

    /**
     * 格式化地区串，过滤空占位段
     * @param region 原始地区串
     * @return 地区串，无有效段时返回null
     */
    private static String formatRegion(String region) {
        if (StringUtil.isBlank(region)) {
            return null;
        }
        String[] segments = region.split(REGION_SPLIT_REGEX);
        StringBuilder builder = new StringBuilder();
        String previous = null;
        for (String segment : segments) {
            String value = segment.trim();
            if (StringUtil.isBlank(value) || EMPTY_REGION.equals(value)) {
                continue;
            }
            if (value.equals(previous)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(REGION_JOINER);
            }
            builder.append(value);
            previous = value;
        }
        if (builder.length() == 0) {
            return null;
        }
        return builder.toString();
    }
}