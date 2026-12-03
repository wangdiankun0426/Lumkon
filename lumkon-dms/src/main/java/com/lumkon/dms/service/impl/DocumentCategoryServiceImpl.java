package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.DocumentCategoryBase;
import com.lumkon.common.bean.dms.entity.DocumentCategory;
import com.lumkon.common.bean.dms.query.DocumentCategoryQuery;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
import com.lumkon.common.bean.dms.result.DocumentCountResult;
import com.lumkon.common.bean.dms.tree.DocumentCategoryTree;
import com.lumkon.common.bean.dms.vo.DocumentCategoryVO;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TreeUtil;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.dms.DocumentCategoryDao;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dms.service.IDocumentCategoryService;
import com.lumkon.manage.BaseService;
import org.apache.commons.lang3.math.NumberUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 18:30:00
 * 文档分类服务实现，树形组织、层级节点码与子树展开
 */
@Service
@LogPrint
public class DocumentCategoryServiceImpl extends BaseService<DocumentCategoryQuery, DocumentCategoryResult> implements IDocumentCategoryService {
    private final static Logger logger = LoggerFactory.getLogger(DocumentCategoryServiceImpl.class);
    @Autowired
    private DocumentCategoryDao documentCategoryDao;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private KgGraphDao kgGraphDao;
    @Autowired
    private RedisService redisService;

    /**
     * 新增分类
     * @param vo 分类参数
     * @return 新增结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_CATEGORY_INSERT)
    public ResultData<Void> createCategory(DocumentCategoryVO vo) {
        ResultData<Void> result = new ResultData<>();
        if (vo == null || vo.getBaseId() == null || StringUtil.isBlank(vo.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryBase base = this.queryBase(vo.getBaseId());
        if (base == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long prtId = vo.getPrtId() == null ? 0L : vo.getPrtId();
        String parentCode = "";
        if (prtId != 0L) {
            DocumentCategoryResult parent = this.queryCategoryById(prtId);
            boolean sameBase = parent != null && base.getBaseId().equals(parent.getBaseId());
            if (!sameBase) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
                return result;
            }
            parentCode = parent.getCode();
        }
        boolean nameExist = this.existSameName(base.getBaseId(), prtId, vo.getName(), null);
        if (nameExist) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NAME_EXIST);
            return result;
        }
        Integer orderNum = vo.getOrderNum() == null ? 99 : vo.getOrderNum();
        String code = parentCode + this.genCategoryCode(base.getBaseId(), prtId);
        Long id = this.doCreate(base, prtId, code, vo.getName(), orderNum);
        if (id == null) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        result.setObjId(id);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改分类，支持改名、排序与调整父级，换父级时按码前缀重编自身与后代及文档冗余码
     * @param vo 分类参数
     * @return 修改结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_CATEGORY_UPDATE)
    public ResultData<Void> updateCategory(DocumentCategoryVO vo) {
        ResultData<Void> result = new ResultData<>();
        if (vo == null || vo.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryResult category = this.queryCategoryById(vo.getId());
        if (category == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
            return result;
        }
        this.assertTenant(category.getTenantId());
        Long prtId = vo.getPrtId() == null ? category.getPrtId() : vo.getPrtId();
        String newCode = category.getCode();
        if (!prtId.equals(category.getPrtId())) {
            String parentCode = "";
            if (prtId != 0L) {
                DocumentCategoryResult parent = this.queryCategoryById(prtId);
                boolean sameBase = parent != null && category.getBaseId().equals(parent.getBaseId());
                if (!sameBase) {
                    result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
                    return result;
                }
                // 新父级码以自身码开头即为移入自身子树
                if (parent.getCode() != null && parent.getCode().startsWith(category.getCode())) {
                    result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                    return result;
                }
                parentCode = parent.getCode();
            }
            newCode = parentCode + this.genCategoryCode(category.getBaseId(), prtId);
        }
        String name = StringUtil.isBlank(vo.getName()) ? category.getName() : vo.getName();
        boolean nameExist = this.existSameName(category.getBaseId(), prtId, name, category.getId());
        if (nameExist) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NAME_EXIST);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (!newCode.equals(category.getCode())) {
            documentCategoryDao.replaceCodePrefix(category.getBaseId(), category.getCode(), newCode, userId);
            documentDao.replaceCategoryCodePrefix(category.getBaseId(), category.getCode(), newCode);
        }
        DocumentCategory entity = new DocumentCategory();
        entity.setId(category.getId());
        entity.setName(name);
        entity.setPrtId(prtId);
        entity.setOrderNum(vo.getOrderNum());
        int count = documentCategoryDao.updateDBById(entity);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setObjId(category.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除分类，存在子分类或文档时禁止删除
     * @param vo 分类参数
     * @return 删除结果
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_CATEGORY_DELETE)
    public ResultData<Void> deleteCategory(DocumentCategoryVO vo) {
        ResultData<Void> result = new ResultData<>();
        if (vo == null || vo.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryResult category = this.queryCategoryById(vo.getId());
        if (category == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
            return result;
        }
        this.assertTenant(category.getTenantId());
        DocumentCategoryQuery childQuery = new DocumentCategoryQuery();
        childQuery.setPrtId(category.getId());
        childQuery.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        int childCount = documentCategoryDao.queryDocumentCategoryCount(childQuery);
        if (childCount > 0) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_HAS_CHILD);
            return result;
        }
        int documentCount = this.queryDocumentCountOfCategory(category.getBaseId(), category.getId());
        if (documentCount > 0) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_HAS_DOCUMENT);
            return result;
        }
        DocumentCategory entity = new DocumentCategory();
        entity.setId(category.getId());
        int count = documentCategoryDao.deleteDBById(entity);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(category.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询归属对象下的分类树，节点携带层级码
     * @param query 查询参数
     * @return 分类树列表
     */
    @Override
    @DataScope
    public ResultData<List<DocumentCategoryTree>> queryCategoryTreeList(DocumentCategoryQuery query) {
        ResultData<List<DocumentCategoryTree>> result = new ResultData<>();
        if (query == null || query.getBaseId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryBase base = this.queryBase(query.getBaseId());
        if (base == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 仅共享库按角色数据权限过滤分类，知识库与图谱保持原有可见范围
        if (!ObjectTypeEnum.TENANT.getValue().equals(base.getBaseType())) {
            query.setDataScopeSQL("");
        }
        query.setPage(false);
        query.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        List<DocumentCategoryResult> rows = documentCategoryDao.queryDocumentCategoryList(query);
        List<DocumentCategoryTree> nodes = new ArrayList<>();
        for (DocumentCategoryResult row : rows) {
            DocumentCategoryTree node = new DocumentCategoryTree();
            node.setId(row.getId());
            node.setPrtId(row.getPrtId());
            node.setBaseId(row.getBaseId());
            node.setName(row.getName());
            node.setCode(row.getCode());
            node.setOrderNum(row.getOrderNum());
            nodes.add(node);
        }
        TreeUtil<DocumentCategoryTree> treeUtil = new TreeUtil<>();
        List<DocumentCategoryTree> treeList = treeUtil.convertTreeList(nodes);
        result.setData(treeList);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 批量查询分类名称映射
     * @param categoryIds 分类id列表
     * @return id到名称的映射
     */
    @Override
    public Map<Long, String> getCategoryNameMap(List<Long> categoryIds) {
        Map<Long, String> nameMap = new HashMap<>();
        if (CollectionUtil.isEmpty(categoryIds)) {
            return nameMap;
        }
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setIds(new ArrayList<>(categoryIds));
        query.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        query.setPage(false);
        List<DocumentCategoryResult> rows = documentCategoryDao.queryDocumentCategoryList(query);
        for (DocumentCategoryResult row : rows) {
            nameMap.put(row.getId(), row.getName());
        }
        return nameMap;
    }

    /**
     * 按id查询有效分类，不存在或已删除返回null
     * @param id 分类id
     * @return 分类数据
     */
    @Override
    public DocumentCategoryResult queryCategoryById(Long id) {
        if (id == null) {
            return null;
        }
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setId(id);
        DocumentCategoryResult category = documentCategoryDao.queryDocumentCategory(query);
        if (category == null || category.getDeleteFlag() == null || category.getDeleteFlag() != 1) {
            return null;
        }
        return category;
    }

    /**
     * 确保归属对象下指定父级存在同名分类，存在则复用，否则新建
     * @param baseId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类id，创建失败返回null
     */
    @Override
    public Long ensureCategory(Long baseId, Long prtId, String name) {
        if (baseId == null || prtId == null || StringUtil.isBlank(name)) {
            return null;
        }
        DocumentCategoryResult existing = this.queryCategoryByName(baseId, prtId, name);
        if (existing != null) {
            return existing.getId();
        }
        DocumentCategoryBase base = this.queryBase(baseId);
        if (base == null) {
            return null;
        }
        String parentCode = "";
        if (prtId != 0L) {
            DocumentCategoryResult parent = this.queryCategoryById(prtId);
            if (parent == null || !baseId.equals(parent.getBaseId())) {
                return null;
            }
            parentCode = parent.getCode();
        }
        String code = parentCode + this.genCategoryCode(baseId, prtId);
        return this.doCreate(base, prtId, code, name, 99);
    }

    /**
     * 查询归属对象指定父级下的同名有效分类
     * @param baseId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类数据，不存在返回null
     */
    @Override
    public DocumentCategoryResult queryCategoryByName(Long baseId, Long prtId, String name) {
        if (baseId == null || prtId == null || StringUtil.isBlank(name)) {
            return null;
        }
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setBaseId(baseId);
        query.setPrtId(prtId);
        query.setNameExact(name);
        query.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        query.setPage(false);
        List<DocumentCategoryResult> rows = documentCategoryDao.queryDocumentCategoryList(query);
        if (CollectionUtil.isEmpty(rows)) {
            return null;
        }
        return rows.get(0);
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(DocumentCategoryQuery query) {
        return documentCategoryDao.queryDocumentCategoryCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表数据
     */
    @Override
    protected List<DocumentCategoryResult> queryList(DocumentCategoryQuery query) {
        return documentCategoryDao.queryDocumentCategoryList(query);
    }

    /**
     * 查询最大id
     * @return 最大id
     */
    @Override
    protected Long queryMaxId() {
        return documentCategoryDao.queryDocumentCategoryMaxId();
    }

    /**
     * 校验归属对象存在并属于当前租户，返回其租户与类型信息
     * @param baseId 归属对象id
     * @return 归属信息，不可见时返回null
     */
    private DocumentCategoryBase queryBase(Long baseId) {
        ObjectTypeEnum objEnum = super.getObjEnum(baseId);
        if (objEnum == ObjectTypeEnum.USER) {
            Long tenantId = SessionHolder.getCurrentTenantId();
            if (tenantId == null) {
                return null;
            }
            return this.buildBase(baseId, tenantId, objEnum);
        }
        if (objEnum == ObjectTypeEnum.TENANT) {
            Long tenantId = SessionHolder.getCurrentTenantId();
            if (tenantId == null || !tenantId.equals(baseId)) {
                return null;
            }
            return this.buildBase(baseId, tenantId, objEnum);
        }
        if (objEnum == ObjectTypeEnum.KNOWLEDGE) {
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setId(baseId);
            KnowledgeResult knowledge = knowledgeDao.queryKnowledge(knowledgeQuery);
            if (knowledge == null || knowledge.getDeleteFlag() == null || knowledge.getDeleteFlag() != 1) {
                return null;
            }
            this.assertTenant(knowledge.getTenantId());
            return this.buildBase(baseId, knowledge.getTenantId(), objEnum);
        }
        if (objEnum == ObjectTypeEnum.KG_GRAPH) {
            KgGraphQuery graphQuery = new KgGraphQuery();
            graphQuery.setId(baseId);
            KgGraphResult graph = kgGraphDao.queryKgGraph(graphQuery);
            if (graph == null || graph.getDeleteFlag() == null || graph.getDeleteFlag() != 1) {
                return null;
            }
            this.assertTenant(graph.getTenantId());
            return this.buildBase(baseId, graph.getTenantId(), objEnum);
        }
        return null;
    }

    /**
     * 构造归属对象信息
     * @param baseId 归属对象id
     * @param tenantId 租户id
     * @param objEnum 对象类型
     * @return 归属信息
     */
    private DocumentCategoryBase buildBase(Long baseId, Long tenantId, ObjectTypeEnum objEnum) {
        DocumentCategoryBase base = new DocumentCategoryBase();
        base.setBaseId(baseId);
        base.setTenantId(tenantId);
        base.setBaseType(objEnum.getValue());
        return base;
    }

    /**
     * 生成同父级下三位分段层级码，计数丢失时按现存最大码重置
     * @param baseId 归属对象id
     * @param prtId 父分类id
     * @return 三位分段码
     */
    private String genCategoryCode(Long baseId, Long prtId) {
        String key = ObjectCacheKey.DOCUMENT_CATEGORY_CODE + prtId;
        long id = redisService.incr(key, 1);
        String code = String.format("%03d", id);
        if ("001".equals(code)) {
            String maxCode = documentCategoryDao.queryDocumentCategoryMaxCode(baseId, prtId);
            if (StringUtil.isNotBlank(maxCode) && maxCode.length() >= 3) {
                String lastSeg = maxCode.substring(maxCode.length() - 3);
                this.resetCategoryCodeCounter(prtId, lastSeg);
                id = redisService.incr(key, 1);
                code = String.format("%03d", id);
            }
        }
        // code按3位分段解析，计数超过999会破坏分段结构
        if (id > 999) {
            throw new BaseException(ErrorCodeEnum.DOCUMENT_CATEGORY_CODE_EXHAUSTED);
        }
        return code;
    }

    /**
     * 按现存最大分段重置redis计数
     * @param prtId 父分类id
     * @param seg 三位分段码
     */
    private void resetCategoryCodeCounter(Long prtId, String seg) {
        if (!NumberUtils.isDigits(seg)) {
            return;
        }
        int counter = Integer.parseInt(seg);
        redisService.setObj(ObjectCacheKey.DOCUMENT_CATEGORY_CODE + prtId, counter);
    }

    /**
     * 判断同归属同父级下是否已有同名分类，excludeId 非空时排除自身
     * @param baseId 归属对象id
     * @param prtId 父分类id
     * @param name 分类名称
     * @param excludeId 排除的分类id
     * @return 是否存在
     */
    private boolean existSameName(Long baseId, Long prtId, String name, Long excludeId) {
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setBaseId(baseId);
        query.setPrtId(prtId);
        query.setNameExact(name);
        query.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        query.setPage(false);
        List<DocumentCategoryResult> rows = documentCategoryDao.queryDocumentCategoryList(query);
        for (DocumentCategoryResult row : rows) {
            if (excludeId == null || !excludeId.equals(row.getId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 创建分类记录
     * @param base 归属信息
     * @param prtId 父分类id
     * @param code 层级节点码
     * @param name 分类名称
     * @param orderNum 排序
     * @return 新分类id，失败返回null
     */
    private Long doCreate(DocumentCategoryBase base, Long prtId, String code, String name, Integer orderNum) {
        DocumentCategory entity = new DocumentCategory();
        entity.setId(super.genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY));
        entity.setBaseId(base.getBaseId());
        entity.setBaseType(base.getBaseType());
        entity.setName(name);
        entity.setCode(code);
        entity.setPrtId(prtId);
        entity.setOrderNum(orderNum);
        // 租户取归属对象而非当前会话，zip导入跨归属对象建档时会话租户可能与目标库不一致
        entity.setTenantId(base.getTenantId());
        int count = documentCategoryDao.insertDB(entity);
        if (count < 1) {
            return null;
        }
        return entity.getId();
    }

    /**
     * 统计指定分类下的有效文档数量
     * @param baseId 归属对象id
     * @param categoryId 分类id
     * @return 文档数量
     */
    private int queryDocumentCountOfCategory(Long baseId, Long categoryId) {
        Map<Long, Integer> countMap = this.queryDocCountMap(baseId);
        Integer count = countMap.get(categoryId);
        return count == null ? 0 : count;
    }

    /**
     * 按归属对象统计各分类文档数量
     * @param baseId 归属对象id
     * @return 分类id到数量的映射
     */
    private Map<Long, Integer> queryDocCountMap(Long baseId) {
        Map<Long, Integer> countMap = new HashMap<>();
        List<DocumentCountResult> counts = documentDao.queryDocumentCountGroupByCategory(baseId);
        for (DocumentCountResult item : counts) {
            if (item.getCategoryId() == null) {
                continue;
            }
            countMap.put(item.getCategoryId(), item.getDocumentCount());
        }
        return countMap;
    }
}
