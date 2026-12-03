<template>
  <document-page library :owner-id="userId" :tenant-id="tenantId" />
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useGetter } from '@/store/typed';
import DocumentPage from '@/views/dms/document/index.vue';

const userInfoGetter = useGetter('user/getUserInfo');

// 当前登录用户id，作为个人库的归属对象
const userId = computed<number | undefined>(() => userInfoGetter.value?.id);

// 当前租户id，作为共享库的归属对象
const tenantId = computed<number | undefined>(() => userInfoGetter.value?.currentTenantId);
</script>