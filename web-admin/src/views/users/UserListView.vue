<template>
  <div>
    <h2>用户管理</h2>
    <el-card>
      <div style="margin-bottom: 16px; display: flex; gap: 12px; flex-wrap: wrap;">
        <el-input v-model="keyword" placeholder="搜索昵称/手机号/微信OpenID" style="width: 280px;" clearable @keyup.enter="search" @clear="search" />
        <el-select v-model="statusFilter" placeholder="状态筛选" clearable @change="search" style="width: 130px;">
          <el-option label="正常" :value="1" />
          <el-option label="已封禁" :value="0" />
        </el-select>
        <el-select v-model="roleFilter" placeholder="角色筛选" clearable @change="search" style="width: 130px;">
          <el-option label="普通用户" value="user" />
          <el-option label="商家" value="merchant" />
          <el-option label="管理员" value="admin" />
        </el-select>
      </div>
      <el-table :data="users" v-loading="loading" stripe>
        <el-table-column label="ID" width="60">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="$router.push('/users/' + row.id)">{{ row.id }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="头像" width="60">
          <template #default="{ row }">
            <el-avatar :src="row.avatar" :size="32" v-if="row.avatar">{{ (row.nickname || '?').slice(0, 1) }}</el-avatar>
            <el-avatar :size="32" v-else>{{ (row.nickname || '?').slice(0, 1) }}</el-avatar>
          </template>
        </el-table-column>
        <el-table-column label="昵称" min-width="120">
          <template #default="{ row }">
            <div style="font-weight: 500;">{{ row.nickname || '--' }}</div>
            <div v-if="row.shopName" style="color: #999; font-size: 12px;">店铺：{{ row.shopName }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '--' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="row.role === 'merchant' ? 'warning' : (row.role === 'admin' ? 'danger' : 'info')" size="small">
              {{ roleText(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '正常' : '已封禁' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="数据" width="200">
          <template #default="{ row }">
            <div style="font-size: 12px; color: #666;">会话 {{ row.conversationCount || 0 }}</div>
            <div style="font-size: 12px; color: #666;">上架 {{ row.sellPhoneCount || 0 }} · 买入 {{ row.buyOrderCount || 0 }}</div>
            <div v-if="row.punishmentCount > 0" style="font-size: 12px; color: #f56c6c;">处罚 {{ row.punishmentCount }} 次</div>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="$router.push('/users/' + row.id)">详情</el-button>
            <el-button size="small" type="warning" @click="warnUser(row)" :disabled="row.role === 'admin'">警告</el-button>
            <el-button size="small" type="danger" @click="banUser(row)" :disabled="row.status === 0 || row.role === 'admin'">封禁</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadUsers"
        style="margin-top: 16px;"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserList, warnUser as warnUserApi, banUser as banUserApi } from '@/api/users'
import { formatDateTime } from '@/utils/format'

const users = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const keyword = ref('')
const statusFilter = ref(null)
const roleFilter = ref(null)

onMounted(() => loadUsers())

async function loadUsers() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    if (keyword.value) params.keyword = keyword.value
    if (statusFilter.value !== null && statusFilter.value !== '') params.status = statusFilter.value
    if (roleFilter.value) params.role = roleFilter.value
    const res = await getUserList(params)
    users.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  loadUsers()
}

function roleText(role) {
  if (role === 'merchant') return '商家'
  if (role === 'admin') return '管理员'
  return '普通用户'
}

function warnUser(row) {
  ElMessageBox.prompt('请输入警告原因', '警告用户', {
    confirmButtonText: '确认警告',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await warnUserApi(row.id, value)
    ElMessage.success('已警告')
    loadUsers()
  }).catch(() => {})
}

function banUser(row) {
  ElMessageBox.prompt('请输入封禁原因', '封禁用户', {
    confirmButtonText: '确认封禁',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await banUserApi(row.id, value)
    ElMessage.success('已封禁')
    loadUsers()
  }).catch(() => {})
}
</script>

<style scoped>
.search-bar {
  margin-bottom: 16px;
  display: flex;
  gap: 12px;
}
</style>
