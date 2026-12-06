package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dms.service.ILocalOfficeSessionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 编辑会话服务实现
 */
@Service
public class LocalOfficeSessionServiceImpl implements ILocalOfficeSessionService {
    private final static Logger logger = LoggerFactory.getLogger(LocalOfficeSessionServiceImpl.class);
    /**
     * 编辑凭证有效期：12小时，每次使用滑动续期
     */
    private final static long TICKET_EXPIRE_SECONDS = 12 * 60 * 60L;
    @Autowired
    private RedisService redisService;

    /**
     * 签发编辑凭证
     * @param docId 文档id
     * @param versionNo 当前版本号
     * @param name 文档名称
     * @param ext 拓展名
     * @param size 文件大小
     * @return 编辑凭证，缓存写入失败返回 null
     */
    @Override
    public LocalOfficeTicket issueTicket(Long docId, Integer versionNo, String name, String ext, Long size) {
        if (docId == null) {
            return null;
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        LocalOfficeTicket ticket = new LocalOfficeTicket();
        ticket.setToken(token);
        ticket.setDocId(docId);
        ticket.setVersionNo(versionNo);
        ticket.setName(name);
        ticket.setExt(ext);
        ticket.setSize(size);
        ticket.setUserId(SessionHolder.getCurrentUserId());
        ticket.setTenantId(SessionHolder.getCurrentTenantId());
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + token;
        boolean cached = redisService.setStr(ticketKey, JsonUtil.toString(ticket), TICKET_EXPIRE_SECONDS);
        if (!cached) {
            logger.error("issue local edit ticket failed, docId={}", docId);
            return null;
        }
        return ticket;
    }

    /**
     * 校验并续期编辑凭证
     * @param token 编辑凭证
     * @return 凭证内容，失效返回 null
     */
    @Override
    public LocalOfficeTicket resolveTicket(String token) {
        if (StringUtil.isBlank(token)) {
            return null;
        }
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + token;
        String ticketJson = redisService.getValue(ticketKey);
        if (StringUtil.isBlank(ticketJson)) {
            return null;
        }
        LocalOfficeTicket ticket;
        try {
            ticket = JsonUtil.toObject(ticketJson, LocalOfficeTicket.class);
        } catch (Exception ex) {
            // 缓存内容被写坏或结构变更时按失效处理，不带崩下载 / 上传接口；令牌不落日志
            logger.warn("resolve local edit ticket failed, error={}", ex.getMessage());
            return null;
        }
        if (ticket == null || ticket.getDocId() == null) {
            return null;
        }
        redisService.expire(ticketKey, TICKET_EXPIRE_SECONDS);
        return ticket;
    }

    /**
     * 释放编辑凭证
     * @param token 编辑凭证
     */
    @Override
    public void release(String token) {
        if (StringUtil.isBlank(token)) {
            return;
        }
        redisService.del(ObjectCacheKey.LOCAL_OFFICE_TICKET + token);
    }

    /**
     * 保存成功后把凭证里记录的版本号推进到新版本
     * @param token 编辑凭证
     * @param versionNo 新版本号
     */
    @Override
    public void refreshVersion(String token, Integer versionNo) {
        if (StringUtil.isBlank(token) || versionNo == null) {
            return;
        }
        // 先按正常流程校验并续期：凭证已失效时不再重建，避免给过期会话续命
        LocalOfficeTicket ticket = this.resolveTicket(token);
        if (ticket == null) {
            return;
        }
        ticket.setVersionNo(versionNo);
        String ticketKey = ObjectCacheKey.LOCAL_OFFICE_TICKET + token;
        boolean cached = redisService.setStr(ticketKey, JsonUtil.toString(ticket), TICKET_EXPIRE_SECONDS);
        if (!cached) {
            logger.warn("refresh local edit ticket version failed, docId={}, versionNo={}", ticket.getDocId(), versionNo);
        }
    }
}
