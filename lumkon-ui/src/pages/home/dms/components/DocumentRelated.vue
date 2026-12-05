<template>
  <div class="kd-related-body">
    <div class="kd-related-card">
      <el-tabs
          v-model="relatedTab"
          class="kd-related-tabs"
      >
        <el-tab-pane
            label="我的关注"
            name="follow"
        >
          <el-table
              :data="relatedFollowDocuments"
              size="small"
              height="100%"
          >
            <el-table-column
                label="名称"
                min-width="260"
                align="left"
            >
              <template #default="scope">
                <div class="document-name-cell">
                  <DocumentIcon :ext="scope.row.ext" />
                  <el-link
                      class="document-name-link"
                      underline="never"
                      :title="scope.row.name"
                      @click="handlePreview(scope.row)"
                  >
                    {{ scope.row.name }}
                  </el-link>
                  <el-tag
                      class="document-version-tag"
                      size="small"
                      type="info"
                  >V{{ scope.row.versionNo }}</el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column
                label="所属来源"
                width="100"
                align="center"
            >
              <template #default="scope">{{ followSourceLabel(scope.row.baseType) }}</template>
            </el-table-column>
            <el-table-column
                prop="ownerName"
                label="所有者"
                width="120"
                align="center"
            />
            <el-table-column
                label="上传时间"
                width="160"
                align="center"
            >
              <template #default="scope">{{ formatDateTime(scope.row.uploadDt) }}</template>
            </el-table-column>
            <el-table-column
                label="关注时间"
                width="160"
                align="center"
            >
              <template #default="scope">{{ formatFollowTime(scope.row.followDt) }}</template>
            </el-table-column>
            <el-table-column
                label="操作"
                width="140"
                align="center"
            >
              <template #default="scope">
                <el-button
                    type="warning"
                    text
                    @click.stop="handleUnfollow(scope.row)"
                >
                  <el-icon><StarFilled /></el-icon>
                  <span style="font-size: 12px; font-weight: 400">取消关注</span>
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination
              class="kd-related-pagination"
              size="small"
              :current-page="relatedFollowQuery.pageNo"
              :page-size="relatedFollowQuery.pageSize"
              :page-sizes="[10, 20, 50]"
              :background="true"
              layout="total, sizes, prev, pager, next"
              :total="relatedFollowTotal"
              @size-change="handlePageChangeSize"
              @current-change="handlePageChangeNo"
          />
        </el-tab-pane>
        <el-tab-pane
            label="我的共享"
            name="share"
        >
          <el-table
              :data="[]"
              size="small"
              height="100%"
          >
            <el-table-column
                prop="name"
                label="名称"
                min-width="300"
            />
            <el-table-column
                label="版本"
                width="100"
                align="center"
            />
            <el-table-column
                label="共享时间"
                width="180"
                align="center"
            />
            <el-table-column
                label="操作"
                width="200"
                align="center"
            />
          </el-table>
          <el-pagination
              class="kd-related-pagination"
              size="small"
              layout="total, prev, pager, next"
              :total="0"
          />
        </el-tab-pane>
        <el-tab-pane
            label="共享给我"
            name="sharedToMe"
        >
          <el-table
              :data="[]"
              size="small"
              height="100%"
          >
            <el-table-column
                prop="name"
                label="名称"
                min-width="300"
            />
            <el-table-column
                label="版本"
                width="100"
                align="center"
            />
            <el-table-column
                label="共享时间"
                width="180"
                align="center"
            />
            <el-table-column
                label="操作"
                width="200"
                align="center"
            />
          </el-table>
          <el-pagination
              class="kd-related-pagination"
              size="small"
              layout="total, prev, pager, next"
              :total="0"
          />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageDocumentFollowListAPI, unfollowDocumentAPI, type DocumentFollowQuery, type DocumentFollowRow } from '@/api/dms/document'
import { isOk } from '@/types/api'
import DocumentIcon from '@/components/DocumentIcon/index.vue'
import { StarFilled } from '@element-plus/icons-vue'
import { followSourceLabel, formatDateTime, formatFollowTime } from '../dmsUtil'

const route = useRoute()
const router = useRouter()

// 与我相关页签，支持从工作台直接进入我的关注
const relatedTab = ref<string>(typeof route.query.tab === 'string' ? route.query.tab : 'follow')
const relatedFollowQuery = ref<DocumentFollowQuery>({ pageNo: 1, pageSize: 10 })
const relatedFollowTotal = ref<number>(0)
const relatedFollowDocuments = ref<DocumentFollowRow[]>([])

// 查询条件变化时加载我的关注
watch(relatedFollowQuery, () => {
  loadRelatedFollowDocuments()
}, { immediate: true, deep: true })

/**
 * 分页加载当前用户关注的文档列表
 */
function loadRelatedFollowDocuments(): Promise<void> {
  return pageDocumentFollowListAPI(relatedFollowQuery.value).then(res => {
    if (!isOk(res)) return
    relatedFollowDocuments.value = res.data.rows || []
    relatedFollowTotal.value = res.data.total
  })
}

/**
 * 我的关注分页页码变更
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  relatedFollowQuery.value.pageNo = pageNo
}

/**
 * 我的关注分页数量变更
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  relatedFollowQuery.value.pageSize = pageSize
  relatedFollowQuery.value.pageNo = 1
}

/**
 * 预览我的关注文档
 * @param row 关注文档行
 */
function handlePreview(row: DocumentFollowRow): void {
  if (row.docId == null) {
    return
  }
  const { href } = router.resolve({ path: '/document/preview', query: { id: row.docId } })
  window.open(href, '_blank')
}

/**
 * 取消关注并刷新我的关注列表
 * @param row 关注文档行
 */
function handleUnfollow(row: DocumentFollowRow): void {
  const docId = row.docId
  if (docId == null) {
    return
  }
  unfollowDocumentAPI({ docId }).then(res => {
    if (!isOk(res)) return
    ElMessage.success('已取消关注')
    loadRelatedFollowDocuments()
  })
}
</script>

<style scoped lang="scss">
.kd-related-body {
  display: flex;
  height: 100%;
  min-height: 0;
}

.kd-related-card {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
}

.kd-related-tabs {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;

  :deep(.el-tabs__content) {
    flex: 1;
    min-height: 0;
  }

  :deep(.el-tab-pane) {
    height: 100%;
    min-height: 0;
    display: flex;
    flex-direction: column;
  }

  :deep(.el-tab-pane) > .el-table {
    flex: 1 1 0;
    min-height: 0;
  }
}

.kd-related-pagination {
  flex: none;
  justify-content: flex-end;
  margin-top: $spacing-sm;
}

.document-name-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.document-name-link {
  min-width: 0;
  overflow: hidden;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color $transition-fast;

  :deep(.el-link__inner) {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &:hover {
    color: $color-primary;
  }
}

.document-version-tag {
  flex-shrink: 0;
  margin-left: $spacing-xs;
}
</style>