package com.lumkon.llm.memory;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.TokenCountEstimator;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * token预算与条数上限双保险的对话记忆窗口
 * 超限时从最旧非系统消息淘汰，恒保留最新一条消息
 */
public class TokenBudgetChatMemory implements ChatMemory {

    private final Object id;
    private final int maxTokens;
    private final int maxMessages;
    private final TokenCountEstimator tokenCountEstimator;
    private final ChatMemoryStore store;

    public TokenBudgetChatMemory(Object id, int maxTokens, int maxMessages,
                                 TokenCountEstimator tokenCountEstimator, ChatMemoryStore store) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        if (maxTokens <= 0) {
            throw new IllegalArgumentException("maxTokens must be positive");
        }
        if (maxMessages <= 0) {
            throw new IllegalArgumentException("maxMessages must be positive");
        }
        if (tokenCountEstimator == null) {
            throw new IllegalArgumentException("tokenCountEstimator must not be null");
        }
        if (store == null) {
            throw new IllegalArgumentException("store must not be null");
        }
        this.id = id;
        this.maxTokens = maxTokens;
        this.maxMessages = maxMessages;
        this.tokenCountEstimator = tokenCountEstimator;
        this.store = store;
    }

    /**
     * 记忆标识
     * @return 记忆id
     */
    @Override
    public Object id() {
        return id;
    }

    /**
     * 追加消息并按token预算与条数上限淘汰
     * @param message 消息
     */
    @Override
    public void add(ChatMessage message) {
        List<ChatMessage> messages = new ArrayList<>(store.getMessages(id));
        if (message instanceof SystemMessage systemMessage) {
            int existingIndex = this.findSystemMessageIndex(messages);
            if (existingIndex >= 0) {
                SystemMessage existing = (SystemMessage) messages.get(existingIndex);
                if (existing.equals(systemMessage)) {
                    return;
                }
                messages.remove(existingIndex);
            }
            messages.add(0, systemMessage);
        } else {
            messages.add(message);
        }
        this.evict(messages);
        store.updateMessages(id, messages);
    }

    /**
     * 读取当前记忆消息
     * @return 消息列表
     */
    @Override
    public List<ChatMessage> messages() {
        return new ArrayList<>(store.getMessages(id));
    }

    /**
     * 清空记忆
     */
    @Override
    public void clear() {
        store.deleteMessages(id);
    }

    /**
     * 查找系统消息位置
     * @param messages 消息列表
     * @return 系统消息下标，不存在返回-1
     */
    private int findSystemMessageIndex(List<ChatMessage> messages) {
        for (int i = 0; i < messages.size(); i++) {
            ChatMessage message = messages.get(i);
            if (message instanceof SystemMessage) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 超预算或超条数时从最旧非系统消息淘汰
     * @param messages 消息列表
     */
    private void evict(List<ChatMessage> messages) {
        while (this.needEvict(messages)) {
            int index = this.findOldestEvictableIndex(messages);
            if (index < 0) {
                return;
            }
            ChatMessage removed = messages.remove(index);
            if (removed instanceof AiMessage aiMessage && aiMessage.hasToolExecutionRequests()) {
                this.removeOrphanToolResults(messages);
            }
        }
    }

    /**
     * 判断是否超出token预算或条数上限
     * @param messages 消息列表
     * @return 是否需要淘汰
     */
    private boolean needEvict(List<ChatMessage> messages) {
        if (messages.size() > maxMessages) {
            return true;
        }
        int tokens = tokenCountEstimator.estimateTokenCountInMessages(messages);
        return tokens > maxTokens;
    }

    /**
     * 查找最旧可淘汰消息，系统消息与最新一条恒保留
     * @param messages 消息列表
     * @return 可淘汰下标，不存在返回-1
     */
    private int findOldestEvictableIndex(List<ChatMessage> messages) {
        int lastIndex = messages.size() - 1;
        for (int i = 0; i < lastIndex; i++) {
            ChatMessage message = messages.get(i);
            if (!(message instanceof SystemMessage)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 清除失去工具调用请求的孤儿工具结果消息
     * @param messages 消息列表
     */
    private void removeOrphanToolResults(List<ChatMessage> messages) {
        Set<String> activeRequestIds = new HashSet<>();
        for (ChatMessage message : messages) {
            if (message instanceof AiMessage aiMessage && aiMessage.hasToolExecutionRequests()) {
                List<ToolExecutionRequest> requests = aiMessage.toolExecutionRequests();
                for (ToolExecutionRequest request : requests) {
                    activeRequestIds.add(request.id());
                }
            }
        }
        messages.removeIf(message -> message instanceof ToolExecutionResultMessage result
                && !activeRequestIds.contains(result.id()));
    }
}
