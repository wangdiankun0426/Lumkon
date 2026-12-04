<template>
  <div class="agreement-page">
    <div class="agreement-body">
      <template v-if="doc">
        <div class="doc-meta">
          <h1 class="doc-name">{{ doc.title }}</h1>
          <div class="doc-desc">更新日期：{{ doc.updateDate }}　版本：{{ doc.version }}</div>
        </div>
        <div
            v-for="(section, index) in doc.sections"
            :key="index"
            class="doc-section"
        >
          <h2 class="section-heading">{{ section.heading }}</h2>
          <p
              v-for="(paragraph, pIndex) in section.paragraphs"
              :key="pIndex"
              class="section-paragraph"
          >{{ paragraph }}</p>
        </div>
        <div class="doc-footer">本文件更新日期：{{ doc.updateDate }}，自发布之日起生效。</div>
      </template>
      <div
          v-else
          class="doc-state"
      >
        <p class="state-text">{{ loadFailed ? '协议加载失败' : '协议加载中…' }}</p>
        <el-button
            v-if="loadFailed"
            type="primary"
            link
            @click="retryLoad"
        >点击重试</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getAgreement } from '@/utils/agreement'
import type { AgreementDocDto, AgreementDto } from '@/api/manage/auth/agreement'

const route = useRoute()

const agreement = ref<AgreementDto | null>(null)
const loadFailed = ref<boolean>(false)

const doc = computed<AgreementDocDto | null>(() => {
  if (!agreement.value) {
    return null
  }
  return route.query.type === 'privacy' ? agreement.value.privacy : agreement.value.service
})

loadAgreement()

/**
 * 拉取协议内容，失败置可重试状态
 */
function loadAgreement(): void {
  getAgreement().then(dto => {
    if (dto) {
      agreement.value = dto
    } else {
      loadFailed.value = true
    }
  })
}

/**
 * 失败后重新拉取协议，缓存已在失败时复位
 */
function retryLoad(): void {
  loadFailed.value = false
  loadAgreement()
}
</script>

<style scoped lang="scss">
.agreement-page {
  height: 100vh;
  overflow-y: auto;
  background-color: $bg-card;
}

.agreement-body {
  width: 100%;
  max-width: 860px;
  margin: 0 auto;
  padding: 48px $spacing-md $spacing-xl;
  box-sizing: border-box;
}

.doc-meta {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: $spacing-md 0;
}

.doc-name {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 1px;
  color: $color-text-primary;
}

.doc-desc {
  margin-top: $spacing-sm;
  font-size: 13px;
  color: $color-text-secondary;
}

.doc-section {
  margin-top: $spacing-lg;
}

.section-heading {
  margin: 0 0 $spacing-sm;
  font-size: 16px;
  font-weight: 700;
  line-height: $line-height-base;
  color: $color-text-primary;
}

.section-paragraph {
  margin: 0 0 $spacing-sm;
  font-size: 14px;
  line-height: 1.9;
  text-align: justify;
  color: $color-text-primary;
}

.doc-footer {
  padding: $spacing-lg 0;
  font-size: 13px;
  text-align: center;
  color: $color-text-secondary;
}

.doc-state {
  padding: $spacing-xl 0;
  text-align: center;
}

.state-text {
  margin: 0;
  font-size: 14px;
  color: $color-text-secondary;
}
</style>
