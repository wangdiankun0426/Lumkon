package com.lumkon.common.bean.sys.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 访问令牌查询参数
 */
@Data
public class UserTokenQuery extends BaseQuery {

    /**
     * 所属用户id
     **/
    private Long userId;

    /**
     * 令牌哈希
     **/
    private String tokenHash;

    /**
     * 令牌名称
     **/
    private String name;
}
