package com.lumkon.common.enums;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/4/3 17:07
 */
public enum AuditEventEnum {
    // 其他操作记录
    UNKNOWN(1, "未知操作"),
    // 认证相关操作记录
    LOGIN_SUCCESS(2, "登录成功", AuditCategoryEnum.AUTH),
    LOGOUT(3, "退出登录", AuditCategoryEnum.AUTH),
    FORCE_LOGOUT(4, "强制退出会话", AuditCategoryEnum.AUTH),
    // 用户相关的操作记录
    USER_INSERT(10, "新增用户"),
    USER_UPDATE(11, "修改用户"),
    USER_DELETE(12, "删除用户"),
    USER_UPDATE_PASSWORD(13, "修改密码"),
    USER_DETAIL(14, "查询用户详情"),
    // 部门相关的操作记录
    DEPT_INSERT(20, "新增部门"),
    DEPT_UPDATE(21, "修改部门"),
    DEPT_DELETE(22, "删除部门"),
    // 角色相关的操作记录
    ROLE_INSERT(30, "新增角色"),
    ROLE_UPDATE(31, "修改角色"),
    ROLE_DELETE(32, "删除角色"),
    ROLE_ADD_USER(33, "为角色添加用户"),
    ROLE_DEL_USER(34, "为角色移除用户"),
    // 租户相关的操作记录
    TENANT_INSERT(40, "新增租户"),
    TENANT_UPDATE(41, "修改租户"),
    TENANT_DELETE(42, "删除租户"),
    TENANT_ADD_USER(43, "为租户添加用户"),
    TENANT_DEL_USER(44, "为租户移除用户"),
    TENANT_USER_UPDATE(45, "修改租户用户"),
    // 消息相关的操作记录
    MESSAGE_INSERT(50, "发送消息"),
    MESSAGE_DELETE(51, "删除消息"),
    // 附件相关的操作记录
    ATTACHMENT_UPLOAD(60, "上传附件"),
    ATTACHMENT_DOWNLOAD(61, "下载附件"),
    ATTACHMENT_DETAIL(61, "查询附件详情"),
    // 文档相关的操作记录
    DOCUMENT_INSERT(70, "新增文档"),
    DOCUMENT_UPDATE(71, "修改文档"),
    DOCUMENT_DELETE(72, "删除文档"),
    DOCUMENT_DETAIL(73, "查询文档详情"),
    DOCUMENT_ONLINE_EDIT(74, "在线编辑文档"),
    DOCUMENT_EVENT_UPDATE(75, "修改文档事件"),
    DOCUMENT_EVENT_DETAIL(76, "查询文档事件详情"),
    DOCUMENT_CHUNK_EDIT(77, "编辑文档分块内容"),
    // 知识库相关的操作记录
    KNOWLEDGE_INSERT(80, "新增知识库"),
    KNOWLEDGE_UPDATE(81, "修改知识库"),
    KNOWLEDGE_DELETE(82, "删除知识库"),
    KNOWLEDGE_DETAIL(83, "查询知识库详情"),
    // MCP服务器相关的操作记录
    MCP_INSERT(90, "新增MCP服务器"),
    MCP_UPDATE(91, "修改MCP服务器"),
    MCP_DELETE(92, "删除MCP服务器"),
    MCP_DETAIL(93, "MCP服务器详情"),
    MCP_TEST(94, "MCP服务器测试"),
    MCP_KEY_INSERT(95, "申请MCP密钥"),
    MCP_KEY_DELETE(97, "删除MCP密钥"),
    // 知识图谱相关的操作记录
    KG_GRAPH_INSERT(100, "新增知识图谱"),
    KG_GRAPH_UPDATE(101, "修改知识图谱"),
    KG_GRAPH_DELETE(102, "删除知识图谱"),
    KG_GRAPH_DETAIL(103, "查询知识图谱详情"),
    KG_GRAPH_REBUILD(104, "重新抽取知识图谱"),
    // 图谱实体相关的操作记录
    KG_ENTITY_UPDATE(110, "修改图谱实体"),
    KG_ENTITY_INSERT(111, "新增图谱实体"),
    KG_ENTITY_DELETE(112, "删除图谱实体"),
    KG_ENTITY_DETAIL(113, "查询图谱实体详情"),
    KG_ENTITY_MERGE(114, "合并图谱实体"),
    KG_ENTITY_RESOLVE(115, "消解图谱实体"),
    // 图谱关系相关的操作记录
    KG_RELATION_INSERT(120, "新增图谱关系"),
    KG_RELATION_UPDATE(121, "修改图谱关系"),
    KG_RELATION_DELETE(122, "删除图谱关系"),
    KG_RELATION_DETAIL(123, "查询图谱关系详情"),
    // 工作流相关操作记录
    WORKFLOW_INSERT(130, "新增工作流"),
    WORKFLOW_UPDATE(131, "修改工作流"),
    WORKFLOW_DELETE(132, "删除工作流"),
    WORKFLOW_DETAIL(133, "查询工作流详情"),
    WORKFLOW_VERSION_SAVE(134, "保存工作流版本"),
    WORKFLOW_IMPORT(135, "导入工作流"),
    // 表单相关操作记录
    FORM_INSERT(140, "新增表单"),
    FORM_UPDATE(141, "修改表单"),
    FORM_DELETE(142, "删除表单"),
    FORM_DETAIL(143, "查询表单详情"),
    FORM_SAVE(144, "保存表单"),
    // 模型厂商相关操作
    PROVIDER_INSERT(150, "新增模型厂商"),
    PROVIDER_UPDATE(151, "修改模型厂商"),
    PROVIDER_DELETE(152, "删除模型厂商"),
    PROVIDER_DETAIL(153, "查询模型厂商详情"),
    // 模型相关操作
    MODEL_INSERT(160, "新增模型"),
    MODEL_UPDATE(161, "修改模型"),
    MODEL_DELETE(162, "删除模型"),
    MODEL_DETAIL(163, "查询模型详情"),
    // 智能体相关操作
    AGENT_INSERT(170, "新增智能体"),
    AGENT_UPDATE(171, "修改智能体"),
    AGENT_DELETE(172, "删除智能体"),
    AGENT_DETAIL(173, "查询智能体详情"),
    // 模型厂商密钥相关操作
    PROVIDER_KEY_INSERT(174, "新增模型厂商密钥"),
    PROVIDER_KEY_UPDATE(175, "修改模型厂商密钥"),
    PROVIDER_KEY_DELETE(176, "删除模型厂商密钥"),
    // 技能相关操作
    SKILL_INSERT(180, "新增技能"),
    SKILL_UPDATE(181, "修改技能"),
    SKILL_DELETE(182, "删除技能"),
    SKILL_DETAIL(183, "查询技能详情"),
    // 租户配置相关操作记录
    TENANT_CONFIG_INSERT(184, "新增租户配置"),
    TENANT_CONFIG_UPDATE(185, "修改租户配置"),
    TENANT_CONFIG_DELETE(186, "删除租户配置"),
    // 文档版本相关的操作记录
    DOCUMENT_VERSION_INSERT(190, "上传文档新版本"),
    DOCUMENT_VERSION_ROLLBACK(191, "回滚文档版本"),
    DOCUMENT_VERSION_DELETE(192, "删除文档历史版本"),
    // 图谱社区相关的操作记录
    KG_COMMUNITY_GENERATE(194, "生成社区报告"),
    // 文档分类相关的操作记录
    DOCUMENT_CATEGORY_INSERT(200, "新增文档分类"),
    DOCUMENT_CATEGORY_UPDATE(201, "修改文档分类"),
    DOCUMENT_CATEGORY_DELETE(202, "删除文档分类"),
    ;

    private Integer value;

    private String desc;

    /**
     * 审计分类，认证动作归 AUTH，其余默认操作审计
     */
    private AuditCategoryEnum category;

    public Integer getValue() {
        return value;
    }

    public void setValue(Integer value) {
        this.value = value;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    AuditEventEnum(Integer value, String desc) {
        this.value = value;
        this.desc = desc;
        this.category = AuditCategoryEnum.OPERATE;
    }

    AuditEventEnum(Integer value, String desc, AuditCategoryEnum category) {
        this.value = value;
        this.desc = desc;
        this.category = category;
    }

    /**
     * 取审计分类
     * @return 审计分类
     */
    public AuditCategoryEnum getCategory() {
        return category;
    }

    public static AuditEventEnum indexOf(Integer value){
        for(AuditEventEnum item:values()){
            if(item.getValue().equals(value)){
                return item;
            }
        }
        return UNKNOWN;
    }
}
