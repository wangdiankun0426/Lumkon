package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 10:00:00
 * 静默降级点位枚举
 */
public enum DegradePointEnum {

    /**
     * QA命中跳过检索，分母为kb检索调用数
     */
    KB_QA_HIT("KB_QA_HIT", "QA命中跳过检索"),
    /**
     * QA检索异常，分母为QA检索执行数
     */
    KB_QA_ERROR("KB_QA_ERROR", "QA检索异常"),
    /**
     * 重排失败回退原序，分母为已配置且候选大于1的有效重排数
     */
    KB_RERANK_FALLBACK("KB_RERANK_FALLBACK", "重排失败回退原序"),
    /**
     * 向量检索异常返空，分母为向量检索执行数
     */
    KB_VECTOR_ERROR("KB_VECTOR_ERROR", "向量检索异常返空"),
    /**
     * 实体抽取失败回退整句，分母为提问实体抽取数
     */
    KG_EXTRACT_FALLBACK("KG_EXTRACT_FALLBACK", "实体抽取失败回退整句"),
    /**
     * 语义召回失败退化关键词，分母为语义召回执行数
     */
    KG_SEMANTIC_FALLBACK("KG_SEMANTIC_FALLBACK", "语义召回失败退化关键词"),
    /**
     * 图谱检索异常返空，分母为图谱检索执行数，缓存命中不计
     */
    KG_RETRIEVE_ERROR("KG_RETRIEVE_ERROR", "图谱检索异常返空"),
    /**
     * MCP连接失败跳过，分母为启用态服务器连接尝试数
     */
    MCP_CONNECT_SKIP("MCP_CONNECT_SKIP", "MCP连接失败跳过"),
    /**
     * 图片描述回退OCR，分母为图片文档内容解析数
     */
    IMAGE_DESCRIBE_FALLBACK("IMAGE_DESCRIBE_FALLBACK", "图片描述回退OCR"),
    ;

    private final String value;
    private final String desc;

    DegradePointEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public String getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 按点位编码匹配枚举，未命中返回null
     * @param value 点位编码
     * @return 降级点位枚举
     */
    public static DegradePointEnum indexOf(String value) {
        for (DegradePointEnum item : values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return null;
    }
}
