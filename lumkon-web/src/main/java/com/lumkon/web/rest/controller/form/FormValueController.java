package com.lumkon.web.rest.controller.form;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormObjQuery;
import com.lumkon.common.bean.form.result.FormObjResult;
import com.lumkon.common.bean.form.vo.FormObjValueVO;
import com.lumkon.form.service.IFormObjValueService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/7/15 21:11
 */
@RestController
@RequestMapping("form/value")
public class FormValueController {
    @Autowired
    private IFormObjValueService formObjValueService;

    /**
     * 保存表单数据
     * @param valueVO 表单数据
     * @return 保存结果
     */
    @RequiresPermi("form:value:save")
    @PostMapping("save")
    public ResultData<Void> saveFormObjValues(@RequestBody FormObjValueVO valueVO) {
        return formObjValueService.saveOrUpdateFormObjValues(valueVO);
    }

    /**
     * 查询表单数据
     * @param query 查询参数
     * @return 表单数据详情
     */
    @RequiresPermi("form:value:detail")
    @GetMapping("detail")
    public ResultData<FormObjResult> queryFormObjDetail(FormObjQuery query) {
        return formObjValueService.queryFormObjDetail(query);
    }
}
