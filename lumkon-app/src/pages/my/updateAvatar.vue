<template>
  <view
      class="safe-area-page"
      :class="themeClass"
  >
    <PageHeader
        title="修改头像"
        @back="onClickLeft"
    />

    <view class="update-avatar-form">
      <up-form>
        <up-form-item
            label-width="100px"
            label="头像"
        >
          <UserAvatar
              type="user"
              :userId="userInfo.id"
              :name="userInfo.name"
              :size="80"
          ></UserAvatar>
        </up-form-item>
        <up-form-item
            label-width="100px"
            label="新头像"
        >
          <up-upload
              useBeforeRead
              @beforeRead="beforeRead"
              @afterRead="uploadAvatar"
              accept="image"
          ></up-upload>
        </up-form-item>
      </up-form>
    </view>
  </view>
</template>
<script setup lang="ts">
import {uploadAvatarAPI} from "@/api/sys/user";
import type {ApiResult} from "@/types/api";
import {computed} from "vue";
import {toast} from "uview-plus";
import {useTheme} from "@/utils/useTheme";
import {useGetter} from "@/store/typed";
import type {UserInfo} from "@/types/user";
import UserAvatar from "@/components/UserAvatar/index.vue"
import PageHeader from "@/components/PageHeader/index.vue";

const {themeClass} = useTheme();

const userInfoGetter = useGetter("user/getUserInfo");
// 空对象兜底，未登录时头像组件按默认样式渲染
const userInfo = computed(() => userInfoGetter.value || ({} as UserInfo));

/**
 * up-upload 回传的文件项，H5 带 url 与 type，小程序带 path
 */
interface UploadReadFile {
  /**
   * 文件对象
   */
  file: {
    /**
     * H5 临时访问地址
     */
    url?: string;

    /**
     * 本地文件路径
     */
    path?: string;

    /**
     * 文件 MIME 类型
     */
    type?: string;
  };
}

/**
 * 返回
 */
function onClickLeft() {
  uni.navigateBack();
}

/**
 * 上传头像
 * @param file 选中的文件项
 */
function uploadAvatar(file: UploadReadFile): void {
  // 获取文件路径
  let filePath = '';
  // #ifdef H5
  filePath = file.file.url || file.file.path || '';
  // #endif
  // #ifdef MP-WEIXIN
  filePath = file.file.path || '';
  // #endif

  uploadAvatarAPI(filePath).then(res => {
    if (res.code !== 200) {
      return;
    }
    toast("头像修改成功");
  }).catch((err: ApiResult<null>) => {
    toast(err.message || "上传失败");
  });
}

/**
 * 上传前校验图片格式
 * @param file 选中的文件项
 * @returns 是否允许上传
 */
function beforeRead(file: UploadReadFile): boolean {
  // #ifdef H5
  const type = file.file.type;
  if (type !== 'image/png' && type !== 'image/jpeg') {
    toast("请上传PNG/JPG格式的图片");
    return false;
  }
  // #endif
  return true;
}
</script>
<style scoped lang="scss">
.update-avatar-form {
  padding-top: 50px;
  width: 90%;
  margin: auto;
}
</style>
