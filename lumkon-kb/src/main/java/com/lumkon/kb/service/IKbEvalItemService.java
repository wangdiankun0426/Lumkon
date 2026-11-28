package com.lumkon.kb.service;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.vo.KbEvalItemBatchVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测题目服务接口
 */
public interface IKbEvalItemService {

    /**
     * 全量保存评测题目
     * @param batchVO 题目批量数据
     * @return 保存结果
     */
    ResultData<Void> saveEvalItems(KbEvalItemBatchVO batchVO);
}