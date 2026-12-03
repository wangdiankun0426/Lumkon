package com.lumkon.dms.util;

import com.lumkon.common.enums.OfficeFormatEnum;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * Office 文件格式检测工具
 */
public final class OfficeFileFormatUtil {
    private final static Logger logger = LoggerFactory.getLogger(OfficeFileFormatUtil.class);

    private OfficeFileFormatUtil() {
    }

    /**
     * 解析回调文件保存扩展名
     * @param format 原文件格式
     * @param bytes 文件内容
     * @return 保存扩展名，格式不匹配返回null
     */
    public static String resolveCallbackExt(OfficeFormatEnum format, byte[] bytes) {
        if (format == null) {
            return null;
        }
        String family = detectDocumentFamily(bytes);
        if (family == null) {
            return format.getExt();
        }
        String saveExt = format.getSaveExt();
        OfficeFormatEnum saveFormat = OfficeFormatEnum.indexOf(saveExt);
        if (saveFormat == null) {
            return null;
        }
        if (!isDetectedFormatMatch(saveFormat, family)) {
            return null;
        }
        return saveExt;
    }

    /**
     * 检测文件格式族
     * @param bytes 文件内容
     * @return 格式族，非ZIP或无法识别返回null
     */
    public static String detectDocumentFamily(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        if (bytes[0] != 'P' || bytes[1] != 'K') {
            return null;
        }
        try (ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zipInputStream.getNextEntry()) != null) {
                String entryName = entry.getName();
                if ("[Content_Types].xml".equals(entryName)) {
                    byte[] entryBytes = zipInputStream.readAllBytes();
                    String content = new String(entryBytes, StandardCharsets.UTF_8);
                    if (content.contains("wordprocessingml")) {
                        return "word";
                    }
                    if (content.contains("spreadsheetml")) {
                        return "cell";
                    }
                    if (content.contains("presentationml")) {
                        return "slide";
                    }
                    return null;
                }
                if ("mimetype".equals(entryName)) {
                    byte[] entryBytes = zipInputStream.readAllBytes();
                    String content = new String(entryBytes, StandardCharsets.UTF_8);
                    if (content.contains("opendocument.text")) {
                        return "odt";
                    }
                    if (content.contains("opendocument.spreadsheet")) {
                        return "ods";
                    }
                    if (content.contains("opendocument.presentation")) {
                        return "odp";
                    }
                    return null;
                }
            }
        } catch (Exception e) {
            logger.warn("detectDocumentFamily error, errMsg={}", e.getMessage());
        }
        return null;
    }

    /**
     * 判断检测格式与保存格式是否匹配
     * @param saveFormat 保存格式
     * @param family 检测格式族
     * @return 匹配返回true
     */
    public static boolean isDetectedFormatMatch(OfficeFormatEnum saveFormat, String family) {
        if (saveFormat == null || family == null) {
            return false;
        }
        String saveExt = saveFormat.getExt();
        if ("odt".equals(family) || "ods".equals(family) || "odp".equals(family)) {
            return saveExt.equals(family);
        }
        String documentType = saveFormat.getDocumentType();
        if (!documentType.equals(family)) {
            return false;
        }
        return !"odt".equals(saveExt) && !"ods".equals(saveExt) && !"odp".equals(saveExt);
    }
}