package com.lumkon.common.bean.sys.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 用户访问令牌，仅保存哈希
 */
@Data
public class UserToken extends BaseEntity {

    /**
     * 所属用户id
     **/
    private Long userId;

    /**
     * 令牌名称
     **/
    private String name;

    /**
     * 令牌哈希
     **/
    private String tokenHash;

    /**
     * 令牌前缀
     **/
    private String tokenPrefix;

    /**
     * 过期时间
     **/
    private Timestamp expiresDt;

    /**
     * 最近使用时间
     **/
    private Timestamp lastUsedDt;
}
