package com.lumkon.test.audit;

import com.lumkon.manage.audit.AuditCsvUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计CSV工具测试
 */
class AuditCsvUtilTest {

    /**
     * 验证公式前缀会被转义且引号和换行保留在合法CSV单元格内
     */
    @Test
    void shouldEscapeFormulaAndCsvCharacters() {
        String formula = AuditCsvUtil.formatCsvCell("=SUM(A1:A2)");
        String quoted = AuditCsvUtil.formatCsvCell("中文,\"测试\"\n换行");
        assertEquals("\"'=SUM(A1:A2)\"", formula);
        assertEquals("\"中文,\"\"测试\"\"\n换行\"", quoted);
    }

    /**
     * 验证空值输出为空单元格以避免文件出现null文本
     */
    @Test
    void shouldWriteNullAsEmptyCell() {
        String value = AuditCsvUtil.formatCsvCell(null);
        assertEquals("", value);
    }
}
