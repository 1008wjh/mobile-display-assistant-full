<template>
  <div>
    <h2>商家管理</h2>
    <el-card>
      <div style="margin-bottom: 16px; display: flex; gap: 12px;">
        <el-input v-model="keyword" placeholder="搜索商家" style="width: 300px;" clearable @keyup.enter="search" @clear="search" />
        <el-select v-model="statusFilter" placeholder="状态筛选" clearable @change="search" style="width: 140px;">
          <el-option label="正常" :value="1" />
          <el-option label="已封禁" :value="0" />
        </el-select>
      </div>
      <el-table :data="merchants" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="商家名">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="$router.push('/merchants/' + row.id)">
              {{ row.nickname }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" />
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '正常' : '已封禁' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="180">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="{ row }">
            <el-button size="small" @click="$router.push('/merchants/' + row.id)">详情</el-button>
            <el-button size="small" type="warning" @click="warnMerchant(row)">警告</el-button>
            <el-button size="small" type="danger" @click="banMerchant(row)">封禁</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadMerchants"
        style="margin-top: 16px;"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMerchantList, warnMerchant as warnMerchantApi, banMerchant as banMerchantApi } from '@/api/merchants'
import { formatDateTime } from '@/utils/format'

const merchants = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const keyword = ref('')
const statusFilter = ref(null)

onMounted(() => loadMerchants())

async function loadMerchants() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    if (keyword.value) params.keyword = keyword.value
    if (statusFilter.value !== null && statusFilter.value !== '') params.status = statusFilter.value
    const res = await getMerchantList(params)
    merchants.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  loadMerchants()
}

function warnMerchant(row) {
  ElMessageBox.prompt('请输入警告原因', '警告商家', {
    confirmButtonText: '确认警告',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await warnMerchantApi(row.id, value)
    ElMessage.success('已警告')
    loadMerchants()
  }).catch(() => {})
}

function banMerchant(row) {
  ElMessageBox.prompt('请输入封禁原因', '封禁商家', {
    confirmButtonText: '确认封禁',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await banMerchantApi(row.id, value)
    ElMessage.success('已封禁')
    loadMerchants()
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
