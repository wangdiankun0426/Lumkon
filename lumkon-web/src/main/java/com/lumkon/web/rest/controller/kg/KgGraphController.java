package com.lumkon.web.rest.controller.kg;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kg.query.KgCommunityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.result.KgCommunityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.kg.vo.KgGraphVO;
import com.lumkon.kg.service.IKgGraphService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-07-22 17:30:00
 * 知识图谱管理
 */
@RestController
@RequestMapping("kg/graph")
public class KgGraphController {
    @Autowired
    private IKgGraphService kgGraphService;

    /**
     * 创建知识图谱
     * @param kgGraphVO 图谱参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:create")
    @PostMapping("create")
    public ResultData<Void> createKgGraph(KgGraphVO kgGraphVO) {
        return kgGraphService.createKgGraph(kgGraphVO);
    }

    /**
     * 修改知识图谱
     * @param kgGraphVO 图谱参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:update")
    @PostMapping("update")
    public ResultData<Void> updateKgGraph(KgGraphVO kgGraphVO) {
        return kgGraphService.updateKgGraph(kgGraphVO);
    }

    /**
     * 删除知识图谱
     * @param kgGraphVO 图谱参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:delete")
    @PostMapping("delete")
    public ResultData<Void> deleteKgGraph(KgGraphVO kgGraphVO) {
        return kgGraphService.deleteKgGraph(kgGraphVO);
    }

    /**
     * 重新抽取知识图谱
     * @param kgGraphVO 图谱参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:rebuild")
    @PostMapping("rebuild")
    public ResultData<Void> rebuildKgGraph(KgGraphVO kgGraphVO) {
        return kgGraphService.rebuildKgGraph(kgGraphVO);
    }

    /**
     * 分页查询知识图谱
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:query")
    @GetMapping("pageList")
    public ResultData<PageResult<KgGraphResult>> pageKgGraphList(KgGraphQuery query) {
        return kgGraphService.pageKgGraphList(query);
    }

    /**
     * 查询知识图谱详情
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kg:graph:detail")
    @GetMapping("detail")
    public ResultData<KgGraphResult> queryKgGraphDetail(KgGraphQuery query) {
        return kgGraphService.queryKgGraphDetail(query);
    }

    /**
     * 按需展开节点关联子图
     * @param nodeId 节点 id
     * @param depth 扩展深度
     * @return 子图数据
     */
    @RequiresPermi("kg:graph:expand")
    @GetMapping("visual/expand")
    public ResultData<Map<String, Object>> expandNodeVisual(@RequestParam Long nodeId, @RequestParam(defaultValue = "1") int depth) {
        return kgGraphService.expandNodeVisual(nodeId, depth);
    }

    /**
     * 查询图谱统计信息
     * @param graphId 图谱 id
     * @return 统计信息
     */
    @RequiresPermi("kg:graph:stats")
    @GetMapping("visual/stats")
    public ResultData<Map<String, Object>> queryGraphStats(@RequestParam Long graphId) {
        return kgGraphService.queryGraphStats(graphId);
    }

    /**
     * 触发生成图谱社区报告
     * @param kgGraphVO 图谱参数
     * @return 响应结果
     */
    @RequiresPermi("kg:community:generate")
    @PostMapping("community/generate")
    public ResultData<Void> generateCommunityReport(KgGraphVO kgGraphVO) {
        return kgGraphService.generateCommunityReport(kgGraphVO);
    }

    /**
     * 分页查询图谱社区报告
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kg:community:query")
    @GetMapping("community/pageList")
    public ResultData<PageResult<KgCommunityResult>> pageCommunityList(KgCommunityQuery query) {
        return kgGraphService.pageCommunityList(query);
    }

    /**
     * 查询社区报告详情
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kg:community:detail")
    @GetMapping("community/detail")
    public ResultData<KgCommunityResult> queryCommunityDetail(KgCommunityQuery query) {
        return kgGraphService.queryCommunityDetail(query);
    }
}
