<template>
  <div>
    <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
      <h2 style="margin: 0;">通知中心</h2>
      <el-badge :value="unreadCount" :hidden="!unreadCount">
        <el-button @click="readAll" :disabled="!unreadCount">全部已读</el-button>
      </el-badge>
    </div>

    <el-card>
      <el-table :data="notifications" v-loading="loading" stripe @row-click="readOne">
        <el-table-column label="" width="40">
          <template #default="{ row }">
            <span v-if="row.status === 0" style="display: inline-block; width: 8px; height: 8px; background: #409EFF; border-radius: 50%;" />
          </template>
        </el-table-column>
        <el-table-column prop="title" label="通知标题" />
        <el-table-column prop="content" label="内容" show-overflow-tooltip />
        <el-table-column label="时间" width="180">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadNotifications"
        style="margin-top: 16px;"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getNotificationList, markRead, markReadAll, getUnreadCount } from '@/api/notifications'
import { formatDateTime } from '@/utils/format'

const notifications = ref([])
const total = ref(0)
const unreadCount = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)

onMounted(() => {
  loadNotifications()
  fetchUnreadCount()
})

async function loadNotifications() {
  loading.value = true
  try {
    const res = await getNotificationList({ page: page.value, limit: limit.value })
    notifications.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

async function fetchUnreadCount() {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data || 0
  } catch {}
}

async function readOne(row) {
  if (row.status === 0) {
    await markRead(row.id)
    row.status = 1
    fetchUnreadCount()
  }
}

async function readAll() {
  await markReadAll()
  ElMessage.success('已全部标记已读')
  fetchUnreadCount()
  loadNotifications()
}
</script>

<style scoped>
.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.unread-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  background: var(--el-color-primary);
  border-radius: 50%;
}
</style>
