/**
 * 站点监控接口
 * 节点清单、主机、慢SQL、Redis、MQ、接口请求与降级点位查询，字段对齐后端 Monitor 各控制器
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 后端 BaseEntity 公共审计字段，空值经 NON_NULL 序列化时省略
 */
interface BaseEntityFields {
    /**
     * id
     */
    id?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建时间，格式 yyyy-MM-dd HH:mm:ss
     */
    createdDt?: string;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改时间，格式 yyyy-MM-dd HH:mm:ss
     */
    updatedDt?: string;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 租户id
     */
    tenantId?: number;
}

/**
 * 后端 BaseResult 公共字段，含审计与名称补全字段
 */
interface BaseResultFields extends BaseEntityFields {
    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 修改人名称
     */
    updatedByName?: string;

    /**
     * 删除标记位
     */
    deleteFlag?: number;
}

/**
 * 监控快照查询参数，对齐后端 MonitorSnapshotQuery，各接口按需取用
 */
export interface MonitorSnapshotQuery {
    /**
     * 节点标识，主机与慢SQL接口必填
     */
    nodeKey?: string;

    /**
     * 起始时间，格式 yyyy-MM-dd HH:mm:ss，缺省近一小时
     */
    startTime?: string;

    /**
     * 结束时间，格式 yyyy-MM-dd HH:mm:ss，缺省近一小时
     */
    endTime?: string;

    /**
     * 请求URI
     */
    uri?: string;

    /**
     * 请求方法
     */
    method?: string;

    /**
     * 队列名
     */
    queueName?: string;

    /**
     * 降级点位编码
     */
    point?: string;

    /**
     * 页码，URI维度统计使用
     */
    pageNo?: number;

    /**
     * 每页数量，URI维度统计使用
     */
    pageSize?: number;
}

/**
 * 监控节点行数据，对齐后端 MonitorNodeResult
 */
export interface MonitorNodeResult extends BaseResultFields {
    /**
     * 节点标识
     */
    nodeKey?: string;

    /**
     * 最近快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    lastSnapshotDt?: string;

    /**
     * 是否在线
     */
    online?: boolean;
}

/**
 * 主机快照，对齐后端 MonitorHostSnapshot
 */
export interface MonitorHostSnapshot extends BaseEntityFields {
    /**
     * 节点标识
     */
    nodeKey?: string;

    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * CPU使用率
     */
    cpuUsage?: number;

    /**
     * 物理内存总量
     */
    memTotal?: number;

    /**
     * 物理内存已用
     */
    memUsed?: number;

    /**
     * 物理内存使用率
     */
    memUsage?: number;

    /**
     * Swap总量
     */
    swapTotal?: number;

    /**
     * Swap已用
     */
    swapUsed?: number;

    /**
     * Swap使用率
     */
    swapUsage?: number;

    /**
     * 网卡下行速率
     */
    netRxRate?: number;

    /**
     * 网卡上行速率
     */
    netTxRate?: number;

    /**
     * JVM堆已用
     */
    heapUsed?: number;

    /**
     * JVM堆最大
     */
    heapMax?: number;

    /**
     * JVM堆使用率
     */
    heapUsage?: number;

    /**
     * JVM非堆已用
     */
    nonheapUsed?: number;

    /**
     * YoungGC累计次数
     */
    youngGcCount?: number;

    /**
     * YoungGC累计耗时
     */
    youngGcCost?: number;

    /**
     * OldGC累计次数
     */
    oldGcCount?: number;

    /**
     * OldGC累计耗时
     */
    oldGcCost?: number;

    /**
     * JVM线程总数
     */
    threadCount?: number;

    /**
     * 阻塞线程数
     */
    blockedCount?: number;

    /**
     * 死锁线程数
     */
    deadlockedCount?: number;

    /**
     * 已加载类数
     */
    loadedClassCount?: number;

    /**
     * 磁盘分区明细JSON，元素含挂载点名称类型总量已用量与使用率
     */
    diskJson?: string;

    /**
     * 主机与JVM静态信息JSON
     */
    hostInfoJson?: string;
}

/**
 * 慢SQL快照，对齐后端 MonitorDruidSnapshot
 */
export interface MonitorDruidSnapshot extends BaseEntityFields {
    /**
     * 节点标识
     */
    nodeKey?: string;

    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * 两数据源慢SQL明细JSON，元素含数据源与按最大耗时倒排的SQL列表
     */
    sqlJson?: string;
}

/**
 * Redis快照，对齐后端 MonitorRedisSnapshot
 */
export interface MonitorRedisSnapshot extends BaseEntityFields {
    /**
     * 实际采集节点标识
     */
    nodeKey?: string;

    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * Redis版本
     */
    version?: string;

    /**
     * 运行天数
     */
    uptimeDays?: number;

    /**
     * 连接客户端数
     */
    connectedClients?: number;

    /**
     * 阻塞客户端数
     */
    blockedClients?: number;

    /**
     * 每秒操作数
     */
    opsPerSec?: number;

    /**
     * 命中率
     */
    hitRate?: number;

    /**
     * 已用内存
     */
    usedMemory?: number;

    /**
     * 常驻内存
     */
    usedMemoryRss?: number;

    /**
     * 内存峰值
     */
    usedMemoryPeak?: number;

    /**
     * 最大内存限制
     */
    maxmemory?: number;

    /**
     * 内存碎片率
     */
    fragmentationRatio?: number;

    /**
     * 累计驱逐键数
     */
    evictedKeys?: number;

    /**
     * 累计过期键数
     */
    expiredKeys?: number;

    /**
     * 当前库键总数
     */
    dbSize?: number;

    /**
     * 最近RDB保存状态
     */
    rdbStatus?: string;

    /**
     * 是否开启AOF
     */
    aofEnabled?: number;

    /**
     * 各db键空间明细JSON，元素含db名键数过期键数与平均TTL
     */
    keyspaceJson?: string;

    /**
     * 命令统计Top10 JSON，元素含命令名与调用次数
     */
    commandJson?: string;
}

/**
 * MQ队列快照，对齐后端 MonitorMqSnapshot
 */
export interface MonitorMqSnapshot extends BaseEntityFields {
    /**
     * 实际采集节点标识
     */
    nodeKey?: string;

    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * 队列名
     */
    queueName?: string;

    /**
     * 队列中文名
     */
    queueLabel?: string;

    /**
     * 队列消息总数
     */
    messageCount?: number;

    /**
     * 消费者数
     */
    consumerCount?: number;
}

/**
 * 接口请求趋势与汇总行数据，对齐后端 MonitorApiTrendResult
 */
export interface MonitorApiTrendResult extends BaseResultFields {
    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * 请求总数
     */
    totalCount?: number;

    /**
     * 2xx请求数
     */
    count2xx?: number;

    /**
     * 3xx请求数
     */
    count3xx?: number;

    /**
     * 4xx请求数
     */
    count4xx?: number;

    /**
     * 5xx请求数
     */
    count5xx?: number;

    /**
     * 总耗时
     */
    totalCost?: number;

    /**
     * 平均耗时
     */
    avgCost?: number;

    /**
     * 最大耗时
     */
    maxCost?: number;
}

/**
 * URI维度统计行数据，对齐后端 MonitorUriStatResult
 */
export interface MonitorUriStatResult extends BaseResultFields {
    /**
     * 请求URI模板
     */
    uri?: string;

    /**
     * 请求方法
     */
    method?: string;

    /**
     * 请求总数
     */
    totalCount?: number;

    /**
     * 2xx请求数
     */
    count2xx?: number;

    /**
     * 3xx请求数
     */
    count3xx?: number;

    /**
     * 4xx请求数
     */
    count4xx?: number;

    /**
     * 5xx请求数
     */
    count5xx?: number;

    /**
     * 总耗时
     */
    totalCost?: number;

    /**
     * 平均耗时
     */
    avgCost?: number;

    /**
     * 最大耗时
     */
    maxCost?: number;

    /**
     * 错误请求数
     */
    errorCount?: number;

    /**
     * 错误率
     */
    errorRate?: number;
}

/**
 * 降级点位聚合统计行数据，对齐后端 MonitorDegradeStatResult
 */
export interface MonitorDegradeStatResult extends BaseResultFields {
    /**
     * 降级点位编码
     */
    point?: string;

    /**
     * 降级点位名称
     */
    pointName?: string;

    /**
     * 样本总数
     */
    totalCount?: number;

    /**
     * 降级次数
     */
    degradeCount?: number;

    /**
     * 触发率
     */
    degradeRate?: number;
}

/**
 * 降级分钟趋势行数据，对齐后端 MonitorDegradeTrendResult
 */
export interface MonitorDegradeTrendResult extends BaseResultFields {
    /**
     * 快照时间，格式 yyyy-MM-dd HH:mm:ss
     */
    snapshotDt?: string;

    /**
     * 样本总数
     */
    totalCount?: number;

    /**
     * 降级次数
     */
    degradeCount?: number;

    /**
     * 触发率
     */
    degradeRate?: number;
}

/**
 * 查询监控节点清单
 * @returns 节点列表信封
 */
export function queryNodeListAPI(): Promise<ApiResult<MonitorNodeResult[]> | undefined> {
    return request<MonitorNodeResult[]>({
        url: '/monitor/node/list',
        method: 'get'
    });
}

/**
 * 查询节点最新主机快照
 * @param query 查询参数，nodeKey 必填
 * @returns 主机快照信封
 */
export function queryLatestHostAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorHostSnapshot> | undefined> {
    return request<MonitorHostSnapshot>({
        url: '/monitor/server/latest',
        method: 'get',
        params: query
    });
}

/**
 * 查询主机快照趋势
 * @param query 查询参数，nodeKey 必填，时间范围缺省近一小时
 * @returns 主机快照列表信封
 */
export function queryHostSeriesAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorHostSnapshot[]> | undefined> {
    return request<MonitorHostSnapshot[]>({
        url: '/monitor/server/series',
        method: 'get',
        params: query
    });
}

/**
 * 查询节点最新慢SQL快照
 * @param query 查询参数，nodeKey 必填
 * @returns 慢SQL快照信封
 */
export function queryLatestDruidAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorDruidSnapshot> | undefined> {
    return request<MonitorDruidSnapshot>({
        url: '/monitor/server/druid',
        method: 'get',
        params: query
    });
}

/**
 * 查询最新Redis快照
 * @returns Redis快照信封
 */
export function queryLatestRedisAPI(): Promise<ApiResult<MonitorRedisSnapshot> | undefined> {
    return request<MonitorRedisSnapshot>({
        url: '/monitor/redis/latest',
        method: 'get'
    });
}

/**
 * 查询Redis快照趋势
 * @param query 查询参数，时间范围缺省近一小时
 * @returns Redis快照列表信封
 */
export function queryRedisSeriesAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorRedisSnapshot[]> | undefined> {
    return request<MonitorRedisSnapshot[]>({
        url: '/monitor/redis/series',
        method: 'get',
        params: query
    });
}

/**
 * 查询各队列最新快照
 * @returns 队列快照列表信封
 */
export function queryLatestMqAPI(): Promise<ApiResult<MonitorMqSnapshot[]> | undefined> {
    return request<MonitorMqSnapshot[]>({
        url: '/monitor/mq/latest',
        method: 'get'
    });
}

/**
 * 查询队列积压趋势
 * @param query 查询参数，可按 queueName 过滤
 * @returns 队列快照列表信封
 */
export function queryMqSeriesAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorMqSnapshot[]> | undefined> {
    return request<MonitorMqSnapshot[]>({
        url: '/monitor/mq/series',
        method: 'get',
        params: query
    });
}

/**
 * 查询接口请求汇总
 * @param query 查询参数，nodeKey 与时间范围
 * @returns 接口请求汇总信封
 */
export function queryApiSummaryAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorApiTrendResult> | undefined> {
    return request<MonitorApiTrendResult>({
        url: '/monitor/api/summary',
        method: 'get',
        params: query
    });
}

/**
 * 查询接口请求分钟趋势
 * @param query 查询参数，nodeKey 与时间范围
 * @returns 接口请求趋势列表信封
 */
export function queryApiTrendAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorApiTrendResult[]> | undefined> {
    return request<MonitorApiTrendResult[]>({
        url: '/monitor/api/trend',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询URI维度统计，全量聚合按调用次数倒排
 * @param query 查询参数，nodeKey 与分页
 * @returns URI统计分页信封
 */
export function queryUriStatsAPI(query: MonitorSnapshotQuery): Promise<ApiResult<PageData<MonitorUriStatResult>> | undefined> {
    return request<PageData<MonitorUriStatResult>>({
        url: '/monitor/api/uriStats',
        method: 'get',
        params: query
    });
}

/**
 * 查询降级点位聚合统计
 * @param query 查询参数，nodeKey、point 与时间范围
 * @returns 降级统计列表信封
 */
export function queryDegradePointStatsAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorDegradeStatResult[]> | undefined> {
    return request<MonitorDegradeStatResult[]>({
        url: '/monitor/degrade/pointStats',
        method: 'get',
        params: query
    });
}

/**
 * 查询降级分钟趋势
 * @param query 查询参数，nodeKey、point 与时间范围
 * @returns 降级趋势列表信封
 */
export function queryDegradeTrendAPI(query: MonitorSnapshotQuery): Promise<ApiResult<MonitorDegradeTrendResult[]> | undefined> {
    return request<MonitorDegradeTrendResult[]>({
        url: '/monitor/degrade/trend',
        method: 'get',
        params: query
    });
}
