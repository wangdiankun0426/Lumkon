package com.lumkon.flow.service;

import com.lumkon.common.bean.flow.query.FlowTemplateQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
import com.lumkon.common.bean.flow.vo.FlowTemplateFavoriteVO;
import com.lumkon.common.bean.flow.vo.FlowTemplateVO;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025-10-29 20:57:44
 */
public interface IFlowTemplateService {
    /**
     * 创建流程模板
     * @param templateVO 流程模板创建参数
     * @return 创建结果
     */
    ResultData<Void> createTemplate(FlowTemplateVO templateVO);

    /**
     * 修改流程模板
     * @param templateVO 模板修改参数
     * @return 修改结果
     */
    ResultData<Void> updateTemplate(FlowTemplateVO templateVO);

    /**
     * 删除流程模板
     * @param templateVO 模板删除参数
     * @return 删除结果
     */
    ResultData<Void> deleteTemplate(FlowTemplateVO templateVO);

    /**
     * 分页查询流程模板
     * @param query 查询参数
     * @return 查询结果
     */
    ResultData<PageResult<FlowTemplateResult>> pageTemplateList(FlowTemplateQuery query);

    /**
     * 查询流程模板详情
     * @param query 查询参数
     * @return 查询结果
     */
    ResultData<FlowTemplateResult> queryTemplateDetail(FlowTemplateQuery query);

    /**
     * 显示流程模板详情
     * @param query 显示参数
     * @return 显示结果
     */
    ResultData<FlowTemplateResult> showTemplateDetail(FlowTemplateQuery query);

    /**
     * 收藏流程模板
     * @param favoriteVO 收藏参数
     * @return 收藏结果
     */
    ResultData<Void> favoriteTemplate(FlowTemplateFavoriteVO favoriteVO);

    /**
     * 取消收藏流程模板
     * @param favoriteVO 收藏参数
     * @return 取消结果
     */
    ResultData<Void> unfavoriteTemplate(FlowTemplateFavoriteVO favoriteVO);

    /**
     * 查询当前用户收藏的模板列表
     * @return 模板列表
     */
    ResultData<List<FlowTemplateResult>> queryFavoriteTemplateList();
}
