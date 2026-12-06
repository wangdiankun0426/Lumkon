package com.lumkon.common.bean.sys.vo;

import com.lumkon.common.bean.base.BaseVO;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 访问令牌参数
 */
@Data
public class UserTokenVO extends BaseVO {

    /**
     * 令牌名称
     **/
    private String name;

    /**
     * 有效天数
     **/
    private Integer expireDays;
}
