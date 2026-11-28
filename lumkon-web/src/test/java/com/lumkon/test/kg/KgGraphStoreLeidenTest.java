package com.lumkon.test.kg;

import com.lumkon.kg.store.KgGraphStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.neo4j.driver.Value;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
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
 * @since 2026-11-21 16:00:00
 * Leiden社区检测的cypher执行、跨图过滤与投影清理测试
 */
public class KgGraphStoreLeidenTest {
    private KgGraphStore kgGraphStore;
    private Driver neo4jDriver;
    private Session session;

    @BeforeEach
    void setUp() {
        kgGraphStore = new KgGraphStore();
        neo4jDriver = mock(Driver.class);
        session = mock(Session.class);
        ReflectionTestUtils.setField(kgGraphStore, "neo4jDriver", neo4jDriver);
        when(neo4jDriver.session()).thenReturn(session);
        Result emptyResult = mock(Result.class);
        when(session.run(anyString())).thenReturn(emptyResult);
    }

    /**
     * 验证Leiden按无向投影执行并按社区分组，归属其他图谱的节点行被过滤，结束后投影被清理
     */
    @Test
    void shouldGroupCommunitiesAndFilterForeignGraph() {
        Record ownRowA = buildRecord(11L, 1L, 0L);
        Record ownRowB = buildRecord(12L, 1L, 0L);
        Record foreignRow = buildRecord(99L, 2L, 0L);
        Result leidenResult = mock(Result.class);
        when(leidenResult.hasNext()).thenReturn(true, true, true, false);
        when(leidenResult.next()).thenReturn(ownRowA, ownRowB, foreignRow);
        when(session.run(contains("gds.leiden.stream"))).thenReturn(leidenResult);
        Map<Integer, List<Long>> communities = kgGraphStore.findCommunities(1L);
        assertEquals(1, communities.size());
        assertEquals(List.of(11L, 12L), communities.get(0));
        verify(session).run(contains("gds.graph.project('kg-leiden-1'"));
        verify(session).run(contains("UNDIRECTED"));
        verify(session).run(contains("gds.leiden.stream('kg-leiden-1')"));
        verify(session).run(contains("gds.graph.drop('kg-leiden-1')"));
        verify(session, times(3)).close();
    }

    /**
     * 验证图谱id为空时守护直接返回空映射，不触达驱动
     */
    @Test
    void shouldReturnEmptyOnNullGraphId() {
        Map<Integer, List<Long>> communities = kgGraphStore.findCommunities(null);
        assertTrue(communities.isEmpty());
        verifyNoInteractions(neo4jDriver);
    }

    /**
     * 验证Leiden执行异常时返回空映射不抛出，finally仍清理投影
     */
    @Test
    void shouldDropProjectionOnLeidenException() {
        when(session.run(contains("gds.leiden.stream"))).thenThrow(new RuntimeException("gds unavailable"));
        Map<Integer, List<Long>> communities = kgGraphStore.findCommunities(1L);
        assertTrue(communities.isEmpty());
        verify(session).run(contains("gds.graph.drop('kg-leiden-1')"));
    }

    /**
     * 构造Leiden结果行
     * @param entityId 实体id
     * @param nodeGraphId 节点归属图谱id
     * @param communityId 社区编号
     * @return 结果行
     */
    private Record buildRecord(Long entityId, Long nodeGraphId, Long communityId) {
        Record record = mock(Record.class);
        Value entityValue = mock(Value.class);
        when(entityValue.asLong()).thenReturn(entityId);
        Value graphValue = mock(Value.class);
        when(graphValue.asLong(anyLong())).thenReturn(nodeGraphId);
        Value communityValue = mock(Value.class);
        when(communityValue.asLong()).thenReturn(communityId);
        when(record.get("entityId")).thenReturn(entityValue);
        when(record.get("nodeGraphId")).thenReturn(graphValue);
        when(record.get("communityId")).thenReturn(communityValue);
        return record;
    }
}