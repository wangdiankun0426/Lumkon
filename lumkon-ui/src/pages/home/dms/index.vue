<template>
  <document-page personal :owner-id="userId" />
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useGetter } from '@/store/typed';
import DocumentPage from '@/views/dms/document/index.vue';

const userInfoGetter = useGetter('user/getUserInfo');

// 当前登录用户id，作为个人资料库的归属对象
const userId = computed<number | undefined>(() => userInfoGetter.value?.id);
</script>