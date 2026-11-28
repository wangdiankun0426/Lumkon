package com.lumkon.form.service;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormObjQuery;
import com.lumkon.common.bean.form.query.FormObjValueQuery;
import com.lumkon.common.bean.form.result.FormObjResult;
import com.lumkon.common.bean.form.result.FormObjValueResult;
import com.lumkon.common.bean.form.vo.FormObjValueVO;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/7/28 20:51
 */
public interface IFormObjValueService {

    /**
     * 创建表单对象值
     * @param valueVO 表单对象值
     * @return 创建结果
     */
    ResultData<Void> saveFormObjValues(FormObjValueVO valueVO);

    /**
     * 创建表单对象值并可选豁免复杂控件必填校验，仅限智能体触发的工作流内部调用，禁止绑定任何REST入参
     * @param valueVO 表单对象值
     * @param skipComplexRequired 是否豁免复杂控件必填校验
     * @return 创建结果
     */
    ResultData<Void> saveFormObjValues(FormObjValueVO valueVO, boolean skipComplexRequired);

    /**
     * 创建或更新表单对象值
     * @param valueVO 表单对象值
     * @return 保存结果
     */
    ResultData<Void> saveOrUpdateFormObjValues(FormObjValueVO valueVO);

    /**
     * 查询对象表单值列表
     * @param query 查询参数
     * @return 表单对象值列表
     */
    ResultData<List<FormObjValueResult>> queryFormObjValueList(FormObjValueQuery query);

    /**
     * 查询对象表单值
     * @param query
     * @return
     */
    ResultData<FormObjResult> queryFormObjDetail(FormObjQuery query);
}
