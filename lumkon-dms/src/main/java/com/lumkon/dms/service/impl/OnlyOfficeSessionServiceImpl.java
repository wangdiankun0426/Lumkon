package com.lumkon.dms.service.impl;

import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dms.service.IOnlyOfficeSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 14:00:00
 * OnlyOffice 编辑会话服务实现
 */
@Service
public class OnlyOfficeSessionServiceImpl implements IOnlyOfficeSessionService {
    private final static Logger logger = LoggerFactory.getLogger(OnlyOfficeSessionServiceImpl.class);
    /**
     * 编辑会话有效期：12小时（秒），与编辑凭证保持一致
     */
    private final static long SESSION_EXPIRE_SECONDS = 12 * 60 * 60L;
    @Autowired
    private RedisService redisService;

    /**
     * 获取或创建文档编辑会话key
     * @param docId 文档id
     * @return 编辑会话文档key
     */
    @Override
    public String resolveEditSessionKey(Long docId) {
        if (docId == null) {
            return null;
        }
        String cacheKey = this.buildCacheKey(docId);
        try {
            String sessionId = redisService.getValue(cacheKey);
            if (StringUtil.isNotBlank(sessionId)) {
                redisService.expire(cacheKey, SESSION_EXPIRE_SECONDS);
                return this.buildDocumentKey(docId, sessionId);
            }
            String newSessionId = this.generateSessionId();
            boolean locked = redisService.setIfAbsent(cacheKey, newSessionId, SESSION_EXPIRE_SECONDS, TimeUnit.SECONDS);
            if (locked) {
                return this.buildDocumentKey(docId, newSessionId);
            }
            sessionId = redisService.getValue(cacheKey);
            if (StringUtil.isNotBlank(sessionId)) {
                return this.buildDocumentKey(docId, sessionId);
            }
            return this.buildDocumentKey(docId, newSessionId);
        } catch (Exception e) {
            logger.warn("resolveEditSessionKey error, docId={}", docId, e);
            String fallbackSessionId = this.generateSessionId();
            return this.buildDocumentKey(docId, fallbackSessionId);
        }
    }

    /**
     * 判断文档key是否属于当前编辑会话
     * @param docId 文档id
     * @param documentKey 文档key
     * @return 匹配返回true
     */
    @Override
    public boolean matchesEditSession(Long docId, String documentKey) {
        if (docId == null || StringUtil.isBlank(documentKey)) {
            return false;
        }
        String cacheKey = this.buildCacheKey(docId);
        try {
            String sessionId = redisService.getValue(cacheKey);
            if (StringUtil.isBlank(sessionId)) {
                return false;
            }
            String expectedKey = this.buildDocumentKey(docId, sessionId);
            return expectedKey.equals(documentKey);
        } catch (Exception e) {
            logger.warn("matchesEditSession error, docId={}", docId, e);
            return false;
        }
    }

    /**
     * 续期文档编辑会话
     * @param docId 文档id
     */
    @Override
    public void renewEditSession(Long docId) {
        if (docId == null) {
            return;
        }
        String cacheKey = this.buildCacheKey(docId);
        try {
            redisService.expire(cacheKey, SESSION_EXPIRE_SECONDS);
        } catch (Exception e) {
            logger.warn("renewEditSession error, docId={}", docId, e);
        }
    }

    /**
     * 清理文档编辑会话
     * @param docId 文档id
     */
    @Override
    public void clearEditSession(Long docId) {
        if (docId == null) {
            return;
        }
        String cacheKey = this.buildCacheKey(docId);
        try {
            redisService.del(cacheKey);
        } catch (Exception e) {
            logger.warn("clearEditSession error, docId={}", docId, e);
        }
    }

    /**
     * 构造会话缓存key
     * @param docId 文档id
     * @return 缓存key
     */
    private String buildCacheKey(Long docId) {
        return ObjectCacheKey.ONLYOFFICE_EDIT_SESSION + docId;
    }

    /**
     * 构造编辑会话文档key
     * @param docId 文档id
     * @param sessionId 会话id
     * @return 文档key
     */
    private String buildDocumentKey(Long docId, String sessionId) {
        return "d" + docId + "_s" + sessionId;
    }

    /**
     * 生成会话id
     * @return 会话id
     */
    private String generateSessionId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}