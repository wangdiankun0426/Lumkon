package com.lumkon.form.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.form.query.FormVersionQuery;
import com.lumkon.common.bean.form.result.FormResult;
import com.lumkon.common.bean.form.result.FormVersionResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.form.FormDao;
import com.lumkon.dao.form.FormVersionDao;
import com.lumkon.form.service.IFormVersionService;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.CollectionUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/7/3 17:33
 */
@Service
public class FormVersionServiceImpl extends BaseService<FormVersionQuery, FormVersionResult> implements IFormVersionService {
    private final static Logger logger = LoggerFactory.getLogger(FormVersionServiceImpl.class);
    @Autowired
    private FormVersionDao formVersionDao;
    @Autowired
    private FormDao formDao;

    /**
     * 分页查询
     * @param query 查询参数
     * @return 列表
     */
    @Override
    public ResultData<PageResult<FormVersionResult>> pageFormVersionList(FormVersionQuery query) {
        ResultData<PageResult<FormVersionResult>> result = new ResultData<>();
        if (query == null || query.getFormId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        FormQuery formQuery = new FormQuery();
        Long formId = query.getFormId();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        PageResult<FormVersionResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表数据
     */
    @Override
    protected void supplyList(List<FormVersionResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return  数量
     */
    @Override
    protected int queryCount(FormVersionQuery query) {
        return formVersionDao.queryFormVersionCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<FormVersionResult> queryList(FormVersionQuery query) {
        return formVersionDao.queryFormVersionList(query);
    }
}
