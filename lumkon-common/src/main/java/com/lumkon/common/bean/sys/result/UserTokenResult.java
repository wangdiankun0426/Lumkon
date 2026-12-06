package com.lumkon.common.bean.sys.result;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.lumkon.common.bean.base.BaseResult;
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
 * 访问令牌结果
 */
@Data
public class UserTokenResult extends BaseResult {

    /**
     * 所属用户id
     **/
    private Long userId;

    /**
     * 令牌名称
     **/
    private String name;

    /**
     * 令牌前缀
     **/
    private String tokenPrefix;

    /**
     * 过期时间
     **/
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp expiresDt;

    /**
     * 最近使用时间
     **/
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp lastUsedDt;
}
