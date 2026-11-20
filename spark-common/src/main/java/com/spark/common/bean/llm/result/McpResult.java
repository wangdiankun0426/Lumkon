package com.spark.common.bean.llm.result;

import com.spark.common.bean.base.BaseResult;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/07/19 15:10:00
 */
@Data
public class McpResult extends BaseResult {

    /**
     * 名称（唯一标识）
     **/
    private String name;

    /**
     * 传输类型：2:HTTP，3:SSE
     **/
    private Integer transport;

    /**
     * 传输类型名称
     **/
    private String transportName;

    /**
     * 服务URL
     **/
    private String url;

    /**
     * 连接超时秒
     **/
    private Long timeout;

    /**
     * 描述
     **/
    private String description;

    /**
     * 状态：1:启用，-1:禁用
     **/
    private Integer status;

    /**
     * 状态名称
     **/
    private String statusName;

    /**
     * 健康状态：1正常，2异常
     **/
    private Integer healthStatus;

    /**
     * 健康状态名称
     **/
    private String healthStatusName;

    /**
     * 最近探活时间
     **/
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private Timestamp lastCheckDt;

    /**
     * 最近探活错误
     **/
    private String lastError;

}
