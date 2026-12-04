package com.lumkon.common.bean.dms.result;

import com.lumkon.common.utils.MapUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-04 18:00:00
 * 文档索引记录，公共字段按属性读写，索引特有字段通过Map存放
 */
public class DocumentIndex extends HashMap<String, Object> {
    private static final long serialVersionUID = 1L;

    public DocumentIndex() {
    }

    public DocumentIndex(Map<String, Object> source) {
        if (source != null) {
            this.putAll(source);
        }
    }

    public Long getId() {
        return MapUtil.getLongVal(this, "id", null);
    }

    public void setId(Long id) {
        this.put("id", id);
    }

    public Long getBaseId() {
        return MapUtil.getLongVal(this, "baseId", null);
    }

    public void setBaseId(Long baseId) {
        this.put("baseId", baseId);
    }

    public Integer getBaseType() {
        return MapUtil.getIntegerVal(this, "baseType", null);
    }

    public void setBaseType(Integer baseType) {
        this.put("baseType", baseType);
    }

    public String getName() {
        return MapUtil.getStringVal(this, "name");
    }

    public void setName(String name) {
        this.put("name", name);
    }

    public String getExt() {
        return MapUtil.getStringVal(this, "ext");
    }

    public void setExt(String ext) {
        this.put("ext", ext);
    }

    public Long getOwnerId() {
        return MapUtil.getLongVal(this, "ownerId", null);
    }

    public void setOwnerId(Long ownerId) {
        this.put("ownerId", ownerId);
    }

    public Long getSize() {
        return MapUtil.getLongVal(this, "size", null);
    }

    public void setSize(Long size) {
        this.put("size", size);
    }

    public String getSizeStr() {
        return MapUtil.getStringVal(this, "sizeStr");
    }

    public void setSizeStr(String sizeStr) {
        this.put("sizeStr", sizeStr);
    }

    public String getContent() {
        return MapUtil.getStringVal(this, "content");
    }

    public void setContent(String content) {
        this.put("content", content);
    }

    public Long getTenantId() {
        return MapUtil.getLongVal(this, "tenantId", null);
    }

    public void setTenantId(Long tenantId) {
        this.put("tenantId", tenantId);
    }

    public Long getDeptId() {
        return MapUtil.getLongVal(this, "deptId", null);
    }

    public void setDeptId(Long deptId) {
        this.put("deptId", deptId);
    }

    public Long getCreatedBy() {
        return MapUtil.getLongVal(this, "createdBy", null);
    }

    public void setCreatedBy(Long createdBy) {
        this.put("createdBy", createdBy);
    }

    public Long getCreatedDt() {
        return MapUtil.getLongVal(this, "createdDt", null);
    }

    public void setCreatedDt(Long createdDt) {
        this.put("createdDt", createdDt);
    }

    public Long getUpdatedBy() {
        return MapUtil.getLongVal(this, "updatedBy", null);
    }

    public void setUpdatedBy(Long updatedBy) {
        this.put("updatedBy", updatedBy);
    }

    public Long getUpdatedDt() {
        return MapUtil.getLongVal(this, "updatedDt", null);
    }

    public void setUpdatedDt(Long updatedDt) {
        this.put("updatedDt", updatedDt);
    }
}