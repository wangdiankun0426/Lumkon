package com.lumkon.flow.service;

import com.lumkon.common.bean.flow.query.FlowInstanceAssigneeQuery;
import com.lumkon.common.bean.flow.query.FlowInstanceNodeQuery;
import com.lumkon.common.bean.flow.query.FlowInstanceQuery;
import com.lumkon.common.bean.flow.result.FlowInstanceAssigneeResult;
import com.lumkon.common.bean.flow.result.FlowInstanceNodeResult;
import com.lumkon.common.bean.flow.result.FlowInstanceResult;
import com.lumkon.common.constant.FlowParamCode;
import com.lumkon.dao.flow.FlowInstanceAssigneeDao;
import com.lumkon.dao.flow.FlowInstanceDao;
import com.lumkon.dao.flow.FlowInstanceNodeDao;
import com.lumkon.common.enums.FlowInstanceStatusEnum;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;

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
 * @since 2026/8/6 23:18
 */
public class BaseFlowService extends BaseService {
    @Autowired
    private FlowInstanceDao instanceDao;
    @Autowired
    private FlowInstanceNodeDao instanceNodeDao;
    @Autowired
    private FlowInstanceAssigneeDao instanceAssigneeDao;

    /**
     * 构造流程默认参数
     * @param instanceId
     * @return
     */
    protected Map<String, String> generateFlowDefaultParam(String instanceId) {
        Map<String, String> params = new HashMap<>();
        if (StringUtil.isBlank(instanceId)) {
            return params;
        }
        FlowInstanceQuery instanceQuery = new FlowInstanceQuery();
        instanceQuery.setFlowableInstanceId(instanceId);
        FlowInstanceResult instanceResult = instanceDao.queryInstance(instanceQuery);
        if (instanceResult == null) {
            return params;
        }
        params.put(FlowParamCode.FLOW_NAME, instanceResult.getName());
        params.put(FlowParamCode.APP_USER, instanceResult.getCreatedBy()+"");
        params.put(FlowParamCode.APP_USER_NAME, super.getObjName(instanceResult.getCreatedBy()));
        FlowInstanceNodeQuery instanceNodeQuery = new FlowInstanceNodeQuery();
        instanceNodeQuery.setInstanceId(instanceResult.getId());
        instanceNodeQuery.setStatus(FlowInstanceStatusEnum.PROCESSING.getValue());
        FlowInstanceNodeResult instanceNodeResult = instanceNodeDao.queryInstanceNode(instanceNodeQuery);
        if (instanceNodeResult != null) {
            FlowInstanceAssigneeQuery assigneeQuery = new FlowInstanceAssigneeQuery();
            assigneeQuery.setInstanceId(instanceResult.getId());
            assigneeQuery.setInstanceNodeId(instanceNodeResult.getId());
            assigneeQuery.setAssigneeSetId(instanceNodeResult.getAssigneeSetId());
            assigneeQuery.setStatus(FlowInstanceStatusEnum.PROCESSING.getValue());
            List<FlowInstanceAssigneeResult> flowInstanceAssigneeList = instanceAssigneeDao.queryInstanceAssigneeList(assigneeQuery);
            if (CollectionUtil.isNotEmpty(flowInstanceAssigneeList)) {
                List<Long> assigneeIds = flowInstanceAssigneeList.stream().map(FlowInstanceAssigneeResult::getAssigneeId).toList();
                params.put(FlowParamCode.APP_ASSIGNEE, StringUtil.join(assigneeIds, ","));
            }
        }
        return params;
    }
}
