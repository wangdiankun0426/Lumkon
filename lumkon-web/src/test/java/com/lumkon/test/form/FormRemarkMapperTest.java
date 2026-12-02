package com.lumkon.test.form;

import com.lumkon.common.bean.form.entity.Form;
import com.lumkon.common.bean.form.query.FormQuery;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.parsing.XNode;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 15:30:00
 * 表单备注字段 Mapper 测试，校验查询、新增与修改语句均包含备注列
 */
public class FormRemarkMapperTest {
    private final static String FORM_MAPPER = "mapper/form/FormDao.xml";
    private final static String FORM_INSERT_STATEMENT = "com.lumkon.dao.form.FormDao.insert";
    private final static String FORM_UPDATE_STATEMENT = "com.lumkon.dao.form.FormDao.updateById";
    private final static String FORM_QUERY_STATEMENT = "com.lumkon.dao.form.FormDao.queryForm";
    private final static String REMARK = "用于流程审批的请假表单";
    private Configuration configuration;

    @BeforeEach
    void setUp() throws IOException {
        configuration = new Configuration();
        this.parseMapper(FORM_MAPPER);
    }

    /**
     * 查询语句列清单包含备注列
     */
    @Test
    void shouldSelectRemarkColumn() {
        FormQuery query = new FormQuery();
        query.setId(100L);
        String sql = this.buildSql(FORM_QUERY_STATEMENT, query);
        assertTrue(sql.contains("remark"));
    }

    /**
     * 新增语句写入备注参数
     */
    @Test
    void shouldInsertRemark() {
        Form form = new Form();
        form.setName("请假表单");
        form.setRemark(REMARK);
        String sql = this.buildSql(FORM_INSERT_STATEMENT, form);
        assertTrue(sql.contains("remark"));
    }

    /**
     * 修改语句在传入备注时更新备注列
     */
    @Test
    void shouldUpdateRemark() {
        Form form = new Form();
        form.setId(100L);
        form.setRemark(REMARK);
        String sql = this.buildSql(FORM_UPDATE_STATEMENT, form);
        assertTrue(sql.contains("remark = ?"));
    }

    /**
     * 解析指定 Mapper 资源
     * @param resource Mapper 资源路径
     */
    private void parseMapper(String resource) throws IOException {
        try (InputStream inputStream = Resources.getResourceAsStream(resource)) {
            Map<String, XNode> sqlFragments = configuration.getSqlFragments();
            XMLMapperBuilder builder = new XMLMapperBuilder(inputStream, configuration, resource, sqlFragments);
            builder.parse();
        }
    }

    /**
     * 按 Mapper 语句 id 与参数构造动态 SQL
     * @param statementId Mapper 语句 id
     * @param parameterObject 查询参数
     * @return 动态 SQL 文本
     */
    private String buildSql(String statementId, Object parameterObject) {
        MappedStatement statement = configuration.getMappedStatement(statementId);
        BoundSql boundSql = statement.getBoundSql(parameterObject);
        return boundSql.getSql();
    }
}