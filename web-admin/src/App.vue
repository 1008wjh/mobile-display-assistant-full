<template>
  <div>
    <div v-if="hasError" style="padding: 60px; text-align: center;">
      <h2>页面渲染异常</h2>
      <p style="color: #999; margin: 16px 0;">请刷新重试，或联系管理员</p>
      <el-button type="primary" @click="reload">刷新页面</el-button>
    </div>
    <router-view v-else />
  </div>
</template>

<script setup>
import { ref, onErrorCaptured } from 'vue'
import { ElMessage } from 'element-plus'

const hasError = ref(false)

onErrorCaptured((err) => {
  console.error('渲染错误:', err)
  hasError.value = true
  ElMessage.error('页面渲染异常，请刷新重试')
  return false
})

function reload() {
  hasError.value = false
  window.location.reload()
}
</script>

<style>
*,
*::before,
*::after {
  box-sizing: border-box;
}

html {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Helvetica Neue", Helvetica, Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

body {
  margin: 0;
  padding: 0;
  background-color: var(--page-bg);
  color: var(--el-text-color-primary);
  font-size: var(--el-font-size-base);
  line-height: 1.5;
}

::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.12);
  border-radius: 3px;
}

::-webkit-scrollbar-thumb:hover {
  background: rgba(0, 0, 0, 0.2);
}

.el-menu--vertical::-webkit-scrollbar {
  width: 0;
}

.el-card {
  border: 1px solid var(--el-border-color-light);
  border-radius: var(--el-border-radius-base);
  box-shadow: var(--el-box-shadow);
}

.el-card__header {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
  font-weight: 600;
  font-size: var(--el-font-size-medium);
  color: var(--el-text-color-primary);
}

.el-card__body {
  padding: 20px;
}

.el-table th.el-table__cell {
  background-color: var(--table-header-bg);
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.el-table tr:hover > td.el-table__cell {
  background-color: var(--table-row-hover-bg);
}

.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell {
  background-color: var(--table-stripe-bg);
}

.el-table--striped .el-table__body tr.el-table__row--striped:hover td.el-table__cell {
  background-color: var(--table-row-hover-bg);
}

.el-pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.el-dialog {
  min-width: 500px;
  border-radius: var(--el-border-radius-base);
}

.el-dialog__header {
  padding: 20px 24px 0;
  font-weight: 600;
}

.el-dialog__body {
  padding: 20px 24px;
}

.el-dialog__footer {
  padding: 0 24px 20px;
}

.el-descriptions--border .el-descriptions__header {
  margin-bottom: 0;
}

.el-descriptions--border .el-descriptions__cell {
  padding: 12px 16px;
}

.el-descriptions--border .el-descriptions__label {
  background-color: var(--table-header-bg);
  color: var(--el-text-color-regular);
  font-weight: 500;
}

.el-button--small + .el-button--small {
  margin-left: 6px;
}

.el-tag {
  --el-tag-font-size: 12px;
}

h2 {
  font-size: 20px;
  font-weight: 600;
  color: var(--el-text-color-primary);
  margin: 0 0 20px;
  line-height: 1.4;
}

.el-empty {
  padding: 40px 0;
}

.el-switch {
  --el-switch-on-color: var(--el-color-primary);
}

.el-tabs__header {
  margin-bottom: 20px;
}

.el-tabs__item {
  font-size: var(--el-font-size-base);
  font-weight: 500;
}
</style>
