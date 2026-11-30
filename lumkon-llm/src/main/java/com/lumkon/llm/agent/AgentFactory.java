package com.lumkon.llm.agent;

import com.lumkon.common.bean.base.SessionSnapshot;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.AgentResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.bean.llm.result.SkillResult;
import com.lumkon.common.bean.llm.entity.Agent;
import com.lumkon.common.bean.llm.entity.Mcp;
import com.lumkon.common.bean.llm.query.McpQuery;
import com.lumkon.common.enums.AgentToolEnum;
import com.lumkon.llm.agent.IAgent;
import com.lumkon.llm.agent.guard.AgentToolErrorHandler;
import com.lumkon.llm.agent.guard.AgentToolGuard;
import com.lumkon.llm.agent.guard.GuardedToolExecutor;
import com.lumkon.llm.agent.guard.GuardedToolProvider;
import com.lumkon.dao.llm.AgentDao;
import com.lumkon.dao.llm.McpDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.dao.llm.SkillDao;
import com.lumkon.llm.mcp.McpClientManager;
import com.lumkon.llm.memory.RedisChatMemory;
import com.lumkon.llm.memory.TokenBudgetChatMemory;
import com.lumkon.llm.model.streaming.ContextStreamingChatModel;
import com.lumkon.llm.model.factory.ModelFactory;
import com.lumkon.llm.tools.KnowledgeSearchTool;
import com.lumkon.llm.tools.CommunityReportTool;
import com.lumkon.llm.tools.KnowledgeGraphSearchTool;
import com.lumkon.llm.tools.UnifiedSearchTool;
import com.lumkon.llm.tools.SkillTool;
import com.lumkon.llm.tools.WorkflowTool;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.openai.OpenAiChatModelName;
import dev.langchain4j.model.openai.OpenAiTokenCountEstimator;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/05/14
 * 基于Agent ID构建和缓存Agent实例
 */
@Component
public class AgentFactory {
    private final static Logger logger = LoggerFactory.getLogger(AgentFactory.class);
    // token估算采用o200k_base分词器，非OpenAI模型按近似值做预算管控
    private static final OpenAiTokenCountEstimator TOKEN_ESTIMATOR = new OpenAiTokenCountEstimator(OpenAiChatModelName.GPT_4_O);
    // 启用token预算的最小上下文窗口，低于该值回退条数窗口
    private static final int MIN_TOKEN_CONTEXT_LENGTH = 1024;
    @Autowired
    private ModelFactory modelFactory;
    @Autowired
    private AgentDao agentDao;
    @Autowired
    private ModelDao modelDao;
    @Autowired
    private KnowledgeSearchTool knowledgeSearchTool;
    @Autowired
    private KnowledgeGraphSearchTool knowledgeGraphSearchTool;
    @Autowired
    private UnifiedSearchTool unifiedSearchTool;
    @Autowired
    private CommunityReportTool communityReportTool;
    @Autowired
    private SkillTool skillTool;
    @Autowired
    private WorkflowTool workflowTool;
    @Autowired
    private SkillDao skillDao;
    @Autowired
    private RedisChatMemory redisChatMemory;
    @Autowired
    private McpClientManager mcpClientManager;
    @Autowired
    private McpDao mcpDao;
    @Autowired
    private AgentToolGuard agentToolGuard;
    @Autowired
    private ModelTraceRecorder modelTraceRecorder;
    // Agent缓存，key为agentId，value为构建好的IAgent实例
    private final Map<Long, IAgent> agentCache = new ConcurrentHashMap<>();

    /**
     * 根据Agent ID构建Agent实例（带缓存）
     * 如果该Agent已缓存，则直接返回；否则从数据库加载配置（含绑定的语言模型）并构建
     *
     * @param agentId Agent的ID
     * @return IAgent实例
     */
    public IAgent build(Long agentId) {
        if (agentId == null) {
            throw new IllegalStateException("agentId must not be null");
        }
        // 检查缓存
        IAgent cachedAgent = agentCache.get(agentId);
        if (cachedAgent != null) {
            logger.info("get agent from cache, agentId={}", agentId);
            return cachedAgent;
        }
        // 从数据库加载Agent配置
        Agent agent = this.loadAgentFromDb(agentId);
        if (agent == null) {
            throw new IllegalStateException("Agent not found with id: " + agentId);
        }
        Long chatModelId = agent.getChatModelId();
        if (chatModelId == null) {
            throw new IllegalStateException("Agent未配置语言模型, agentId: " + agentId);
        }
        IAgent newAgent = this.assembleAgent(agent,
                modelFactory.getStreamingChatModel(chatModelId),
                modelFactory.getChatModel(chatModelId));
        // 存入缓存
        agentCache.put(agentId, newAgent);
        logger.info("agent built and cached, agentId={}, name={}, desc={}", agentId, agent.getName(), agent.getDescription());
        return newAgent;
    }

    /**
     * 按请求构建Agent实例（不缓存），流式模型包装请求级登录会话快照，供WS流式对话使用
     * @param agentId Agent的ID
     * @param snapshot 本次请求的登录会话快照
     * @return IAgent实例
     */
    public IAgent buildForRequest(Long agentId, SessionSnapshot snapshot) {
        if (agentId == null) {
            throw new IllegalStateException("agentId must not be null");
        }
        if (snapshot == null) {
            throw new IllegalStateException("snapshot must not be null");
        }
        Agent agent = this.loadAgentFromDb(agentId);
        if (agent == null) {
            throw new IllegalStateException("Agent not found with id: " + agentId);
        }
        Long chatModelId = agent.getChatModelId();
        if (chatModelId == null) {
            throw new IllegalStateException("Agent未配置语言模型, agentId: " + agentId);
        }
        StreamingChatModel streamingModel = new ContextStreamingChatModel(
                modelFactory.getStreamingChatModel(chatModelId), snapshot);
        IAgent newAgent = this.assembleAgent(agent, streamingModel, modelFactory.getChatModel(chatModelId));
        logger.info("agent built for request, agentId={}", agentId);
        return newAgent;
    }

    /**
     * 从数据库加载Agent配置
     */
    private Agent loadAgentFromDb(Long agentId) {
        AgentQuery query = new AgentQuery();
        query.setId(agentId);
        AgentResult result = agentDao.queryAgent(query);
        if (result == null) {
            return null;
        }
        Agent agent = new Agent();
        agent.setId(result.getId());
        agent.setName(result.getName());
        agent.setChatModelId(result.getChatModelId());
        agent.setSysPrompt(result.getSysPrompt());
        agent.setMaxMessages(result.getMaxMessages());
        agent.setMaxToolCalls(result.getMaxToolCalls());
        agent.setTools(result.getTools());
        agent.setDescription(result.getDescription());
        agent.setKbIds(result.getKbIds());
        agent.setGraphIds(result.getGraphIds());
        agent.setMcpIds(result.getMcpIds());
        agent.setSkills(result.getSkills());
        agent.setWorkflowIds(result.getWorkflowIds());
        return agent;
    }
    
    /**
     * 清除指定Agent的缓存
     * 当Agent配置修改后调用此方法，下次使用时会重新加载
     *
     * @param agentId Agent的ID
     */
    public void clearAgentCache(Long agentId) {
        if (agentId == null) {
            return;
        }
        agentCache.remove(agentId);
        logger.info("agent cache cleared, agentId={}", agentId);
    }

    /**
     * 模型配置变更后清除全部Agent缓存
     */
    public void clearAllAgentCache() {
        agentCache.clear();
        logger.info("all agent caches cleared");
    }

    /**
     * 技能变更后清除绑定该技能的Agent缓存
     * 技能装配目录是构建期快照，技能名称/描述/停用或删除后需重建绑定Agent
     *
     * @param skillId 技能ID
     */
    public void clearAgentsBySkill(Long skillId) {
        if (skillId == null) {
            return;
        }
        List<Long> agentIds = agentDao.queryAgentIdsBySkill(skillId);
        if (CollectionUtil.isEmpty(agentIds)) {
            return;
        }
        for (Long agentId : agentIds) {
            this.clearAgentCache(agentId);
        }
        logger.info("agent caches cleared by skill change, skillId={}", skillId);
    }

    /**
     * 回滚失败轮次的记忆，截断最后一条匹配问题的用户消息及其后全部消息
     * @param memoryId 会话id
     * @param question 原问题
     */
    public void rollbackFailedTurn(Object memoryId, String question) {
        if (memoryId == null) {
            return;
        }
        if (StringUtil.isBlank(question)) {
            return;
        }
        List<ChatMessage> messages = redisChatMemory.getMessages(memoryId);
        if (CollectionUtil.isEmpty(messages)) {
            return;
        }
        int matchIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            ChatMessage message = messages.get(i);
            if (!(message instanceof UserMessage userMessage)) {
                continue;
            }
            String text = this.extractUserText(userMessage);
            if (question.equals(text)) {
                matchIndex = i;
                break;
            }
        }
        if (matchIndex < 0) {
            return;
        }
        List<ChatMessage> retainedView = messages.subList(0, matchIndex);
        List<ChatMessage> retained = new ArrayList<>(retainedView);
        redisChatMemory.updateMessages(memoryId, retained);
        int removedCount = messages.size() - matchIndex;
        logger.info("failed turn memory rolled back, memoryId={}, removedCount={}", memoryId, removedCount);
    }

    /**
     * 组装Agent实例，同步与流式模型、记忆、工具、技能、MCP全部在此挂载
     * @param agent Agent配置
     * @param streamingModel 流式模型
     * @param chatModel 同步模型
     * @return IAgent实例
     */
    private IAgent assembleAgent(Agent agent, StreamingChatModel streamingModel, ChatModel chatModel) {
        int maxMessages = agent.getMaxMessages() != null ? agent.getMaxMessages() : 10;
        int maxToolCalls = agent.getMaxToolCalls() != null ? agent.getMaxToolCalls() : AgentToolGuard.DEFAULT_MAX_TOOL_CALLS;
        Integer contextLength = this.queryContextLength(agent.getChatModelId());
        // 构建Agent，记忆通过redisChatMemory持久化，按memoryId（spaceId）隔离
        // 同步兜底上限放宽一次，让守卫的中文超限异常先于SDK内置异常抛出
        AiServices<IAgent> builder = AiServices.builder(IAgent.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingModel)
                .maxToolCallingRoundTrips(maxToolCalls + 1)
                .toolExecutionErrorHandler(new AgentToolErrorHandler())
                .chatMemoryProvider(memoryId -> this.createChatMemory(memoryId, contextLength, maxMessages));
        // 组装系统提示词，Agent自定义提示词优先，否则使用默认的工具优先提示词
        String prompt = "你是一个智能助手。当用户提出问题时，请优先使用可用的工具来获取准确信息。如果工具可以提供相关信息，必须先调用工具，不要仅凭自己的知识直接回答。";
        if (StringUtil.isNotBlank(agent.getSysPrompt())) {
            prompt = agent.getSysPrompt();
        }
        // 添加工具
        List<Object> toolObjects = new ArrayList<>();
        List<String> toolList = this.parseTools(agent.getTools());
        if (CollectionUtil.isNotEmpty(toolList)) {
            List<Long> kbIds = parseKbIds(agent.getKbIds());
            List<Long> graphIds = parseGraphIds(agent.getGraphIds());
            // 双绑定且两路ID均非空时统一为单工具，避免模型并列调用召回不稳
            boolean unified = toolList.contains(AgentToolEnum.SEARCH_KB.getType())
                    && toolList.contains(AgentToolEnum.SEARCH_KG.getType())
                    && CollectionUtil.isNotEmpty(kbIds)
                    && CollectionUtil.isNotEmpty(graphIds);
            if (unified) {
                UnifiedSearchTool unifiedTool = unifiedSearchTool.forAgent(kbIds, graphIds);
                toolObjects.add(unifiedTool);
            }
            for (String tool : toolList) {
                if (AgentToolEnum.SEARCH_KB.getType().equals(tool)) {
                    if (unified) {
                        continue;
                    }
                    toolObjects.add(knowledgeSearchTool.forAgent(kbIds));
                } else if (AgentToolEnum.SEARCH_KG.getType().equals(tool)) {
                    if (unified) {
                        continue;
                    }
                    toolObjects.add(knowledgeGraphSearchTool.forAgent(graphIds));
                } else if (AgentToolEnum.SEARCH_COMMUNITY.getType().equals(tool)) {
                    if (CollectionUtil.isNotEmpty(graphIds)) {
                        CommunityReportTool communityTool = communityReportTool.forAgent(graphIds);
                        toolObjects.add(communityTool);
                    }
                } else {
                    logger.warn("unknown tools={}", tool);
                }
            }
        }
        // 装配技能：目录注入系统提示词，并提供技能读取工具供命中时拉取全文
        List<Long> skillIds = this.parseSkillIds(agent.getSkills());
        if (CollectionUtil.isNotEmpty(skillIds)) {
            List<SkillResult> enabledSkills = skillDao.queryEnabledSkillList(skillIds);
            if (CollectionUtil.isNotEmpty(enabledSkills)) {
                String catalog = this.buildSkillCatalogText(enabledSkills);
                prompt = prompt + "\n\n" + catalog;
                List<Long> enabledSkillIds = enabledSkills.stream().map(SkillResult::getId).toList();
                toolObjects.add(skillTool.forAgent(enabledSkillIds));
            }
        }
        Map<ToolSpecification, ToolExecutor> toolMap = new HashMap<>();
        for (Object toolObject : toolObjects) {
            Map<ToolSpecification, ToolExecutor> singleToolMap = GuardedToolExecutor.fromToolObject(toolObject, agentToolGuard, maxToolCalls, modelTraceRecorder);
            toolMap.putAll(singleToolMap);
        }
        // 装配工作流工具，仅开启且已发布的模板生效
        List<Long> workflowIds = this.parseWorkflowIds(agent.getWorkflowIds());
        Map<ToolSpecification, ToolExecutor> workflowToolMap = workflowTool.forAgent(workflowIds);
        for (Map.Entry<ToolSpecification, ToolExecutor> entry : workflowToolMap.entrySet()) {
            GuardedToolExecutor guardedExecutor = new GuardedToolExecutor(entry.getValue(), agentToolGuard, maxToolCalls, modelTraceRecorder);
            toolMap.put(entry.getKey(), guardedExecutor);
        }
        if (!workflowToolMap.isEmpty()) {
            prompt = prompt + "\n\n工作流工具调用规则：只有用户意图与工作流描述明确匹配时才调用；缺少必填参数必须先追问，不得猜测；返回运行中或等待人工审核时不得宣称已完成；已返回实例id后不得重复提交相同任务。";
        }
        String finalPrompt = prompt;
        builder.systemMessageProvider(sm -> finalPrompt);
        if (!toolMap.isEmpty()) {
            builder.tools(toolMap);
        }
        // 注入MCP工具
        List<McpClient> mcpClients = this.loadMcpClients(agent.getMcpIds());
        if (CollectionUtil.isNotEmpty(mcpClients)) {
            McpToolProvider mcpToolProvider = McpToolProvider.builder()
                    .mcpClients(mcpClients)
                    .failIfOneServerFails(false)
                    .build();
            GuardedToolProvider guardedToolProvider = new GuardedToolProvider(mcpToolProvider, agentToolGuard, maxToolCalls, modelTraceRecorder);
            builder.toolProvider(guardedToolProvider);
        }
        return builder.build();
    }

    /**
     * 查询语言模型的上下文窗口
     * @param chatModelId 语言模型id
     * @return 上下文窗口token数，未配置返回null
     */
    private Integer queryContextLength(Long chatModelId) {
        ModelQuery modelQuery = new ModelQuery();
        modelQuery.setId(chatModelId);
        ModelResult modelResult = modelDao.queryModel(modelQuery);
        if (modelResult == null) {
            return null;
        }
        return modelResult.getContextLength();
    }

    /**
     * 按模型上下文窗口创建对话记忆，窗口有效时用token预算加条数双保险
     * @param memoryId 记忆id
     * @param contextLength 上下文窗口token数
     * @param maxMessages 条数上限
     * @return 对话记忆
     */
    private ChatMemory createChatMemory(Object memoryId, Integer contextLength, int maxMessages) {
        if (contextLength == null || contextLength < MIN_TOKEN_CONTEXT_LENGTH) {
            return MessageWindowChatMemory.builder()
                    .id(memoryId)
                    .maxMessages(maxMessages)
                    .chatMemoryStore(redisChatMemory)
                    .build();
        }
        // 预留25%窗口给系统提示词、工具定义与模型输出
        int maxTokens = contextLength / 4 * 3;
        return new TokenBudgetChatMemory(memoryId, maxTokens, maxMessages, TOKEN_ESTIMATOR, redisChatMemory);
    }

    /**
     * 解析工具字符串为列表
     */
    public List<String> parseTools(String toolsStr) {
        if (StringUtil.isBlank(toolsStr)) {
            return new ArrayList<>();
        }
        List<String> tools = new ArrayList<>();
        String[] toolArray = toolsStr.split(",");
        for (String tool : toolArray) {
            String trimmed = tool.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                tools.add(trimmed);
            }
        }
        return tools;
    }

    /**
     * 解析知识库ID列表字符串为Long列表
     * @param kbIdsStr 知识库ID列表字符串（CSV格式）
     * @return 知识库ID列表
     */
    public List<Long> parseKbIds(String kbIdsStr) {
        List<Long> kbIds = new ArrayList<>();
        if (StringUtil.isBlank(kbIdsStr)) {
            return kbIds;
        }
        String[] idArray = kbIdsStr.split(",");
        for (String id : idArray) {
            String trimmed = id.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                try {
                    kbIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    logger.warn("invalid knowledge base id, id={}", trimmed);
                }
            }
        }
        return kbIds;
    }

    /**
     * 解析知识图谱ID列表字符串为Long列表
     * @param graphIdsStr 知识图谱ID列表字符串（CSV格式）
     * @return 知识图谱ID列表
     */
    public List<Long> parseGraphIds(String graphIdsStr) {
        List<Long> graphIds = new ArrayList<>();
        if (StringUtil.isBlank(graphIdsStr)) {
            return graphIds;
        }
        String[] idArray = graphIdsStr.split(",");
        for (String id : idArray) {
            String trimmed = id.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                try {
                    graphIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    logger.warn("invalid knowledge graph id, id={}", trimmed);
                }
            }
        }
        return graphIds;
    }

    /**
     * 解析MCP服务器ID列表字符串为Long列表
     * @param McpIdsStr MCP服务器ID列表字符串（CSV格式）
     * @return MCP服务器ID列表
     */
    public List<Long> parseMcpIds(String McpIdsStr) {
        List<Long> McpIds = new ArrayList<>();
        if (StringUtil.isBlank(McpIdsStr)) {
            return McpIds;
        }
        String[] idArray = McpIdsStr.split(",");
        for (String id : idArray) {
            String trimmed = id.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                try {
                    McpIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    logger.warn("invalid mcp server id, id={}", trimmed);
                }
            }
        }
        return McpIds;
    }

    /**
     * 解析工作流ID列表字符串为Long列表
     * @param workflowIdsStr 工作流ID列表字符串（CSV格式）
     * @return 工作流ID列表
     */
    public List<Long> parseWorkflowIds(String workflowIdsStr) {
        List<Long> workflowIds = new ArrayList<>();
        if (StringUtil.isBlank(workflowIdsStr)) {
            return workflowIds;
        }
        String[] idArray = workflowIdsStr.split(",");
        for (String id : idArray) {
            String trimmed = id.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                try {
                    workflowIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    logger.warn("invalid workflow id, id={}", trimmed);
                }
            }
        }
        return workflowIds;
    }

    /**
     * 解析技能ID列表字符串为Long列表
     * @param skillsStr 技能ID列表字符串（CSV格式）
     * @return 技能ID列表
     */
    public List<Long> parseSkillIds(String skillsStr) {
        List<Long> skillIds = new ArrayList<>();
        if (StringUtil.isBlank(skillsStr)) {
            return skillIds;
        }
        String[] idArray = skillsStr.split(",");
        for (String id : idArray) {
            String trimmed = id.trim();
            if (StringUtil.isNotBlank(trimmed)) {
                try {
                    skillIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    logger.warn("invalid skill id, id={}", trimmed);
                }
            }
        }
        return skillIds;
    }

    /**
     * 构建技能装配目录文本
     * @param skills 已启用的技能列表
     * @return 目录文本
     */
    private String buildSkillCatalogText(List<SkillResult> skills) {
        StringBuilder sb = new StringBuilder();
        sb.append("【已装配技能目录】\n");
        sb.append("当用户请求与下列某项技能能力相匹配时，你必须先调用read_skill工具并传入对应技能名称，读取该技能全文，再严格按其指令执行；若没有任何技能与当前问题匹配，不要调用read_skill。\n");
        sb.append("部分技能附带资源文件，读取技能全文后会列出资源文件清单，可按需调用read_skill_file读取对应文件。\n");
        for (SkillResult skill : skills) {
            sb.append("- 技能名称：").append(skill.getName()).append("；用途描述：").append(skill.getDescription()).append("\n");
        }
        sb.append("【目录结束】");
        return sb.toString();
    }

    /**
     * 加载MCP服务器并建立连接
     * @param McpIdsStr MCP服务器ID列表字符串
     * @return MCP客户端列表
     */
    private List<McpClient> loadMcpClients(String McpIdsStr) {
        List<Long> McpIds = parseMcpIds(McpIdsStr);
        if (CollectionUtil.isEmpty(McpIds)) {
            return new ArrayList<>();
        }
        McpQuery query = new McpQuery();
        query.setIds(McpIds);
        query.setPage(false);
        List<Mcp> mcpList = mcpDao.queryMcpConfigList(query);
        if (CollectionUtil.isEmpty(mcpList)) {
            return new ArrayList<>();
        }
        return mcpClientManager.connectToServers(mcpList);
    }

    /**
     * 提取用户消息文本，多模态消息拼接全部文本内容
     * @param userMessage 用户消息
     * @return 文本内容
     */
    private String extractUserText(UserMessage userMessage) {
        if (userMessage.hasSingleText()) {
            return userMessage.singleText();
        }
        StringBuilder sb = new StringBuilder();
        for (Content content : userMessage.contents()) {
            if (content instanceof TextContent textContent) {
                if (sb.length() > 0) {
                    sb.append("\n");
                }
                sb.append(textContent.text());
            }
        }
        return sb.toString();
    }
}
