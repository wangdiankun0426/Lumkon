package com.lumkon.common.bean.dms.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 15:00:00
 * 文档关注分页查询参数
 */
@Data
public class DocumentFollowQuery extends BaseQuery {

    /**
     * 关注用户id，仅服务端按会话写入，禁止请求绑定
     */
    @JsonIgnore
    private Long userId;
}