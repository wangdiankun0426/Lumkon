package com.lumkon.web.rest.controller.form;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormFieldQuery;
import com.lumkon.common.bean.form.result.FormFieldResult;
import com.lumkon.form.service.IFormFieldService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025/11/1 23:46
 */
@RestController
@RequestMapping("form/field")
public class FormFieldController {

    @Autowired
    private IFormFieldService formFieldService;

    /**
     * 查询表单字段列表
     * @param query 查询参数
     * @return 表单字段列表
     */
    @RequiresPermi("form:field:query")
    @GetMapping("list")
    public ResultData<List<FormFieldResult>> queryFormFieldList(FormFieldQuery query) {
        return formFieldService.queryFormFieldList(query);
    }
}
