package com.lumkon.llm.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.llm.query.LlmTraceQuery;
import com.lumkon.common.bean.llm.result.LlmTraceResult;
import com.lumkon.common.bean.llm.result.LlmTraceSpanResult;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.enums.TraceSpanTypeEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.llm.LlmTraceDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.llm.service.ILlmTraceService;
import com.lumkon.llm.trace.ModelTraceRecorder;
import com.lumkon.manage.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路查询服务实现
 */
@Service
@LogPrint
public class LlmTraceServiceImpl extends BaseService<LlmTraceQuery, LlmTraceResult> implements ILlmTraceService {

    /**
     * 系统调用展示名
     */
    private static final String SYSTEM_USER_NAME = "系统";

    @Autowired
    private LlmTraceDao llmTraceDao;
    @Autowired
    private UserDao userDao;

    /**
     * 分页查询链路聚合列表
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public ResultData<PageResult<LlmTraceResult>> pageTraceList(LlmTraceQuery query) {
        ResultData<PageResult<LlmTraceResult>> result = new ResultData<>();
        if (query == null) {
            query = new LlmTraceQuery();
        }
        PageResult<LlmTraceResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询单条链路的全部span明细
     * @param query 查询条件
     * @return span明细列表
     */
    @Override
    public ResultData<List<LlmTraceSpanResult>> queryTraceSpanList(LlmTraceQuery query) {
        ResultData<List<LlmTraceSpanResult>> result = new ResultData<>();
        if (query == null || StringUtil.isBlank(query.getTraceId())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        List<LlmTraceSpanResult> list = llmTraceDao.queryTraceSpanList(query);
        this.supplySpanList(list);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充链路聚合列表的使用人名称与场景名称
     * @param list 链路聚合列表
     */
    @Override
    protected void supplyList(List<LlmTraceResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        List<Long> userIds = list.stream()
                .map(LlmTraceResult::getUserId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> userNameMap = Map.of();
        if (CollectionUtil.isNotEmpty(userIds)) {
            UserQuery userQuery = new UserQuery();
            userQuery.setIds(userIds);
            userQuery.setPage(false);
            List<UserResult> userList = userDao.queryUserList(userQuery);
            if (CollectionUtil.isNotEmpty(userList)) {
                userNameMap = userList.stream()
                        .collect(Collectors.toMap(UserResult::getId, UserResult::getName));
            }
        }
        for (LlmTraceResult item : list) {
            String sceneName = this.buildSceneName(item.getScenes());
            item.setSceneName(sceneName);
            if (Long.valueOf(0L).equals(item.getTenantId())) {
                item.setUserName(SYSTEM_USER_NAME);
            } else {
                item.setUserName(userNameMap.get(item.getUserId()));
            }
        }
    }

    /**
     * 查询链路数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(LlmTraceQuery query) {
        return llmTraceDao.queryTraceCount(query);
    }

    /**
     * 查询链路聚合列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<LlmTraceResult> queryList(LlmTraceQuery query) {
        return llmTraceDao.queryTraceList(query);
    }

    /**
     * 补充span明细的类型名称、场景名称与检索来源名称
     * @param list span明细列表
     */
    private void supplySpanList(List<LlmTraceSpanResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        for (LlmTraceSpanResult item : list) {
            TraceSpanTypeEnum spanTypeEnum = TraceSpanTypeEnum.indexOf(item.getSpanType());
            if (spanTypeEnum != null) {
                item.setSpanTypeName(spanTypeEnum.getDesc());
            }
            ModelUsageSceneEnum sceneEnum = ModelUsageSceneEnum.indexOf(item.getScene());
            item.setSceneName(sceneEnum.getDesc());
            if (ModelTraceRecorder.RETRIEVE_SOURCE_KB.equals(item.getRetrieveSource())) {
                item.setRetrieveSourceName("知识库");
            } else if (ModelTraceRecorder.RETRIEVE_SOURCE_KG.equals(item.getRetrieveSource())) {
                item.setRetrieveSourceName("知识图谱");
            }
        }
    }

    /**
     * 将场景编码集合转换为场景名称集合
     * @param scenes 逗号分隔的场景编码
     * @return 逗号分隔的场景名称
     */
    private String buildSceneName(String scenes) {
        if (StringUtil.isBlank(scenes)) {
            return null;
        }
        String[] sceneArray = scenes.split(",");
        StringJoiner joiner = new StringJoiner(",");
        for (String scene : sceneArray) {
            ModelUsageSceneEnum sceneEnum = ModelUsageSceneEnum.indexOf(scene);
            joiner.add(sceneEnum.getDesc());
        }
        return joiner.toString();
    }
}
