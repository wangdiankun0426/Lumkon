package com.lumkon.test.workflow;

import com.lumkon.common.bean.workflow.query.WfInstanceQuery;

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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 15:00:00
 * 工作流实例名称检索条件测试，校验查询与计数语句均按模板名称模糊过滤
 */
public class WfInstanceNameQueryTest {
    private final static String WF_INSTANCE_MAPPER = "mapper/workflow/WfInstanceDao.xml";
    private final static String WF_INSTANCE_LIST_STATEMENT = "com.lumkon.dao.workflow.WfInstanceDao.queryInstanceList";
    private final static String WF_INSTANCE_COUNT_STATEMENT = "com.lumkon.dao.workflow.WfInstanceDao.queryInstanceCount";
    private final static String NAME = "日报";
    private final static String NAME_LIKE_SQL = "name like concat('%', ?, '%')";
    private final static String TEMPLATE_SUBQUERY_SQL = "ri.template_id in (";
    private Configuration configuration;

    @BeforeEach
    void setUp() throws IOException {
        configuration = new Configuration();
        this.parseMapper(WF_INSTANCE_MAPPER);
    }

    /**
     * 查询语句传名称时按模板名称子查询过滤
     */
    @Test
    void shouldMatchTemplateNameForInstanceList() {
        String sql = this.buildSql(WF_INSTANCE_LIST_STATEMENT, this.buildQuery(NAME));
        assertTrue(sql.contains(TEMPLATE_SUBQUERY_SQL));
        assertTrue(sql.contains(NAME_LIKE_SQL));
    }

    /**
     * 计数语句传名称时同样按模板名称子查询过滤，不依赖模板表别名
     */
    @Test
    void shouldMatchTemplateNameForInstanceCount() {
        String sql = this.buildSql(WF_INSTANCE_COUNT_STATEMENT, this.buildQuery(NAME));
        assertTrue(sql.contains(TEMPLATE_SUBQUERY_SQL));
        assertTrue(sql.contains(NAME_LIKE_SQL));
    }

    /**
     * 未传名称时查询与计数语句都不追加模板名称条件
     */
    @Test
    void shouldIgnoreNameWhenAbsent() {
        WfInstanceQuery query = this.buildQuery(null);
        String listSql = this.buildSql(WF_INSTANCE_LIST_STATEMENT, query);
        String countSql = this.buildSql(WF_INSTANCE_COUNT_STATEMENT, query);
        assertFalse(listSql.contains(NAME_LIKE_SQL));
        assertFalse(countSql.contains(NAME_LIKE_SQL));
    }

    /**
     * 构建实例查询参数
     * @param name 工作流名称
     * @return 查询参数
     */
    private WfInstanceQuery buildQuery(String name) {
        WfInstanceQuery query = new WfInstanceQuery();
        query.setName(name);
        query.setPage(false);
        return query;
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
     * 按 Mapper 语句 id 与查询参数构造动态 SQL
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