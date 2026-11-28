package com.lumkon.web.rest.controller.form;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormVersionQuery;
import com.lumkon.common.bean.form.result.FormVersionResult;
import com.lumkon.form.service.IFormVersionService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/7/3 17:28
 */
@RestController
@RequestMapping("form/version")
public class FormVersionController {
    @Autowired
    private IFormVersionService formVersionService;

    /**
     * 分页查询列表
     * @param query 查询参数
     * @return 结果
     */
    @RequiresPermi("form:version:query")
    @GetMapping("pageList")
    public ResultData<PageResult<FormVersionResult>> pageFormVersionList(FormVersionQuery query) {
        return formVersionService.pageFormVersionList(query);
    }
}
