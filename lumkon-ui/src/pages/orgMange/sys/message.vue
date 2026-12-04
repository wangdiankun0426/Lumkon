<template>
  <div class="app-container">
    <!--查询条件-->
    <el-card class="query-filter">
      <el-form
          :model="messageQuery"
          label-width="auto"
      >
        <el-row :gutter="16">
          <el-col
              :xs="24"
              :sm="12"
              :md="6"
          >
            <el-form-item label="消息类型">
              <el-select
                  v-model="messageQuery.type"
                  clearable
                  placeholder="全部消息类型"
              >
                <el-option
                    v-for="item in messageTypeOption"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col
              :xs="24"
              :sm="12"
              :md="8"
          >
            <el-form-item label="消息标题">
              <el-input
                  v-model="messageQuery.title"
                  clearable
                  placeholder="请输入消息标题"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    <!--操作按钮-->
    <div class="query-actions">
      <el-button
          type="primary"
          v-hasPermi="['sys:message:send']"
          @click="handleOpenSendMessageForm"
      >
        <el-icon><Promotion /></el-icon>发送消息
      </el-button>
      <div class="query-actions-right">
        <el-button
            type="warning"
            @click="handleResetMessageQuery"
        >
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button
            type="info"
            @click="handleGetMessageList"
        >
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>
    <!--消息列表-->
    <el-table
        :data="messageList"
        highlight-current-row
        height="calc(100vh - 240px)">
      <el-table-column
          prop="id"
          label="编号"
          width="100"
          align="center"
      />
      <el-table-column
          prop="typeName"
          label="消息类型"
          width="140"
          align="center"
      />
      <el-table-column
          prop="title"
          label="消息标题"
          align="center"
      >
        <template #default="scope">
          <el-tooltip
              :content="scope.row.title"
              placement="bottom"
              effect="dark"
          >
            <span>{{ scope.row.title }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column
          prop="content"
          label="消息内容"
          align="center"
      >
        <template #default="scope">
          <el-tooltip
              :content="scope.row.content"
              placement="bottom"
              effect="dark"
          >
            <span>{{ scope.row.content }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column
          prop="userNames"
          label="接收人"
          width="220"
          align="center"
      />
      <el-table-column
          prop="createdByName"
          label="创建人"
          align="center"
      />
      <el-table-column
          prop="createdDt"
          label="创建时间"
          width="180"
          align="center"
      />
      <el-table-column
          fixed="right"
          label="操作"
          width="180"
      >
        <template #default="scope">
          <el-button
              text
              @click="handleViewMessage(scope.row)"
          >
            <el-icon><View /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               详情
            </span>
          </el-button>
          <el-button
              text
              type="danger"
              v-hasPermi="['sys:message:delete']"
              @click="handleDeleteMessage(scope.row)"
          >
            <el-icon><Delete /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               删除
            </span>
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!--分页组件-->
    <div>
      <el-pagination
          :current-page="messageQuery.pageNo"
          :page-size="messageQuery.pageSize"
          :page-sizes="pageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handlePageChangeSize"
          @current-change="handlePageChangeNo"
      />
    </div>
  </div>

  <!--发送消息抽屉-->
  <el-drawer
      v-model="messageFormVisible"
      title="发送消息"
      direction="ltr"
      size="30%"
      :before-close="handleCloseMessageForm"
      :close-on-click-modal="false"
  >
    <el-form
        :model="messageForm"
        label-width="auto"
        :rules="messageFormRules"
        ref="messageFormRef"
    >
      <el-row :gutter="24">
        <el-col :span="24">
          <el-form-item
              label="消息标题"
              prop="title"
          >
            <el-input
                v-model="messageForm.title"
                placeholder="请输入消息标题"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="24">
        <el-col :span="24">
          <el-form-item
              label="消息内容"
              prop="content"
          >
            <el-input
                v-model="messageForm.content"
                type="textarea"
                :rows="5"
                maxlength="512"
                show-word-limit
                placeholder="请输入消息内容"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="24">
        <el-col :span="24">
          <el-form-item
              label="接收人"
              prop="userIds"
          >
            <select-user
                v-model="messageForm.userIds"
                multiple
                placeholder="选择用户"
            />
          </el-form-item>
        </el-col>
      </el-row>
      <form-tip
          :tips="[
            '消息标题、内容与接收人均为必填项；',
            '消息类型固定为系统消息，发送后立即进入接收人的消息列表；',
            '消息内容最多 512 个字符。'
          ]"
      />
    </el-form>
    <template #footer>
      <div class="drawer-footer">
        <el-button
            type="primary"
            @click="handleSubmitMessageForm"
        >发送</el-button>
        <el-button @click="handleCloseMessageForm">取消</el-button>
      </div>
    </template>
  </el-drawer>

  <!--消息详情抽屉-->
  <el-drawer
      v-model="messageDetailVisible"
      title="消息详情"
      direction="ltr"
      size="40%"
      :close-on-click-modal="false"
  >
    <el-descriptions
        :column="1"
        border
    >
      <el-descriptions-item label="编号">{{ messageDetail.id }}</el-descriptions-item>
      <el-descriptions-item label="消息类型">{{ messageDetail.typeName }}</el-descriptions-item>
      <el-descriptions-item label="消息标题">{{ messageDetail.title }}</el-descriptions-item>
      <el-descriptions-item label="消息内容">{{ messageDetail.content }}</el-descriptions-item>
      <el-descriptions-item label="接收人">{{ messageDetail.userNames }}</el-descriptions-item>
      <el-descriptions-item label="创建人">{{ messageDetail.createdByName }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ messageDetail.createdDt }}</el-descriptions-item>
    </el-descriptions>
  </el-drawer>

</template>

<script setup lang="ts">
import {ref} from 'vue';
import {pageMessageListAPI, sendMessageAPI, deleteMessageAPI, type MessageQuery, type MessageRow} from '@/api/manage/sys/message';
import SelectUser from '@/components/SelectUser/index.vue';
import {ElMessage, ElMessageBox} from "element-plus";
import type { FormInstance, FormRules } from 'element-plus';
import { isOk } from '@/types/api';
import FormTip from '@/components/FormTip/index.vue';

/**
 * 发送消息表单状态，接收人为用户id数组，提交时拼逗号串
 */
interface MessageSendFormState {
  /**
   * 消息标题
   */
  title?: string;

  /**
   * 消息内容
   */
  content?: string;

  /**
   * 接收人用户id集合
   */
  userIds: number[];
}

const messageFormRef = ref<FormInstance | null>(null);
const messageQuery = ref<MessageQuery>({
  pageNo: 1,
  pageSize: 30,
  type: undefined,
  title: undefined
});
const total = ref<number>(0);
const pageSizes = [30,50,100];
const messageList = ref<MessageRow[]>([]);
const messageFormVisible = ref<boolean>(false);
const messageForm = ref<MessageSendFormState>({
  title: undefined,
  content: undefined,
  userIds: []
});
const messageFormRules: FormRules<MessageSendFormState> = {
  title: [{ required: true, trigger: "blur", message: "请输入消息标题" }],
  content: [{ required: true, trigger: "blur", message: "请输入消息内容" }],
  userIds: [{ required: true, trigger: "change", message: "请选择接收人" }]
};
const messageDetailVisible = ref<boolean>(false);
const messageDetail = ref<Partial<MessageRow>>({});
const messageTypeOption = [
  {
    value: 1,
    label: '登录通知',
  },
  {
    value: 2,
    label: '流程待办通知',
  },
  {
    value: 3,
    label: '流程完结通知',
  },
  {
    value: 4,
    label: '流程驳回通知',
  },
  {
    value: 5,
    label: '流程催办通知',
  },
  {
    value: 6,
    label: '系统消息',
  }
];

handleGetMessageList();

/**
 * 删除消息
 * @param row 行数据
 * */
function handleDeleteMessage(row: Partial<MessageRow>): void {
  if (row.id === undefined) {
    return;
  }
  const messageId = row.id;
  ElMessageBox.confirm(
      '是否确定删除此消息?',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  ).then(() => {
    const data = {
      id: messageId
    };
    deleteMessageAPI(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      handleGetMessageList();
      ElMessage.success("删除消息成功");
    })
  }).catch(() => {})
}

/**
 * 打开消息详情
 * @param row 行数据
 * */
function handleViewMessage(row: Partial<MessageRow>): void {
  messageDetail.value = row;
  messageDetailVisible.value = true;
}

/**
 * 打开发送消息表单
 * */
function handleOpenSendMessageForm(): void {
  messageForm.value.title = undefined;
  messageForm.value.content = undefined;
  messageForm.value.userIds = [];
  messageFormVisible.value = true;
}

/**
 * 重置查询条件
 * */
function handleResetMessageQuery(): void {
  messageQuery.value.pageNo = 1;
  messageQuery.value.pageSize = 30;
  messageQuery.value.type = undefined;
  messageQuery.value.title = undefined;
  handleGetMessageList();
}

/**
 * 提交发送消息表单
 * */
async function handleSubmitMessageForm(): Promise<void> {
  const valid = await messageFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const data = {
    title: messageForm.value.title,
    content: messageForm.value.content,
    userIds: messageForm.value.userIds.join(","),
  };
  sendMessageAPI(data).then(res => {
    if (!isOk(res)) {
      return ;
    }
    ElMessage.success("消息发送成功");
    handleCloseMessageForm();
    handleGetMessageList();
  })
}

/**
 * 关闭发送消息表单
 * */
function handleCloseMessageForm(): void {
  messageForm.value.title = undefined;
  messageForm.value.content = undefined;
  messageForm.value.userIds = [];
  messageFormVisible.value = false;
}

/**
 * 查询列表
 */
function handleGetMessageList(): void {
  pageMessageListAPI(messageQuery.value).then(res => {
    if (!isOk(res)) {
      return;
    }
    messageList.value = res.data.rows || [];
    total.value = res.data.total;
  })
}

/**
 * 分页查询更改数量
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  messageQuery.value.pageSize = pageSize;
  handleGetMessageList();
}

/**
 * 分页查询更改页码
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  messageQuery.value.pageNo = pageNo;
  handleGetMessageList();
}

</script>

<style scoped lang="scss">
.query-filter {
  margin-bottom: $spacing-sm;
}

.query-actions {
  display: flex;
  align-items: center;
  margin-bottom: $spacing-sm;
}

.query-actions-right {
  margin-left: auto;
}
</style>
