<template>
  <div class="notify-config">
    <el-divider>通知配置</el-divider>
    <el-form-item label="标题">
      <var-field
          clearable
          v-model="form.config.titleCode"
          placeholder="点击选择变量"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="内容">
      <var-field
          clearable
          v-model="form.config.contentCode"
          textarea
          :rows="10"
          placeholder="支持变量，点击 {x} 插入"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="接收人">
      <var-field
          clearable
          v-model="form.config.userCode"
          placeholder="点击选择变量"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="所属对象">
      <var-field
          clearable
          v-model="form.config.refCode"
          placeholder="点击选择变量"
          @change="emit('update')"
      />
    </el-form-item>
  </div>
</template>

<script setup lang="ts">
import VarField from '../var/VarField.vue'
import type { WfFormModel } from '../nodes/index'

const props = defineProps<{ form: WfFormModel }>()
const emit = defineEmits<{ update: [] }>()
</script>
