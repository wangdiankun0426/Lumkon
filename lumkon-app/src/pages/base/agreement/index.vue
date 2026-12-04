<template>
  <view
      class="agreement-container safe-area-page"
      :class="themeClass"
  >
    <PageHeader
        :title="doc ? doc.title : ''"
        @back="onClickBack"
    />

    <scroll-view
        scroll-y
        class="agreement-body"
    >
      <template v-if="doc">
        <view class="doc-meta">
          <text class="doc-desc">更新日期：{{ doc.updateDate }}　版本：{{ doc.version }}</text>
        </view>
        <view
            class="doc-section"
            v-for="(section, index) in doc.sections"
            :key="index"
        >
          <text class="section-heading">{{ section.heading }}</text>
          <text
              class="section-paragraph"
              v-for="(paragraph, pIndex) in section.paragraphs"
              :key="pIndex"
          >{{ paragraph }}</text>
        </view>
        <view class="doc-footer">
          <text class="footer-text">本文件更新日期：{{ doc.updateDate }}，自发布之日起生效。</text>
        </view>
      </template>
      <view
          v-else
          class="doc-state"
      >
        <text class="state-text">{{ loadFailed ? '协议加载失败' : '协议加载中…' }}</text>
        <text
            v-if="loadFailed"
            class="state-retry"
            @click="retryLoad"
        >点击重试</text>
      </view>
    </scroll-view>
  </view>
</template>
<script setup lang="ts">
import {computed, ref} from 'vue';
import {onLoad} from '@dcloudio/uni-app';
import {useTheme} from '@/utils/useTheme';
import PageHeader from '@/components/PageHeader/index.vue';
import {getAgreement} from '@/utils/agreement';
import type {AgreementDocDto, AgreementDto, AgreementType} from '@/api/auth/agreement';

const {themeClass} = useTheme();

const docType = ref<AgreementType>('service');
const agreement = ref<AgreementDto | null>(null);
const loadFailed = ref<boolean>(false);

const doc = computed<AgreementDocDto | null>(() => {
  if (!agreement.value) {
    return null;
  }
  return agreement.value[docType.value];
});

onLoad((options) => {
  if (options && (options.type === 'service' || options.type === 'privacy')) {
    docType.value = options.type;
  }
  loadAgreement();
});

/**
 * 拉取协议内容，失败置可重试状态
 */
function loadAgreement() {
  getAgreement().then(dto => {
    if (dto) {
      agreement.value = dto;
    } else {
      loadFailed.value = true;
    }
  });
}

/**
 * 失败后重新拉取协议，缓存已在失败时复位
 */
function retryLoad() {
  loadFailed.value = false;
  loadAgreement();
}

/**
 * 返回上一页
 */
function onClickBack() {
  uni.navigateBack();
}
</script>
<style scoped lang="scss">
.agreement-container {
  height: 100vh;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background-color: $app-page-base;
}

.agreement-body {
  flex: 1;
  /* 小程序里 scroll-view 不认 flex:1，必须补 height:0 才会被撑满 */
  height: 0;
  min-height: 0;
  box-sizing: border-box;
  padding: 32rpx 32rpx 0;
}

.doc-meta {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10rpx 0 8rpx;

  .doc-name {
    font-size: 36rpx;
    font-weight: 700;
    color: $app-text-primary;
    letter-spacing: 2rpx;
  }

  .doc-desc {
    margin-top: 16rpx;
    font-size: 22rpx;
    color: $app-text-secondary;
  }
}

.doc-section {
  margin-top: 36rpx;

  .section-heading {
    display: block;
    margin-bottom: 16rpx;
    font-size: 30rpx;
    font-weight: 700;
    color: $app-text-primary;
    line-height: 1.6;
  }

  .section-paragraph {
    display: block;
    margin-bottom: 14rpx;
    font-size: 26rpx;
    color: $app-text-primary;
    line-height: 1.8;
    text-align: justify;
  }
}

.doc-footer {
  padding: 24rpx 0;
  padding-bottom: calc(48rpx + constant(safe-area-inset-bottom));
  padding-bottom: calc(48rpx + env(safe-area-inset-bottom));

  .footer-text {
    display: block;
    font-size: 24rpx;
    color: $app-text-secondary;
    text-align: center;
  }
}

.doc-state {
  padding: 120rpx 0;
  text-align: center;
}

.state-text {
  display: block;
  font-size: 26rpx;
  color: $app-text-secondary;
}

.state-retry {
  display: block;
  margin-top: 16rpx;
  font-size: 26rpx;
  color: $app-brand;
}
</style>
