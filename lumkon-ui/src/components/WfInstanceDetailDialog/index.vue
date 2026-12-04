<template>
  <el-dialog
      :model-value="visible"
      :show-close="false"
      :close-on-click-modal="false"
      :before-close="handleClose"
      class="flow-detail-dialog"
      width="1180px"
      top="6vh"
      append-to-body
  >
    <!-- 头部横幅：与流程详情弹窗共用全局样式 -->
    <template #header>
      <div class="fd-head">
        <div class="fd-ico">
          <el-icon><Workflow /></el-icon>
        </div>
        <div class="fd-main">
          <div class="fd-title">
            <span>{{ detail?.templateName || '运行详情' }}</span>
            <span class="fd-chip">{{ detail?.statusName || '-' }}</span>
          </div>
          <div class="fd-sub">
            <span class="fd-avatar">{{ avatarText }}</span>
            <span>{{ detail?.createdByName || '-' }}</span>
            <span class="fd-sep">·</span>
            <span>触发于 {{ detail?.createdDt || '-' }}</span>
            <template v-if="detail?.revNum">
              <span class="fd-sep">·</span>
              <span>版本 v{{ detail.revNum }}</span>
            </template>
            <template v-if="waitingReviewNode">
              <span class="fd-sep">·</span>
              <span>当前环节：<b>{{ waitingReviewNode.nodeName }}</b></span>
            </template>
          </div>
        </div>
        <div
            class="fd-close"
            @click="handleClose"
        >
          <el-icon><Close /></el-icon>
        </div>
      </div>
    </template>

    <el-tabs
        v-model="tabActive"
        class="fd-tabs"
    >
      <!-- 实例详情：表单内容，实例级信息已在头部横幅展示 -->
      <el-tab-pane name="form">
        <template #label>
          <span class="fd-tab-label"><el-icon><Document /></el-icon>实例详情</span>
        </template>
        <div
            class="fd-pane"
            v-if="detail"
        >
          <div class="fd-cap"><b>表单内容</b></div>
          <div
              v-if="formJson"
              class="fd-form is-readonly"
          >
            <form-view
                v-if="visible && tabActive === 'form'"
                :disabled="true"
                :form="formJson"
            />
          </div>
          <el-empty
              v-else
              description="暂无表单内容"
              :image-size="60"
          />
        </div>
      </el-tab-pane>

      <!-- 执行日志 -->
      <el-tab-pane name="log">
        <template #label>
          <span class="fd-tab-label">
            <el-icon><Share /></el-icon>执行日志
            <span
                class="fd-tab-n"
                v-if="nodes.length"
            >{{ nodes.length }}</span>
          </span>
        </template>
        <div class="fd-pane">
          <template v-if="detail?.errorMsg">
            <div class="fd-cap"><b>错误信息</b></div>
            <el-alert
                :title="detail.errorMsg"
                type="error"
                :closable="false"
            />
          </template>
          <div
              class="fd-cap"
              :class="{ 'fd-cap--gap': detail?.errorMsg }"
          ><b>执行记录</b><span>共 {{ nodes.length }} 个节点</span></div>
          <el-timeline v-if="nodes.length > 0">
            <el-timeline-item
                v-for="n in nodes"
                :key="n.id"
                :type="getNodeDotType(n.status)"
                :timestamp="n.statusName"
                placement="top"
            >
              <div class="node-item">
                <div class="node-item-header">
                  <span class="node-name">{{ n.nodeName }}</span>
                  <span class="node-type-tag">{{ n.nodeType }}</span>
                </div>
                <div
                    v-if="getNodeText(n.inputJson)"
                    class="discuss-item"
                >
                  <div class="discuss-header"><span class="discuss-name">输入数据</span></div>
                  <div class="discuss-content">{{ getNodeText(n.inputJson) }}</div>
                </div>
                <div
                    v-if="getNodeText(n.outputJson)"
                    class="discuss-item"
                >
                  <div class="discuss-header"><span class="discuss-name">输出数据</span></div>
                  <div class="discuss-content">{{ getNodeText(n.outputJson) }}</div>
                </div>
                <div
                    v-if="n.errorMsg"
                    class="discuss-item"
                >
                  <div class="discuss-header">
                    <span class="discuss-name">错误信息</span>
                    <el-tag
                        v-if="n.errorType"
                        size="small"
                        type="danger"
                    >{{ n.errorType }}</el-tag>
                  </div>
                  <div class="discuss-content">{{ n.errorMsg }}</div>
                </div>
              </div>
            </el-timeline-item>
          </el-timeline>
          <el-empty
              v-else
              description="无节点记录"
              :image-size="60"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 底部操作条：挂起且当前人是审核人时显示通过驳回 -->
    <template #footer>
      <div class="fd-foot">
        <template v-if="canReview">
          <el-button
              v-debounce="handleReject"
              type="danger"
              plain
          ><el-icon><CloseBold /></el-icon>驳回</el-button>
          <el-button
              v-debounce="handleApprove"
              type="primary"
          ><el-icon><Select /></el-icon>通过</el-button>
        </template>
        <el-button @click="handleClose">关闭</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import FormView from '@/components/FormView/index.vue'
import Workflow from '@/assets/icons/workflow.vue'
import {
  queryInstanceDetailAPI,
  queryInstanceNodesAPI,
  reviewWorkflowInstanceAPI,
  type WfInstanceResult,
  type WfInstanceNodeResult,
  type WfReviewParams
} from '@/api/workflow/instance'
import { detailFormValueAPI, type FormObjValueResult } from '@/api/form/formValue'
import { useGetter } from '@/store/typed'
import { parseAs } from '@/utils/json'
import type { FormSchema } from '@/views/formDesigner/formSchema'

/**
 * 时间线圆点可用的颜色类型
 */
type TimelineDotType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

const props = withDefaults(defineProps<{
  /** 弹窗显隐（受控，v-model） */
  modelValue?: boolean;
  /** 实例 id，打开弹窗时加载详情 */
  instanceId?: number | string | null;
}>(), {
  modelValue: false,
  instanceId: null,
})

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  reviewed: [];
}>()

const userInfoGetter = useGetter('user/getUserInfo')

const visible = computed<boolean>({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val)
})

const tabActive = ref<string>('form')
const detail = ref<WfInstanceResult | null>(null)
const nodes = ref<WfInstanceNodeResult[]>([])
const formJson = ref<FormSchema | null>(null)

/** 头像文字取触发人首字 */
const avatarText = computed<string>(() => (detail.value?.createdByName || '工').slice(0, 1))

/** 最新一条挂起中的人工审核节点行 */
const waitingReviewNode = computed<WfInstanceNodeResult | null>(() => {
  const rows = nodes.value.filter(n => n.status === 1 && n.nodeType === 'humanReview')
  return rows.length > 0 ? rows[rows.length - 1] ?? null : null
})

/** 当前人是审核人且实例挂起才允许操作，审核人为空视为不限制 */
const canReview = computed<boolean>(() => {
  if (!detail.value || detail.value.status !== 6 || !waitingReviewNode.value) {
    return false
  }
  const userInfo = userInfoGetter.value
  const userId = userInfo ? String(userInfo.id) : ''
  let reviewerIds = ''
  try {
    const info = parseAs<{ reviewerIds?: string }>(waitingReviewNode.value.outputJson || '{}')
    reviewerIds = info.reviewerIds || ''
  } catch (e) {
    reviewerIds = ''
  }
  if (!reviewerIds) {
    return true
  }
  return reviewerIds.split(',').includes(userId)
})

/**
 * 节点状态对应时间线圆点颜色
 * @param status 节点状态
 * @returns 时间线类型
 */
function getNodeDotType(status?: number): TimelineDotType {
  const typeMap: Record<number, TimelineDotType> = { 1: 'warning', 2: 'primary', 3: 'success', 4: 'danger', 5: 'info', 6: 'warning' }
  return (status === undefined ? undefined : typeMap[status]) || 'info'
}

/**
 * 解析节点参数并返回可展示文本
 * @param n JSON 字符串
 * @returns 展示文本
 */
function getNodeText(n?: string): string {
  if (!n) return '';
  try {
    const out = parseAs<Record<string, unknown>>(n);
    if (typeof out.text === 'string' && out.text) {
      return out.text;
    }
    const str = JSON.stringify(out, null, 2);
    return str === '{}' ? '' : str;
  } catch (e) {
    return n;
  }
}

/** 加载运行实例落库的表单数据并回填表单展示 */
async function loadFormData(): Promise<void> {
  const res = await detailFormValueAPI({ objId: Number(props.instanceId) });
  if (res && res.code === 200 && res.data && res.data.formJson) {
    try {
      const formJsonResult = parseAs<FormSchema>(res.data.formJson);
      const values = res.data.values || [];
      const codes: (string | undefined)[] = values.map(v => v.code);
      (formJsonResult.widgetList || []).forEach(widget => {
        const index = codes.indexOf(widget.config?.code);
        if (index === -1) return;
        const matched: FormObjValueResult | undefined = values[index];
        if (!matched) return;
        widget.config.value = matched.value;
        widget.config.showValue = matched.showValue;
      });
      formJson.value = formJsonResult;
    } catch (e) { /* 表单解析失败忽略 */ }
  }
}

/** 加载实例详情与节点执行日志 */
async function loadDetail(): Promise<void> {
  detail.value = null;
  nodes.value = [];
  formJson.value = null;
  const res = await queryInstanceDetailAPI({ id: Number(props.instanceId) });
  if (res && res.code === 200 && res.data) {
    detail.value = res.data;
    const nRes = await queryInstanceNodesAPI({ instanceId: Number(props.instanceId) });
    if (nRes && nRes.code === 200 && nRes.data) {
      nodes.value = nRes.data;
    }
    loadFormData();
  }
}

watch(visible, (val: boolean) => {
  if (val && props.instanceId) {
    tabActive.value = 'form'
    loadDetail()
  }
});

function handleClose(): void {
  visible.value = false;
}

function handleApprove(): void {
  ElMessageBox.confirm('确认通过该审核？实例将继续执行', '通过', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    submitReview(true, '')
  }).catch(() => {})
}

function handleReject(): void {
  ElMessageBox.prompt('请输入审核意见，选填', '驳回', {
    inputType: 'textarea',
    // inputProps 在 Element Plus 运行时无效（消息框内部不读取），删除以对齐类型
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
    inputValidator: validateComment
  }).then(({ value }) => {
    const comment = value ? value.trim() : ''
    submitReview(false, comment)
  }).catch(() => {})
}

/**
 * 审核意见长度校验
 * @param value 输入内容
 * @returns 校验结果
 */
function validateComment(value: string): boolean | string {
  if (value && value.length > 500) {
    return '审核意见不能超过500字'
  }
  return true
}

/** 提交审核结论，成功后通知父级刷新列表并重载详情 */
async function submitReview(approved: boolean, comment: string): Promise<void> {
  const data: WfReviewParams = {
    instanceId: Number(props.instanceId),
    nodeRunId: waitingReviewNode.value?.id,
    approved: approved,
    comment: comment
  }
  const res = await reviewWorkflowInstanceAPI(data)
  if (res && res.code !== 200) return
  ElMessage.success(approved ? '已通过，流程继续执行' : '已驳回')
  emit('reviewed')
  loadDetail()
}
</script>

<style scoped lang="scss">
@use "@/styles/flowDetail";

// 同页第二个分节与上文拉开间距
.fd-cap--gap {
  margin-top: 18px;
}

.node-type-tag {
  font-size: 11px;
  color: $app-text-secondary;
  background: $app-bg-sub;
  padding: 1px 7px;
  border-radius: 8px;
}
</style>
