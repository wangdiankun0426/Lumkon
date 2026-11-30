package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.DocumentCategoryOwner;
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
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.kb.IDocumentEsSync;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TreeUtil;
import com.lumkon.config.aspectj.annotation.LogOperate;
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
    @Autowired
    private IDocumentEsSync documentEsSync;

    /**
     * 新增分类
     * @param vo 分类参数
     * @return 新增结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.DOCUMENT_CATEGORY_INSERT)
    public ResultData<Void> createCategory(DocumentCategoryVO vo) {
        ResultData<Void> result = new ResultData<>();
        if (vo == null || vo.getOwnerId() == null || StringUtil.isBlank(vo.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryOwner owner = this.queryOwner(vo.getOwnerId());
        if (owner == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long prtId = vo.getPrtId() == null ? 0L : vo.getPrtId();
        String parentCode = "";
        if (prtId != 0L) {
            DocumentCategoryResult parent = this.queryCategoryById(prtId);
            boolean sameOwner = parent != null && owner.getId().equals(parent.getOwnerId());
            if (!sameOwner) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST);
                return result;
            }
            parentCode = parent.getCode();
        }
        boolean nameExist = this.existSameName(owner.getId(), prtId, vo.getName(), null);
        if (nameExist) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NAME_EXIST);
            return result;
        }
        Integer orderNum = vo.getOrderNum() == null ? 99 : vo.getOrderNum();
        String code = parentCode + this.genCategoryCode(owner.getId(), prtId);
        Long id = this.doCreate(owner, prtId, code, vo.getName(), orderNum);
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
    @LogOperate(operateType = OperateTypeEnum.DOCUMENT_CATEGORY_UPDATE)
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
                boolean sameOwner = parent != null && category.getOwnerId().equals(parent.getOwnerId());
                if (!sameOwner) {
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
            newCode = parentCode + this.genCategoryCode(category.getOwnerId(), prtId);
        }
        String name = StringUtil.isBlank(vo.getName()) ? category.getName() : vo.getName();
        boolean nameExist = this.existSameName(category.getOwnerId(), prtId, name, category.getId());
        if (nameExist) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_NAME_EXIST);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        if (!newCode.equals(category.getCode())) {
            documentCategoryDao.replaceCodePrefix(category.getOwnerId(), category.getCode(), newCode, userId);
            documentDao.replaceCategoryCodePrefix(category.getOwnerId(), category.getCode(), newCode);
            try {
                documentEsSync.updateCategoryCodeByPrefix(category.getCode(), newCode);
            } catch (Exception e) {
                // ES分类码重编失败不阻断改名，数据库为准，重新索引后自愈
                logger.error("sync es category code fail, oldCode={}, newCode={}", category.getCode(), newCode, e);
            }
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
    @LogOperate(operateType = OperateTypeEnum.DOCUMENT_CATEGORY_DELETE)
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
        childQuery.setDeleteFlag(1);
        int childCount = documentCategoryDao.queryDocumentCategoryCount(childQuery);
        if (childCount > 0) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_CATEGORY_HAS_CHILD);
            return result;
        }
        int docCount = this.queryDocCountOfCategory(category.getOwnerId(), category.getId());
        if (docCount > 0) {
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
     * 查询归属对象下的分类树，节点携带层级码与文档数量
     * @param query 查询参数
     * @return 分类树列表
     */
    @Override
    public ResultData<List<DocumentCategoryTree>> queryCategoryTreeList(DocumentCategoryQuery query) {
        ResultData<List<DocumentCategoryTree>> result = new ResultData<>();
        if (query == null || query.getOwnerId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentCategoryOwner owner = this.queryOwner(query.getOwnerId());
        if (owner == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        query.setPage(false);
        query.setDeleteFlag(1);
        List<DocumentCategoryResult> rows = documentCategoryDao.queryDocumentCategoryList(query);
        List<DocumentCategoryTree> nodes = new ArrayList<>();
        for (DocumentCategoryResult row : rows) {
            DocumentCategoryTree node = new DocumentCategoryTree();
            node.setId(row.getId());
            node.setPrtId(row.getPrtId());
            node.setOwnerId(row.getOwnerId());
            node.setName(row.getName());
            node.setCode(row.getCode());
            node.setOrderNum(row.getOrderNum());
            nodes.add(node);
        }
        Map<Long, Integer> countMap = this.queryDocCountMap(query.getOwnerId());
        for (DocumentCategoryTree node : nodes) {
            Integer count = countMap.get(node.getId());
            node.setDocCount(count == null ? 0 : count);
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
        query.setDeleteFlag(1);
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
     * @param ownerId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类id，创建失败返回null
     */
    @Override
    public Long ensureCategory(Long ownerId, Long prtId, String name) {
        if (ownerId == null || prtId == null || StringUtil.isBlank(name)) {
            return null;
        }
        DocumentCategoryResult existing = this.queryCategoryByName(ownerId, prtId, name);
        if (existing != null) {
            return existing.getId();
        }
        DocumentCategoryOwner owner = this.queryOwner(ownerId);
        if (owner == null) {
            return null;
        }
        String parentCode = "";
        if (prtId != 0L) {
            DocumentCategoryResult parent = this.queryCategoryById(prtId);
            if (parent == null || !ownerId.equals(parent.getOwnerId())) {
                return null;
            }
            parentCode = parent.getCode();
        }
        String code = parentCode + this.genCategoryCode(ownerId, prtId);
        return this.doCreate(owner, prtId, code, name, 99);
    }

    /**
     * 查询归属对象指定父级下的同名有效分类
     * @param ownerId 归属对象id
     * @param prtId 父分类id，根传0
     * @param name 分类名称
     * @return 分类数据，不存在返回null
     */
    @Override
    public DocumentCategoryResult queryCategoryByName(Long ownerId, Long prtId, String name) {
        if (ownerId == null || prtId == null || StringUtil.isBlank(name)) {
            return null;
        }
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setOwnerId(ownerId);
        query.setPrtId(prtId);
        query.setNameExact(name);
        query.setDeleteFlag(1);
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
     * @param ownerId 归属对象id
     * @return 归属信息，不可见时返回null
     */
    private DocumentCategoryOwner queryOwner(Long ownerId) {
        ObjectTypeEnum objEnum = super.getObjEnum(ownerId);
        if (objEnum == ObjectTypeEnum.KNOWLEDGE) {
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setId(ownerId);
            KnowledgeResult knowledge = knowledgeDao.queryKnowledge(knowledgeQuery);
            if (knowledge == null || knowledge.getDeleteFlag() == null || knowledge.getDeleteFlag() != 1) {
                return null;
            }
            this.assertTenant(knowledge.getTenantId());
            return this.buildOwner(ownerId, knowledge.getTenantId(), objEnum);
        }
        if (objEnum == ObjectTypeEnum.KG_GRAPH) {
            KgGraphQuery graphQuery = new KgGraphQuery();
            graphQuery.setId(ownerId);
            KgGraphResult graph = kgGraphDao.queryKgGraph(graphQuery);
            if (graph == null || graph.getDeleteFlag() == null || graph.getDeleteFlag() != 1) {
                return null;
            }
            this.assertTenant(graph.getTenantId());
            return this.buildOwner(ownerId, graph.getTenantId(), objEnum);
        }
        return null;
    }

    /**
     * 构造归属对象信息
     * @param ownerId 归属对象id
     * @param tenantId 租户id
     * @param objEnum 对象类型
     * @return 归属信息
     */
    private DocumentCategoryOwner buildOwner(Long ownerId, Long tenantId, ObjectTypeEnum objEnum) {
        DocumentCategoryOwner owner = new DocumentCategoryOwner();
        owner.setId(ownerId);
        owner.setTenantId(tenantId);
        owner.setOwnerType(objEnum.getValue());
        return owner;
    }

    /**
     * 生成同父级下三位分段层级码，计数丢失时按现存最大码重置
     * @param ownerId 归属对象id
     * @param prtId 父分类id
     * @return 三位分段码
     */
    private String genCategoryCode(Long ownerId, Long prtId) {
        String key = ObjectCacheKey.DOCUMENT_CATEGORY_CODE + prtId;
        long id = redisService.incr(key, 1);
        String code = String.format("%03d", id);
        if ("001".equals(code)) {
            String maxCode = documentCategoryDao.queryDocumentCategoryMaxCode(ownerId, prtId);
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
     * @param ownerId 归属对象id
     * @param prtId 父分类id
     * @param name 分类名称
     * @param excludeId 排除的分类id
     * @return 是否存在
     */
    private boolean existSameName(Long ownerId, Long prtId, String name, Long excludeId) {
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setOwnerId(ownerId);
        query.setPrtId(prtId);
        query.setNameExact(name);
        query.setDeleteFlag(1);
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
     * @param owner 归属信息
     * @param prtId 父分类id
     * @param code 层级节点码
     * @param name 分类名称
     * @param orderNum 排序
     * @return 新分类id，失败返回null
     */
    private Long doCreate(DocumentCategoryOwner owner, Long prtId, String code, String name, Integer orderNum) {
        DocumentCategory entity = new DocumentCategory();
        entity.setId(super.genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY));
        entity.setOwnerId(owner.getId());
        entity.setOwnerType(owner.getOwnerType());
        entity.setName(name);
        entity.setCode(code);
        entity.setPrtId(prtId);
        entity.setOrderNum(orderNum);
        entity.setTenantId(owner.getTenantId());
        int count = documentCategoryDao.insertDB(entity);
        if (count < 1) {
            return null;
        }
        return entity.getId();
    }

    /**
     * 统计指定分类下的有效文档数量
     * @param ownerId 归属对象id
     * @param categoryId 分类id
     * @return 文档数量
     */
    private int queryDocCountOfCategory(Long ownerId, Long categoryId) {
        Map<Long, Integer> countMap = this.queryDocCountMap(ownerId);
        Integer count = countMap.get(categoryId);
        return count == null ? 0 : count;
    }

    /**
     * 按归属对象统计各分类文档数量
     * @param ownerId 归属对象id
     * @return 分类id到数量的映射
     */
    private Map<Long, Integer> queryDocCountMap(Long ownerId) {
        Map<Long, Integer> countMap = new HashMap<>();
        List<DocumentCountResult> counts = documentDao.queryDocumentCountGroupByCategory(ownerId);
        for (DocumentCountResult item : counts) {
            if (item.getCategoryId() == null) {
                continue;
            }
            countMap.put(item.getCategoryId(), item.getDocumentCount());
        }
        return countMap;
    }
}
