<template>
  <div>
    <h2>入驻申请审核</h2>
    <el-card>
      <div style="margin-bottom: 16px;">
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 160px;" @change="loadApplications">
          <el-option label="全部" value="" />
          <el-option label="待审核" :value="1" />
          <el-option label="已通过" :value="2" />
          <el-option label="已拒绝" :value="3" />
        </el-select>
        <el-button type="primary" style="margin-left: 12px;" @click="batchApprove" :disabled="!selectedIds.length">
          批量通过 ({{ selectedIds.length }})
        </el-button>
      </div>
      <el-table :data="applications" v-loading="loading" stripe @selection-change="onSelect">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="shopName" label="店铺名" />
        <el-table-column label="联系电话">
          <template #default="{ row }">{{ row.contactPhone || row.phone || '--' }}</template>
        </el-table-column>
        <el-table-column label="状态">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'warning' : row.status === 2 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '待审核' : row.status === 2 ? '已通过' : '已拒绝' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="申请时间" width="180">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
            <el-button size="small" type="success" @click="approve(row)">通过</el-button>
            <el-button size="small" type="danger" @click="reject(row)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadApplications"
        style="margin-top: 16px;"
      />
    </el-card>

    <el-dialog v-model="detailVisible" title="申请详情" width="640px" top="5vh">
      <template v-if="detailData">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="申请ID">{{ detailData.id }}</el-descriptions-item>
          <el-descriptions-item label="用户ID">{{ detailData.userId }}</el-descriptions-item>
          <el-descriptions-item label="申请类型">
            <el-tag size="small" :type="detailData.type === 'initial' ? 'primary' : 'warning'">
              {{ detailData.type === 'initial' ? '入驻申请' : '信息修改' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="detailData.status === 1 ? 'warning' : detailData.status === 2 ? 'success' : 'danger'">
              {{ detailData.status === 1 ? '待审核' : detailData.status === 2 ? '已通过' : '已拒绝' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="店铺名称" :span="2">{{ detailData.shopName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detailData.contactName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ detailData.contactPhone || '--' }}</el-descriptions-item>
          <el-descriptions-item label="营业开始时间">{{ detailData.openTime || '--' }}</el-descriptions-item>
          <el-descriptions-item label="营业结束时间">{{ detailData.closeTime || '--' }}</el-descriptions-item>
          <el-descriptions-item label="店铺地址" :span="2">{{ detailData.address || '--' }}</el-descriptions-item>
          <el-descriptions-item label="店铺描述" :span="2">{{ detailData.description || '--' }}</el-descriptions-item>
          <el-descriptions-item v-if="detailData.logo" label="店铺Logo" :span="2">
            <el-image :src="detailData.logo" style="width: 100px; height: 100px; border-radius: 4px;" fit="cover">
              <template #error><span>暂无图片</span></template>
            </el-image>
          </el-descriptions-item>
          <el-descriptions-item v-if="detailData.licenseImage" label="营业执照" :span="2">
            <el-image :src="detailData.licenseImage" style="width: 200px; height: 140px; border-radius: 4px;" fit="cover">
              <template #error><span>暂无图片</span></template>
            </el-image>
          </el-descriptions-item>
          <el-descriptions-item v-if="detailData.rejectReason" label="拒绝原因" :span="2">
            <span style="color: #f56c6c;">{{ detailData.rejectReason }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="申请时间" :span="2">{{ detailData.createdAt ? formatDateTime(detailData.createdAt) : '--' }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getApplicationList, getApplicationDetail, approveApplication, rejectApplication, batchApproveApplications } from '@/api/merchants'
import { formatDateTime } from '@/utils/format'

const applications = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const statusFilter = ref('')
const selectedIds = ref([])
const detailVisible = ref(false)
const detailData = ref(null)

onMounted(() => loadApplications())

function onSelect(rows) {
  selectedIds.value = rows.map(r => r.id)
}

async function loadApplications() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    if (statusFilter.value !== '') params.status = statusFilter.value
    const res = await getApplicationList(params)
    applications.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function approve(row) {
  ElMessageBox.confirm(`确认通过商家"${row.shopName}"的入驻申请？`, '确认通过', { type: 'success' }).then(async () => {
    await approveApplication(row.id)
    ElMessage.success('已通过')
    loadApplications()
  }).catch(() => {})
}

function reject(row) {
  ElMessageBox.prompt('请输入拒绝原因', '审核拒绝', {
    confirmButtonText: '确认拒绝',
    inputType: 'textarea',
    inputValidator: val => val ? true : '拒绝原因不能为空'
  }).then(async ({ value }) => {
    await rejectApplication(row.id, value)
    ElMessage.success('已拒绝')
    loadApplications()
  }).catch(() => {})
}

async function viewDetail(row) {
  try {
    const res = await getApplicationDetail(row.id)
    detailData.value = res.data
    detailVisible.value = true
  } catch {}
}

async function batchApprove() {
  if (!selectedIds.value.length) {
    ElMessage.warning('请选择申请')
    return
  }
  try {
    await ElMessageBox.confirm(`确认批量通过 ${selectedIds.value.length} 个申请？`, '批量操作确认', { confirmButtonText: '确认', cancelButtonText: '取消', type: 'success' })
    await batchApproveApplications(selectedIds.value)
    ElMessage.success('批量通过成功')
    selectedIds.value = []
    loadApplications()
  } catch {}
}
</script>

<style scoped>
.filter-bar {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
}
</style>
