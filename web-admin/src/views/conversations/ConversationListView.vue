<template>
  <div>
    <h2>会话复检</h2>
    <el-card>
      <div style="margin-bottom: 16px; display: flex; gap: 12px;">
        <el-input v-model="keyword" placeholder="搜索用户/商家/消息" style="width: 300px;" clearable @keyup.enter="search" />
        <el-button type="primary" @click="search">搜索</el-button>
      </div>

      <el-table :data="conversations" v-loading="loading" stripe @row-click="viewDetail" style="cursor: pointer;">
        <el-table-column prop="id" label="会话ID" width="80" />
        <el-table-column label="用户" width="140">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click.stop="$router.push('/users/' + (row.buyerId || row.userId))">
              {{ row.buyerName || ('用户 ' + (row.buyerId || row.userId || '--')) }}
            </el-link>
            <div v-if="row.buyerPhone" style="color: #999; font-size: 12px;">{{ row.buyerPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column label="商家" width="170">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click.stop="$router.push('/merchants/' + row.sellerId)">
              {{ row.sellerName || ('商家 ' + row.sellerId) }}
            </el-link>
            <div v-if="row.shopName" style="color: #999; font-size: 12px;">店铺：{{ row.shopName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="最后消息" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <span style="color: #666; font-size: 13px;">{{ row.lastMsg || '--' }}</span>
            <div v-if="row.messageCount" style="color: #999; font-size: 12px;">共 {{ row.messageCount }} 条消息</div>
          </template>
        </el-table-column>
        <el-table-column label="最后更新" width="170">
          <template #default="{ row }">{{ row.lastMsgTime ? formatDateTime(row.lastMsgTime) : (row.updatedAt ? formatDateTime(row.updatedAt) : '--') }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status >= 0 ? 'success' : 'danger'" size="small">
              {{ row.status >= 0 ? '正常' : '已标记违规' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadConversations"
        style="margin-top: 16px;"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getConversationList, searchConversations } from '@/api/conversations'
import { formatDateTime } from '@/utils/format'

const router = useRouter()
const conversations = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const keyword = ref('')

onMounted(() => loadConversations())

async function loadConversations() {
  loading.value = true
  try {
    const res = await getConversationList({ page: page.value, limit: limit.value })
    conversations.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

async function search() {
  if (!keyword.value) return loadConversations()
  loading.value = true
  try {
    const res = await searchConversations({ keyword: keyword.value, page: page.value, limit: limit.value })
    conversations.value = res.data.list || res.data
    total.value = res.data.total || conversations.value.length
  } catch {} finally {
    loading.value = false
  }
}

function viewDetail(row) {
  router.push('/conversations/' + row.id)
}
</script>

<style scoped>
.search-bar {
  margin-bottom: 16px;
  display: flex;
  gap: 12px;
}
</style>
