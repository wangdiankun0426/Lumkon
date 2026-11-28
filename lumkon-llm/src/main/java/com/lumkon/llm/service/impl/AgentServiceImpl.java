package com.lumkon.llm.service.impl;

import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.llm.entity.Agent;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.query.McpQuery;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.query.SkillQuery;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.McpResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.bean.llm.result.SkillResult;
import com.lumkon.common.bean.llm.vo.AgentVO;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.dao.llm.SkillDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.common.enums.AgentToolEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.llm.agent.AgentFactory;
import com.lumkon.llm.service.IAgentService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lumkon.common.utils.BeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-05-17 10:12:34
 */
@Service
public class AgentServiceImpl extends BaseService<AgentQuery, AgentResult> implements IAgentService {
    private final static Logger logger = LoggerFactory.getLogger(AgentServiceImpl.class);
    @Autowired
    private AgentDao agentDao;
    @Autowired
    private AgentFactory agentFactory;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private McpDao mcpDao;
    @Autowired
    private ModelDao modelDao;
    @Autowired
    private SkillDao skillDao;
    @Autowired
    private WfTemplateDao wfTemplateDao;

    /**
     * 创建智能体
     * @param agentVO 智能体数据
     * @return 创建结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.AGENT_INSERT)
    public ResultData<Void> createAgent(AgentVO agentVO) {
        ResultData<Void> result = new ResultData<>();
        if (agentVO == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.isMaxToolCallsValid(agentVO.getMaxToolCalls())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        ResultData<Void> resourceResult = this.validateAgentResources(agentVO);
        if (resourceResult.getCode() != ResultData.OK) {
            return resourceResult;
        }
        Agent agent = new Agent();
        BeanUtil.copyProperties(agentVO, agent);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            agent.setTenantId(SessionHolder.getCurrentTenantId());
        }
        Long id = super.genObjectId(ObjectTypeEnum.AGENT);
        agent.setId(id);
        int count = agentDao.insertDB(agent);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        result.setObjId(agent.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改智能体
     * @param agentVO 智能体数据
     * @return 修改结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.AGENT_UPDATE)
    public ResultData<Void> updateAgent(AgentVO agentVO) {
        ResultData<Void> result = new ResultData<>();
        if (agentVO == null || agentVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!this.isMaxToolCallsValid(agentVO.getMaxToolCalls())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        ResultData<Void> resourceResult = this.validateAgentResources(agentVO);
        if (resourceResult.getCode() != ResultData.OK) {
            return resourceResult;
        }
        AgentQuery agentQuery = new AgentQuery();
        agentQuery.setId(agentVO.getId());
        super.scopeTenant(agentQuery);
        AgentResult agentResult = agentDao.queryAgent(agentQuery);
        if (agentResult == null) {
            result.setErrorCode(ErrorCodeEnum.AGENT_NOT_EXIST);
            return result;
        }
        Agent agent = new Agent();
        BeanUtil.copyProperties(agentVO, agent);
        int count = agentDao.updateDBById(agent);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        // 清掉agent缓存
        agentFactory.clearAgentCache(agentVO.getId());
        result.setObjId(agent.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除智能体
     * @param agentVO 智能体数据
     * @return  删除结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.AGENT_DELETE)
    public ResultData<Void> deleteAgent(AgentVO agentVO) {
        ResultData<Void> result = new ResultData<>();
        if (agentVO == null || agentVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        AgentQuery agentQuery = new AgentQuery();
        agentQuery.setId(agentVO.getId());
        super.scopeTenant(agentQuery);
        AgentResult agentResult = agentDao.queryAgent(agentQuery);
        if (agentResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        Agent agent = new Agent();
        agent.setId(agentVO.getId());
        int count = agentDao.deleteDBById(agent);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        // 清掉agent缓存
        agentFactory.clearAgentCache(agentVO.getId());
        result.setObjId(agent.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询智能体
     * @param query 查询智能体条件
     * @return 分页结果
     */
    @Override
    @DataScope
    public ResultData<PageResult<AgentResult>> pageAgentList(AgentQuery query) {
        ResultData<PageResult<AgentResult>> result = new ResultData<>();
        if (query == null) {
            query = new AgentQuery();
        }
        PageResult<AgentResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询智能体详情
     * @param query 查询智能体条件
     * @return 详情
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.AGENT_DETAIL)
    public ResultData<AgentResult> queryAgentDetail(AgentQuery query) {
        ResultData<AgentResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        AgentResult agentResult = agentDao.queryAgent(query);
        if (agentResult == null) {
            result.setErrorCode(ErrorCodeEnum.AGENT_NOT_EXIST);
            return result;
        }
        result.setData(agentResult);
        result.setObjId(agentResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 统计可用智能体数量，与智能体列表同口径
     * @param query 查询参数
     * @return 数量结果
     */
    @Override
    @DataScope
    public ResultData<Integer> countMyAgents(AgentQuery query) {
        ResultData<Integer> result = new ResultData<>();
        if (query == null) {
            query = new AgentQuery();
        }
        if (!SessionHolder.isSysAdmin()) {
            query.setTenantId(SessionHolder.getCurrentTenantId());
        }
        int count = agentDao.queryAgentCount(query);
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<AgentResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        Map<AgentResult, List<Long>> agentKbIdMap = new HashMap<>();
        Map<AgentResult, List<Long>> agentGraphIdMap = new HashMap<>();
        Map<AgentResult, List<Long>> agentMcpIdMap = new HashMap<>();
        Map<AgentResult, List<Long>> agentSkillIdMap = new HashMap<>();
        Map<AgentResult, Long> agentChatModelIdMap = new HashMap<>();
        list.forEach(agentResult -> {
            agentResult.setStatusName(StatusEnum.indexOf(agentResult.getStatus()).getDesc());
            if (agentResult.getChatModelId() != null) {
                agentChatModelIdMap.put(agentResult, agentResult.getChatModelId());
            }
            List<String> tools = agentFactory.parseTools(agentResult.getTools());
            if (CollectionUtil.isNotEmpty(tools)) {
                String toolsStr = tools.stream().map(tool -> AgentToolEnum.indexOf(tool).getDesc()).collect(Collectors.joining(","));
                agentResult.setToolNames(toolsStr);
            }
            List<Long> kbIds = agentFactory.parseKbIds(agentResult.getKbIds());
            agentKbIdMap.put(agentResult, kbIds);
            List<Long> graphIds = agentFactory.parseGraphIds(agentResult.getGraphIds());
            agentGraphIdMap.put(agentResult, graphIds);
            List<Long> mcpIds = agentFactory.parseMcpIds(agentResult.getMcpIds());
            agentMcpIdMap.put(agentResult, mcpIds);
            List<Long> skillIds = agentFactory.parseSkillIds(agentResult.getSkills());
            agentSkillIdMap.put(agentResult, skillIds);
        });
        supplyChatModelName(agentChatModelIdMap);
        supplyKbNames(agentKbIdMap);
        supplyGraphNames(agentGraphIdMap);
        supplyMcpNames(agentMcpIdMap);
        supplySkillNames(agentSkillIdMap);
    }

    /**
     * 批量补充语言模型名称
     * @param agentChatModelIdMap 智能体与语言模型ID的映射
     */
    private void supplyChatModelName(Map<AgentResult, Long> agentChatModelIdMap) {
        if (agentChatModelIdMap.isEmpty()) {
            return;
        }
        Set<Long> modelIdSet = new HashSet<>(agentChatModelIdMap.values());
        ModelQuery modelQuery = new ModelQuery();
        modelQuery.setPage(false);
        modelQuery.setIds(new ArrayList<>(modelIdSet));
        List<ModelResult> modelResults = modelDao.queryModelList(modelQuery);
        if (CollectionUtil.isEmpty(modelResults)) {
            return;
        }
        Map<Long, String> modelNameMap = modelResults.stream().collect(Collectors.toMap(ModelResult::getId, ModelResult::getName));
        agentChatModelIdMap.forEach((agentResult, modelId) -> {
            String modelName = modelNameMap.get(modelId);
            if (StringUtil.isNotBlank(modelName)) {
                agentResult.setChatModelName(modelName);
            }
        });
    }

    /**
     * 批量补充知识库名称
     * @param agentKbIdMap 智能体与知识库ID列表的映射
     */
    private void supplyKbNames(Map<AgentResult, List<Long>> agentKbIdMap) {
        Set<Long> kbIdSet = new HashSet<>();
        agentKbIdMap.values().forEach(kbIdSet::addAll);
        if (CollectionUtil.isEmpty(kbIdSet)) {
            return;
        }
        KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
        knowledgeQuery.setPage(false);
        knowledgeQuery.setIds(new ArrayList<>(kbIdSet));
        List<KnowledgeResult> knowledgeResults = knowledgeDao.queryKnowledgeList(knowledgeQuery);
        if (CollectionUtil.isEmpty(knowledgeResults)) {
            return;
        }
        Map<Long, String> kbNameMap = knowledgeResults.stream().collect(Collectors.toMap(KnowledgeResult::getId, KnowledgeResult::getName));
        agentKbIdMap.forEach((agentResult, kbIds) -> {
            if (CollectionUtil.isEmpty(kbIds)) {
                return;
            }
            String kbNames = kbIds.stream()
                    .map(kbId -> kbNameMap.getOrDefault(kbId, "未知知识库"))
                    .collect(Collectors.joining(","));
            agentResult.setKbNames(kbNames);
        });
    }

    /**
     * 批量补充知识图谱名称
     * @param agentGraphIdMap 智能体与知识图谱ID列表的映射
     */
    private void supplyGraphNames(Map<AgentResult, List<Long>> agentGraphIdMap) {
        Set<Long> graphIdSet = new HashSet<>();
        agentGraphIdMap.values().forEach(graphIdSet::addAll);
        if (CollectionUtil.isEmpty(graphIdSet)) {
            return;
        }
        KgGraphQuery kgGraphQuery = new KgGraphQuery();
        kgGraphQuery.setPage(false);
        kgGraphQuery.setIds(new ArrayList<>(graphIdSet));
        List<KgGraphResult> kgGraphResults = kgGraphDao.queryKgGraphList(kgGraphQuery);
        if (CollectionUtil.isEmpty(kgGraphResults)) {
            return;
        }
        Map<Long, String> graphNameMap = kgGraphResults.stream().collect(Collectors.toMap(KgGraphResult::getId, KgGraphResult::getName));
        agentGraphIdMap.forEach((agentResult, graphIds) -> {
            if (CollectionUtil.isEmpty(graphIds)) {
                return;
            }
            String graphNames = graphIds.stream()
                    .map(graphId -> graphNameMap.getOrDefault(graphId, "未知知识图谱"))
                    .collect(Collectors.joining(","));
            agentResult.setGraphNames(graphNames);
        });
    }

    /**
     * 批量补充MCP服务器名称
     * @param agentMcpIdMap 智能体与MCP服务器ID列表的映射
     */
    private void supplyMcpNames(Map<AgentResult, List<Long>> agentMcpIdMap) {
        Set<Long> mcpIdSet = new HashSet<>();
        agentMcpIdMap.values().forEach(mcpIdSet::addAll);
        if (CollectionUtil.isEmpty(mcpIdSet)) {
            return;
        }
        McpQuery mcpQuery = new McpQuery();
        mcpQuery.setPage(false);
        mcpQuery.setIds(new ArrayList<>(mcpIdSet));
        List<McpResult> mcpResults = mcpDao.queryMcpList(mcpQuery);
        if (CollectionUtil.isEmpty(mcpResults)) {
            return;
        }
        Map<Long, String> mcpNameMap = mcpResults.stream().collect(Collectors.toMap(McpResult::getId, McpResult::getName));
        agentMcpIdMap.forEach((agentResult, mcpIds) -> {
            if (CollectionUtil.isEmpty(mcpIds)) {
                return;
            }
            String mcpNames = mcpIds.stream()
                    .map(mcpId -> mcpNameMap.getOrDefault(mcpId, "未知MCP服务器"))
                    .collect(Collectors.joining(","));
            agentResult.setMcpNames(mcpNames);
        });
    }

    /**
     * 批量补充技能名称
     * @param agentSkillIdMap 智能体与技能ID列表的映射
     */
    private void supplySkillNames(Map<AgentResult, List<Long>> agentSkillIdMap) {
        Set<Long> skillIdSet = new HashSet<>();
        agentSkillIdMap.values().forEach(skillIdSet::addAll);
        if (CollectionUtil.isEmpty(skillIdSet)) {
            return;
        }
        SkillQuery skillQuery = new SkillQuery();
        skillQuery.setPage(false);
        skillQuery.setIds(new ArrayList<>(skillIdSet));
        List<SkillResult> skillResults = skillDao.querySkillList(skillQuery);
        if (CollectionUtil.isEmpty(skillResults)) {
            return;
        }
        Map<Long, String> skillNameMap = skillResults.stream().collect(Collectors.toMap(SkillResult::getId, SkillResult::getName));
        agentSkillIdMap.forEach((agentResult, skillIds) -> {
            if (CollectionUtil.isEmpty(skillIds)) {
                return;
            }
            String skillNames = skillIds.stream()
                    .map(skillId -> skillNameMap.getOrDefault(skillId, "未知技能"))
                    .collect(Collectors.joining(","));
            agentResult.setSkillNames(skillNames);
        });
    }

    /**
     * 校验单次提问工具调用上限取值，空值放行由构建期取默认
     * @param maxToolCalls 工具调用上限
     * @return 校验通过返回true
     */
    private boolean isMaxToolCallsValid(Integer maxToolCalls) {
        if (maxToolCalls == null) {
            return true;
        }
        return maxToolCalls >= 1 && maxToolCalls <= 100;
    }

    /**
     * 校验智能体绑定的知识库、知识图谱与工作流归属，跨租户引用一律拒绝
     * @param agentVO 智能体数据
     * @return 校验结果
     */
    private ResultData<Void> validateAgentResources(AgentVO agentVO) {
        ResultData<Void> result = new ResultData<>();
        result.setCode(ResultData.OK);
        List<Long> kbIds = agentFactory.parseKbIds(agentVO.getKbIds());
        if (CollectionUtil.isNotEmpty(kbIds)) {
            Set<Long> kbIdSet = new HashSet<>(kbIds);
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setPage(false);
            knowledgeQuery.setIds(new ArrayList<>(kbIdSet));
            super.scopeTenant(knowledgeQuery);
            List<KnowledgeResult> knowledgeResults = knowledgeDao.queryKnowledgeList(knowledgeQuery);
            if (CollectionUtil.isEmpty(knowledgeResults) || knowledgeResults.size() != kbIdSet.size()) {
                result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
                return result;
            }
        }
        List<Long> graphIds = agentFactory.parseGraphIds(agentVO.getGraphIds());
        if (CollectionUtil.isNotEmpty(graphIds)) {
            Set<Long> graphIdSet = new HashSet<>(graphIds);
            KgGraphQuery kgGraphQuery = new KgGraphQuery();
            kgGraphQuery.setPage(false);
            kgGraphQuery.setIds(new ArrayList<>(graphIdSet));
            super.scopeTenant(kgGraphQuery);
            List<KgGraphResult> kgGraphResults = kgGraphDao.queryKgGraphList(kgGraphQuery);
            if (CollectionUtil.isEmpty(kgGraphResults) || kgGraphResults.size() != graphIdSet.size()) {
                result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
                return result;
            }
        }
        List<Long> workflowIds = agentFactory.parseWorkflowIds(agentVO.getWorkflowIds());
        if (CollectionUtil.isNotEmpty(workflowIds)) {
            Set<Long> workflowIdSet = new HashSet<>(workflowIds);
            WfTemplateQuery wfTemplateQuery = new WfTemplateQuery();
            wfTemplateQuery.setPage(false);
            wfTemplateQuery.setIds(new ArrayList<>(workflowIdSet));
            super.scopeTenant(wfTemplateQuery);
            List<WfTemplateResult> wfTemplateResults = wfTemplateDao.queryTemplateList(wfTemplateQuery);
            if (CollectionUtil.isEmpty(wfTemplateResults) || wfTemplateResults.size() != workflowIdSet.size()) {
                result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
                return result;
            }
        }
        return result;
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(AgentQuery query) {
        return agentDao.queryAgentCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<AgentResult> queryList(AgentQuery query) {
        return agentDao.queryAgentList(query);
    }
}
