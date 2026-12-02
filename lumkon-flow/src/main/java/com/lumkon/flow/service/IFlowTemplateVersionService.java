package com.lumkon.flow.service;

import com.lumkon.common.bean.flow.query.FlowTemplateVersionQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateVersionResult;
import com.lumkon.common.bean.flow.vo.FlowTemplateVersionVO;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025-11-01 13:34:43
 */
public interface IFlowTemplateVersionService {
    /**
     * 创建流程模板版本
     * @param templateVersionVO 创建流程模板版本参数
     * @return 创建结果
     */
    ResultData<Void> createTemplateVersion(FlowTemplateVersionVO templateVersionVO);

    /**
     * 查询流程模板版本详情
     * @param query 查询参数
     * @return 查询结果
     */
    ResultData<FlowTemplateVersionResult> queryTemplateVersionDetail(FlowTemplateVersionQuery query);

    /**
     * 分页查询流程模板版本
     * @param query 查询参数
     * @return 版本分页结果
     */
    ResultData<PageResult<FlowTemplateVersionResult>> pageTemplateVersionList(FlowTemplateVersionQuery query);

}
