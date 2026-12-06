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
    UNKNOWN(1, "未知操作", ObjectTypeEnum.UNKNOWN),
    // 认证相关操作记录
    LOGIN_SUCCESS(2, "登录成功", AuditCategoryEnum.AUTH, ObjectTypeEnum.USER),
    LOGOUT(3, "退出登录", AuditCategoryEnum.AUTH, ObjectTypeEnum.USER),
    FORCE_LOGOUT(4, "强制退出会话", AuditCategoryEnum.AUTH, ObjectTypeEnum.USER),
    // 用户相关的操作记录
    USER_INSERT(10, "新增用户", ObjectTypeEnum.USER),
    USER_UPDATE(11, "修改用户", ObjectTypeEnum.USER),
    USER_DELETE(12, "删除用户", ObjectTypeEnum.USER),
    USER_UPDATE_PASSWORD(13, "修改密码", ObjectTypeEnum.USER),
    USER_DETAIL(14, "查询用户详情", ObjectTypeEnum.USER),
    // 部门相关的操作记录
    DEPT_INSERT(20, "新增部门", ObjectTypeEnum.DEPARTMENT),
    DEPT_UPDATE(21, "修改部门", ObjectTypeEnum.DEPARTMENT),
    DEPT_DELETE(22, "删除部门", ObjectTypeEnum.DEPARTMENT),
    // 角色相关的操作记录
    ROLE_INSERT(30, "新增角色", ObjectTypeEnum.ROLE),
    ROLE_UPDATE(31, "修改角色", ObjectTypeEnum.ROLE),
    ROLE_DELETE(32, "删除角色", ObjectTypeEnum.ROLE),
    ROLE_ADD_USER(33, "为角色添加用户", ObjectTypeEnum.ROLE),
    ROLE_DEL_USER(34, "为角色移除用户", ObjectTypeEnum.ROLE),
    // 租户相关的操作记录
    TENANT_INSERT(40, "新增租户", ObjectTypeEnum.TENANT),
    TENANT_UPDATE(41, "修改租户", ObjectTypeEnum.TENANT),
    TENANT_DELETE(42, "删除租户", ObjectTypeEnum.TENANT),
    TENANT_ADD_USER(43, "为租户添加用户", ObjectTypeEnum.TENANT),
    TENANT_DEL_USER(44, "为租户移除用户", ObjectTypeEnum.TENANT),
    TENANT_USER_UPDATE(45, "修改租户用户", ObjectTypeEnum.TENANT),
    // 消息相关的操作记录
    MESSAGE_INSERT(50, "发送消息", ObjectTypeEnum.UNKNOWN),
    MESSAGE_DELETE(51, "删除消息", ObjectTypeEnum.UNKNOWN),
    // 附件相关的操作记录
    ATTACHMENT_UPLOAD(60, "上传附件", ObjectTypeEnum.ATTACHMENT),
    ATTACHMENT_DOWNLOAD(61, "下载附件", ObjectTypeEnum.ATTACHMENT),
    ATTACHMENT_DETAIL(61, "查询附件详情", ObjectTypeEnum.ATTACHMENT),
    // 文档相关的操作记录
    DOCUMENT_INSERT(70, "新增文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_UPDATE(71, "修改文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_DELETE(72, "删除文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_DETAIL(73, "查询文档详情", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_ONLINE_EDIT(74, "在线编辑文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_EVENT_UPDATE(75, "修改文档事件", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_EVENT_DETAIL(76, "查询文档事件详情", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_CHUNK_EDIT(77, "编辑文档分块内容", ObjectTypeEnum.DOCUMENT),
    // 知识库相关的操作记录
    KNOWLEDGE_INSERT(80, "新增知识库", ObjectTypeEnum.KNOWLEDGE),
    KNOWLEDGE_UPDATE(81, "修改知识库", ObjectTypeEnum.KNOWLEDGE),
    KNOWLEDGE_DELETE(82, "删除知识库", ObjectTypeEnum.KNOWLEDGE),
    KNOWLEDGE_DETAIL(83, "查询知识库详情", ObjectTypeEnum.KNOWLEDGE),
    // MCP服务器相关的操作记录
    MCP_INSERT(90, "新增MCP服务器", ObjectTypeEnum.UNKNOWN),
    MCP_UPDATE(91, "修改MCP服务器", ObjectTypeEnum.UNKNOWN),
    MCP_DELETE(92, "删除MCP服务器", ObjectTypeEnum.UNKNOWN),
    MCP_DETAIL(93, "MCP服务器详情", ObjectTypeEnum.UNKNOWN),
    MCP_TEST(94, "MCP服务器测试", ObjectTypeEnum.UNKNOWN),
    MCP_KEY_INSERT(95, "申请MCP密钥", ObjectTypeEnum.UNKNOWN),
    MCP_KEY_DELETE(97, "删除MCP密钥", ObjectTypeEnum.UNKNOWN),
    // 知识图谱相关的操作记录
    KG_GRAPH_INSERT(100, "新增知识图谱", ObjectTypeEnum.KG_GRAPH),
    KG_GRAPH_UPDATE(101, "修改知识图谱", ObjectTypeEnum.KG_GRAPH),
    KG_GRAPH_DELETE(102, "删除知识图谱", ObjectTypeEnum.KG_GRAPH),
    KG_GRAPH_DETAIL(103, "查询知识图谱详情", ObjectTypeEnum.KG_GRAPH),
    KG_GRAPH_REBUILD(104, "重新抽取知识图谱", ObjectTypeEnum.KG_GRAPH),
    KG_COMMUNITY_GENERATE(194, "生成社区报告", ObjectTypeEnum.KG_GRAPH),
    // 图谱实体相关的操作记录
    KG_ENTITY_UPDATE(110, "修改图谱实体", ObjectTypeEnum.KG_GRAPH),
    KG_ENTITY_INSERT(111, "新增图谱实体", ObjectTypeEnum.KG_GRAPH),
    KG_ENTITY_DELETE(112, "删除图谱实体", ObjectTypeEnum.KG_GRAPH),
    KG_ENTITY_DETAIL(113, "查询图谱实体详情", ObjectTypeEnum.KG_GRAPH),
    KG_ENTITY_MERGE(114, "合并图谱实体", ObjectTypeEnum.KG_GRAPH),
    KG_ENTITY_RESOLVE(115, "消解图谱实体", ObjectTypeEnum.KG_GRAPH),
    // 图谱关系相关的操作记录
    KG_RELATION_INSERT(120, "新增图谱关系", ObjectTypeEnum.KG_GRAPH),
    KG_RELATION_UPDATE(121, "修改图谱关系", ObjectTypeEnum.KG_GRAPH),
    KG_RELATION_DELETE(122, "删除图谱关系", ObjectTypeEnum.KG_GRAPH),
    KG_RELATION_DETAIL(123, "查询图谱关系详情", ObjectTypeEnum.KG_GRAPH),
    // 工作流相关操作记录
    WORKFLOW_INSERT(130, "新增工作流", ObjectTypeEnum.WORKFLOW),
    WORKFLOW_UPDATE(131, "修改工作流", ObjectTypeEnum.WORKFLOW),
    WORKFLOW_DELETE(132, "删除工作流", ObjectTypeEnum.WORKFLOW),
    WORKFLOW_DETAIL(133, "查询工作流详情", ObjectTypeEnum.WORKFLOW),
    WORKFLOW_VERSION_SAVE(134, "保存工作流版本", ObjectTypeEnum.WORKFLOW),
    WORKFLOW_IMPORT(135, "导入工作流", ObjectTypeEnum.WORKFLOW),
    // 表单相关操作记录
    FORM_INSERT(140, "新增表单", ObjectTypeEnum.FORM),
    FORM_UPDATE(141, "修改表单", ObjectTypeEnum.FORM),
    FORM_DELETE(142, "删除表单", ObjectTypeEnum.FORM),
    FORM_DETAIL(143, "查询表单详情", ObjectTypeEnum.FORM),
    FORM_SAVE(144, "保存表单", ObjectTypeEnum.FORM),
    // 模型厂商相关操作
    PROVIDER_INSERT(150, "新增模型厂商", ObjectTypeEnum.MODEL),
    PROVIDER_UPDATE(151, "修改模型厂商", ObjectTypeEnum.MODEL),
    PROVIDER_DELETE(152, "删除模型厂商", ObjectTypeEnum.MODEL),
    PROVIDER_DETAIL(153, "查询模型厂商详情", ObjectTypeEnum.MODEL),
    // 模型相关操作
    MODEL_INSERT(160, "新增模型", ObjectTypeEnum.MODEL),
    MODEL_UPDATE(161, "修改模型", ObjectTypeEnum.MODEL),
    MODEL_DELETE(162, "删除模型", ObjectTypeEnum.MODEL),
    MODEL_DETAIL(163, "查询模型详情", ObjectTypeEnum.MODEL),
    // 智能体相关操作
    AGENT_INSERT(170, "新增智能体", ObjectTypeEnum.AGENT),
    AGENT_UPDATE(171, "修改智能体", ObjectTypeEnum.AGENT),
    AGENT_DELETE(172, "删除智能体", ObjectTypeEnum.AGENT),
    AGENT_DETAIL(173, "查询智能体详情", ObjectTypeEnum.AGENT),
    // 模型厂商密钥相关操作
    PROVIDER_KEY_INSERT(174, "新增模型厂商密钥", ObjectTypeEnum.MODEL),
    PROVIDER_KEY_UPDATE(175, "修改模型厂商密钥", ObjectTypeEnum.MODEL),
    PROVIDER_KEY_DELETE(176, "删除模型厂商密钥", ObjectTypeEnum.MODEL),
    // 技能相关操作
    SKILL_INSERT(180, "新增技能", ObjectTypeEnum.UNKNOWN),
    SKILL_UPDATE(181, "修改技能", ObjectTypeEnum.UNKNOWN),
    SKILL_DELETE(182, "删除技能", ObjectTypeEnum.UNKNOWN),
    SKILL_DETAIL(183, "查询技能详情", ObjectTypeEnum.UNKNOWN),
    // 租户配置相关操作记录
    TENANT_CONFIG_INSERT(184, "新增租户配置", ObjectTypeEnum.TENANT),
    TENANT_CONFIG_UPDATE(185, "修改租户配置", ObjectTypeEnum.TENANT),
    TENANT_CONFIG_DELETE(186, "删除租户配置", ObjectTypeEnum.TENANT),
    // 文档版本相关的操作记录
    DOCUMENT_VERSION_INSERT(190, "上传文档新版本", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_VERSION_ROLLBACK(191, "回滚文档版本", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_VERSION_DELETE(192, "删除文档历史版本", ObjectTypeEnum.DOCUMENT),
    // 文档分类相关的操作记录
    DOCUMENT_CATEGORY_INSERT(200, "新增文档分类", ObjectTypeEnum.DOCUMENT_CATEGORY),
    DOCUMENT_CATEGORY_UPDATE(201, "修改文档分类", ObjectTypeEnum.DOCUMENT_CATEGORY),
    DOCUMENT_CATEGORY_DELETE(202, "删除文档分类", ObjectTypeEnum.DOCUMENT_CATEGORY),
    // 文档关注相关的操作记录
    DOCUMENT_FOLLOW(210, "关注文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_UNFOLLOW(211, "取消关注文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_LOCAL_OFFICE_START(220, "本地 Office 编辑文档", ObjectTypeEnum.DOCUMENT),
    DOCUMENT_LOCAL_OFFICE_SAVE(221, "本地 Office 编辑保存", ObjectTypeEnum.DOCUMENT),
    ;

    private Integer value;

    private String desc;

    /**
     * 审计分类，认证动作归 AUTH，其余默认操作审计
     */
    private AuditCategoryEnum category;

    /**
     * 操作对象类型
     */
    private ObjectTypeEnum objectType;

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

    AuditEventEnum(Integer value, String desc, ObjectTypeEnum objectType) {
        this.value = value;
        this.desc = desc;
        this.category = AuditCategoryEnum.OPERATE;
        this.objectType = objectType;
    }

    AuditEventEnum(Integer value, String desc, AuditCategoryEnum category, ObjectTypeEnum objectType) {
        this.value = value;
        this.desc = desc;
        this.category = category;
        this.objectType = objectType;
    }

    /**
     * 取审计分类
     * @return 审计分类
     */
    public AuditCategoryEnum getCategory() {
        return category;
    }

    /**
     * 取操作对象类型
     * @return 操作对象类型
     */
    public ObjectTypeEnum getObjectType() {
        return objectType;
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
