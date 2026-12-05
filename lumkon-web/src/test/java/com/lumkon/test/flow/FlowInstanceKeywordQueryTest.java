package com.lumkon.test.flow;

import com.lumkon.common.bean.flow.query.FlowInstanceCopyQuery;
import com.lumkon.common.bean.flow.query.FlowInstanceQuery;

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
 * @since 2026-12-02 10:00:00
 * 流程实例检索条件测试，校验关键字同时匹配标题与编号，以及标题、编号各自独立检索
 */
public class FlowInstanceKeywordQueryTest {
    private final static String FLOW_INSTANCE_MAPPER = "mapper/flow/FlowInstanceDao.xml";
    private final static String FLOW_INSTANCE_COPY_MAPPER = "mapper/flow/FlowInstanceCopyDao.xml";
    private final static String FLOW_INSTANCE_LIST_STATEMENT = "com.lumkon.dao.flow.FlowInstanceDao.queryInstanceList";
    private final static String FLOW_INSTANCE_COPY_LIST_STATEMENT = "com.lumkon.dao.flow.FlowInstanceCopyDao.queryCopyList";
    private final static String KEYWORD = "NL2026";
    private final static String TITLE_LIKE_SQL = "name like concat('%', ?, '%')";
    private final static String NUMBER_LIKE_SQL = "instance_no like concat('%', ?, '%')";
    private Configuration configuration;

    @BeforeEach
    void setUp() throws IOException {
        configuration = new Configuration();
        this.parseMapper(FLOW_INSTANCE_MAPPER);
        this.parseMapper(FLOW_INSTANCE_COPY_MAPPER);
    }

    /**
     * 流程实例列表传关键字时同时拼接标题与编号的模糊条件
     */
    @Test
    void shouldMatchTitleAndNumberForInstanceList() {
        FlowInstanceQuery query = new FlowInstanceQuery();
        query.setKeyword(KEYWORD);
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_LIST_STATEMENT, query);
        assertTrue(sql.contains(TITLE_LIKE_SQL));
        assertTrue(sql.contains(NUMBER_LIKE_SQL));
    }

    /**
     * 流程实例列表未传关键字时不追加标题与编号条件
     */
    @Test
    void shouldIgnoreKeywordForInstanceListWhenAbsent() {
        FlowInstanceQuery query = new FlowInstanceQuery();
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_LIST_STATEMENT, query);
        assertFalse(sql.contains(TITLE_LIKE_SQL));
        assertFalse(sql.contains(NUMBER_LIKE_SQL));
    }

    /**
     * 抄送列表传关键字时在所属流程实例子查询中同时匹配标题与编号
     */
    @Test
    void shouldMatchTitleAndNumberForCopyList() {
        FlowInstanceCopyQuery query = new FlowInstanceCopyQuery();
        query.setKeyword(KEYWORD);
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_COPY_LIST_STATEMENT, query);
        assertTrue(sql.contains(TITLE_LIKE_SQL));
        assertTrue(sql.contains(NUMBER_LIKE_SQL));
    }

    /**
     * 抄送列表未传关键字时不生成所属流程实例子查询条件
     */
    @Test
    void shouldIgnoreKeywordForCopyListWhenAbsent() {
        FlowInstanceCopyQuery query = new FlowInstanceCopyQuery();
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_COPY_LIST_STATEMENT, query);
        assertFalse(sql.contains(TITLE_LIKE_SQL));
        assertFalse(sql.contains(NUMBER_LIKE_SQL));
    }

    /**
     * 流程实例列表单独传编号时只拼接编号条件，不牵连标题条件
     */
    @Test
    void shouldMatchNumberOnlyForInstanceListWhenInstanceNoPresent() {
        FlowInstanceQuery query = new FlowInstanceQuery();
        query.setInstanceNo(KEYWORD);
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_LIST_STATEMENT, query);
        assertTrue(sql.contains(NUMBER_LIKE_SQL));
        assertFalse(sql.contains(TITLE_LIKE_SQL));
    }

    /**
     * 抄送列表单独传编号时在所属流程实例子查询中只匹配编号
     */
    @Test
    void shouldMatchNumberOnlyForCopyListWhenInstanceNoPresent() {
        FlowInstanceCopyQuery query = new FlowInstanceCopyQuery();
        query.setInstanceNo(KEYWORD);
        query.setPage(false);
        String sql = this.buildSql(FLOW_INSTANCE_COPY_LIST_STATEMENT, query);
        assertTrue(sql.contains(NUMBER_LIKE_SQL));
        assertFalse(sql.contains(TITLE_LIKE_SQL));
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