<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="flow-header">
      <div class="flow-header-left">
        <div class="flow-header-title">
          流程申请
        </div>
        <div class="flow-header-subtitle">浏览流程模板并发起新流程</div>
      </div>
      <div class="flow-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索流程模板名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
      </div>
    </div>

    <!-- 流程模板卡片网格 -->
    <div
        class="flow-grid info-card-grid"
        v-if="templateList.length"
    >
      <info-card
          v-for="item in templateList"
          :key="item.id"
          :icon="FlowApplication"
          :title="item.name"
          :description="item.remark"
          :actions="cardActions(item)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的流程模板' : '暂无流程模板'"
        :image-size="120"
    />

    <!-- 分页 -->
    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
    />

    <!-- 流程发起抽屉 -->
    <flow-apply-drawer
        v-model="applyVisible"
        :template-id="applyTemplateId"
    />
  </div>
</template>

<script setup lang="ts">
import {ref, watch, onMounted, onBeforeUnmount} from 'vue';
import {
  pageTemplateListAPI,
  favoriteTemplateAPI,
  unfavoriteTemplateAPI,
  type FlowTemplateResult,
  type FlowTemplateQuery,
} from '@/api/flow/template';
import { ElMessage } from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowApplyDrawer from '@/components/FlowApplyDrawer/index.vue';
import InfoCard from '@/components/InfoCard/index.vue';
import { useRoute } from 'vue-router';
import FlowApplication from "@/assets/icons/flowApplication.vue";

const route = useRoute();

const templateList = ref<FlowTemplateResult[]>([]);
const total = ref<number>(0);
const pageSizes = [10, 30, 50];
const keyword = ref<string>('');
// 分页查询条件
const query = ref({
  pageNo: 1,
  pageSize: 10,
});

// 流程发起抽屉
const applyVisible = ref<boolean>(false);
const applyTemplateId = ref<number | undefined>(undefined);

let searchTimer: ReturnType<typeof setTimeout> | undefined;

onMounted(() => {
  loadTemplateList();
  const templateId = route.query.templateId;
  if (templateId) {
    handleOpenTemplate(Number(templateId));
  }
});

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
});

/**
 * 名称搜索防抖，300ms 后回到第一页并重新查询
 */
watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1;
    loadTemplateList();
  }, 300);
});

/**
 * 分页查询流程模板列表，携带名称关键字
 */
function loadTemplateList(): void {
  const params: FlowTemplateQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
    status: 1,
  }
  if (keyword.value) {
    params.name = keyword.value;
  }
  pageTemplateListAPI(params).then(res => {
    if (isOk(res) && res.data) {
      templateList.value = res.data.rows || [];
      total.value = res.data.total || 0;
    }
  });
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size;
  query.value.pageNo = 1;
  loadTemplateList();
}

/**
 * 切换页码重新查询
 * @param pageNo
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo;
  loadTemplateList();
}

/**
 * 卡片底部工具栏按钮
 * @param item
 */
function cardActions(item: FlowTemplateResult): { key: string; label: string; icon: string; perms?: string[]; onClick: () => void }[] {
  const templateId = item.id;
  const favorited = item.favorite === true;
  const actions: { key: string; label: string; icon: string; perms?: string[]; onClick: () => void }[] = [
    { key: 'apply', label: '申请', icon: 'CirclePlus', perms: ['flow:instance:create'], onClick: () => handleOpenTemplate(item.id) }
  ];
  if (templateId != null) {
    actions.push({
      key: 'favorite',
      label: favorited ? '已收藏' : '收藏',
      icon: favorited ? 'StarFilled' : 'Star',
      onClick: () => handleToggleFavorite(item)
    });
  }
  return actions;
}

/**
 * 切换流程模板收藏状态
 * @param item 流程模板
 */
function handleToggleFavorite(item: FlowTemplateResult): void {
  const templateId = item.id;
  if (templateId == null) {
    return;
  }
  const favorited = item.favorite === true;
  const api = favorited ? unfavoriteTemplateAPI : favoriteTemplateAPI;
  api({ templateId }).then(res => {
    if (!isOk(res)) {
      return;
    }
    item.favorite = !favorited;
    ElMessage.success(favorited ? '已取消收藏' : '收藏成功');
  });
}

/**
 * 打开流程模板发起申请
 * @param id
 */
function handleOpenTemplate(id?: number): void {
  if (id == null) {
    return;
  }
  applyTemplateId.value = id;
  applyVisible.value = true;
}

</script>

<style scoped lang="scss">
.flow-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.flow-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.flow-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.flow-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.flow-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.flow-grid {
  height: calc(100vh - #{$nav-height} - 172px);
  overflow-y: auto;
  padding-top: 3px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.empty-grid {
  height: calc(100vh - #{$nav-height} - 178px);
}


</style>
