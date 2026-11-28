package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.result.AuditEventResult;

import java.io.BufferedWriter;
import java.io.IOException;
import java.time.Instant;
import java.util.StringJoiner;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计CSV写入工具
 */
public final class AuditCsvUtil {

    private AuditCsvUtil() {
    }

    /**
     * 写入CSV表头
     * @param writer 写入器
     * @throws IOException 写入异常
     */
    public static void writeHeader(BufferedWriter writer) throws IOException {
        if (writer == null) {
            throw new IllegalArgumentException("写入器不能为空");
        }
        writer.write("eventTime,actorName,actionName,resourceType,resourceId,resourceName,result,failReason,sourceIp,traceId,eventId");
        writer.newLine();
    }

    /**
     * 写入审计事件行
     * @param writer 写入器
     * @param event 审计事件
     * @throws IOException 写入异常
     */
    public static void writeRow(BufferedWriter writer, AuditEventResult event) throws IOException {
        if (writer == null || event == null) {
            throw new IllegalArgumentException("写入参数不能为空");
        }
        Instant eventTime = event.getEventTime();
        String actorName = event.getActorName();
        String actionName = event.getActionName();
        String resourceType = event.getResourceType();
        String resourceId = event.getResourceId();
        String resourceName = event.getResourceName();
        String result = event.getResult();
        String failReason = event.getFailReason();
        String sourceIp = event.getSourceIp();
        String traceId = event.getTraceId();
        String eventId = event.getEventId();
        StringJoiner joiner = new StringJoiner(",");
        joiner.add(formatCsvCell(eventTime));
        joiner.add(formatCsvCell(actorName));
        joiner.add(formatCsvCell(actionName));
        joiner.add(formatCsvCell(resourceType));
        joiner.add(formatCsvCell(resourceId));
        joiner.add(formatCsvCell(resourceName));
        joiner.add(formatCsvCell(result));
        joiner.add(formatCsvCell(failReason));
        joiner.add(formatCsvCell(sourceIp));
        joiner.add(formatCsvCell(traceId));
        joiner.add(formatCsvCell(eventId));
        String line = joiner.toString();
        writer.write(line);
        writer.newLine();
    }

    /**
     * 转义CSV单元格并防止公式执行
     * @param value 原始值
     * @return 安全单元格
     */
    public static String formatCsvCell(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (startsFormula(text)) {
            text = "'" + text;
        }
        String escaped = text.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    /**
     * 判断文本是否以公式前缀开头，防CSV公式注入
     * @param value 单元格文本
     * @return 是否公式前缀
     */
    private static boolean startsFormula(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        char first = value.charAt(0);
        return first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r';
    }
}
