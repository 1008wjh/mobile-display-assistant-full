<template>
  <div>
    <h2>运营操作复检</h2>
    <el-card>
      <div style="margin-bottom: 16px; display: flex; gap: 12px; align-items: center;">
        <el-select v-model="actionFilter" placeholder="操作类型" clearable style="width: 180px;" @change="loadData">
          <el-option v-for="act in actionOptions" :key="act.value" :label="act.label" :value="act.value" />
        </el-select>
        <el-select v-model="recheckStatusFilter" placeholder="复检状态" clearable style="width: 140px;" @change="loadData">
          <el-option label="待复检" :value="0" />
          <el-option label="已回退" :value="1" />
          <el-option label="已修改" :value="2" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe empty-text="暂无运营操作记录">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="操作人" width="100">
          <template #default="{ row }">
            运营 {{ row.operatorId }}
          </template>
        </el-table-column>
        <el-table-column label="操作类型" width="150">
          <template #default="{ row }">
            {{ actionLabels[row.action] || row.action }}
          </template>
        </el-table-column>
        <el-table-column label="目标" width="150">
          <template #default="{ row }">
            <span>{{ targetTypeLabels[row.targetType] || row.targetType || '--' }}</span>
            <span v-if="row.targetId"> {{ row.targetId }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="detail" label="操作内容" show-overflow-tooltip min-width="160" />
        <el-table-column label="复检状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.recheckStatus === 0" size="small" type="warning">待复检</el-tag>
            <el-tag v-else-if="row.recheckStatus === 1" size="small" type="success">已回退</el-tag>
            <el-tag v-else-if="row.recheckStatus === 2" size="small" type="primary">已修改</el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column label="操作时间" width="170">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
            <el-button v-if="row.recheckStatus === 0" size="small" type="warning" @click="handleRollback(row)">回退</el-button>
            <el-button v-if="row.recheckStatus === 0" size="small" type="primary" @click="handleModify(row)">修改</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadData"
        style="margin-top: 16px;"
      />
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="操作详情" width="600px" top="5vh">
      <template v-if="detailData">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="记录ID">{{ detailData.id }}</el-descriptions-item>
          <el-descriptions-item label="操作人">运营 {{ detailData.operatorId }}</el-descriptions-item>
          <el-descriptions-item label="操作类型">{{ actionLabels[detailData.action] || detailData.action }}</el-descriptions-item>
          <el-descriptions-item label="目标类型">{{ targetTypeLabels[detailData.targetType] || detailData.targetType || '--' }}</el-descriptions-item>
          <el-descriptions-item label="目标ID">{{ detailData.targetId || '--' }}</el-descriptions-item>
          <el-descriptions-item label="操作时间">{{ detailData.createdAt ? formatDateTime(detailData.createdAt) : '--' }}</el-descriptions-item>
          <el-descriptions-item label="操作内容" :span="2">{{ detailData.detail || '--' }}</el-descriptions-item>
          <el-descriptions-item label="IP地址">{{ detailData.ipAddress || '--' }}</el-descriptions-item>
          <el-descriptions-item label="复检状态">
            <el-tag v-if="detailData.recheckStatus === 0" size="small" type="warning">待复检</el-tag>
            <el-tag v-else-if="detailData.recheckStatus === 1" size="small" type="success">已回退</el-tag>
            <el-tag v-else-if="detailData.recheckStatus === 2" size="small" type="primary">已修改</el-tag>
            <span v-else>--</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="detailData.recheckRemark" label="复检备注" :span="2">{{ detailData.recheckRemark }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

    <!-- 回退确认弹窗 -->
    <el-dialog v-model="rollbackVisible" title="确认回退操作" width="500px">
      <p style="color: #f56c6c; margin-bottom: 16px;">
        确认回退该操作？回退后会将目标恢复到操作前的状态。此操作也会被记录。
      </p>
      <el-form>
        <el-form-item label="操作内容">
          <el-tag type="info">{{ actionLabels[currentRow?.action] || currentRow?.action }}</el-tag>
          <span style="margin-left: 8px;">目标ID: {{ currentRow?.targetId }}</span>
        </el-form-item>
        <el-form-item label="回退原因">
          <el-input v-model="rollbackRemark" type="textarea" :rows="3" placeholder="请输入回退原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rollbackVisible = false">取消</el-button>
        <el-button type="warning" @click="confirmRollback" :loading="rollbackLoading">确认回退</el-button>
      </template>
    </el-dialog>

    <!-- 修改弹窗 -->
    <el-dialog v-model="modifyVisible" title="修改操作内容" width="500px">
      <el-form>
        <el-form-item label="操作类型">
          <el-tag type="info">{{ actionLabels[currentRow?.action] || currentRow?.action }}</el-tag>
          <span style="margin-left: 8px;">目标ID: {{ currentRow?.targetId }}</span>
        </el-form-item>
        <el-form-item label="原内容">
          <el-input :model-value="currentRow?.detail" type="textarea" :rows="2" disabled />
        </el-form-item>
        <el-form-item label="修改为">
          <el-input v-model="modifyNewDetail" type="textarea" :rows="3" placeholder="请输入新的操作内容（如新的拒绝原因等）" />
        </el-form-item>
        <el-form-item label="修改原因">
          <el-input v-model="modifyRemark" type="textarea" :rows="2" placeholder="请输入修改原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modifyVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmModify" :loading="modifyLoading">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRecheckList, getRecheckDetail, rollbackRecheck, modifyRecheck, getRecheckActions } from '@/api/recheck'
import { formatDateTime } from '@/utils/format'
import { ACTION_LABELS, TARGET_TYPE_LABELS } from '@/utils/constants'

const actionLabels = ACTION_LABELS
const targetTypeLabels = TARGET_TYPE_LABELS

const tableData = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const actionFilter = ref('')
const recheckStatusFilter = ref(null)
const actionOptions = ref([])

const detailVisible = ref(false)
const detailData = ref(null)

const rollbackVisible = ref(false)
const rollbackRemark = ref('')
const rollbackLoading = ref(false)

const modifyVisible = ref(false)
const modifyNewDetail = ref('')
const modifyRemark = ref('')
const modifyLoading = ref(false)

const currentRow = ref(null)

onMounted(async () => {
  await loadActionOptions()
  await loadData()
})

async function loadActionOptions() {
  try {
    const res = await getRecheckActions()
    actionOptions.value = res.data || []
  } catch {
    actionOptions.value = Object.entries(ACTION_LABELS)
      .filter(([key]) => !['login', 'login_failed', 'create_admin', 'update_admin', 'toggle_admin_status', 'reset_admin_password'].includes(key))
      .map(([value, label]) => ({ value, label }))
  }
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    if (actionFilter.value) params.action = actionFilter.value
    if (recheckStatusFilter.value !== null && recheckStatusFilter.value !== '') params.recheckStatus = recheckStatusFilter.value
    const res = await getRecheckList(params)
    tableData.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function resetFilters() {
  actionFilter.value = ''
  recheckStatusFilter.value = null
  page.value = 1
  loadData()
}

async function viewDetail(row) {
  try {
    const res = await getRecheckDetail(row.id)
    detailData.value = res.data
    detailVisible.value = true
  } catch {}
}

function handleRollback(row) {
  currentRow.value = row
  rollbackRemark.value = ''
  rollbackVisible.value = true
}

function handleModify(row) {
  currentRow.value = row
  modifyNewDetail.value = row.detail || ''
  modifyRemark.value = ''
  modifyVisible.value = true
}

async function confirmRollback() {
  if (!rollbackRemark.value) {
    ElMessage.warning('请输入回退原因')
    return
  }
  rollbackLoading.value = true
  try {
    await rollbackRecheck(currentRow.value.id, rollbackRemark.value)
    ElMessage.success('回退成功')
    rollbackVisible.value = false
    loadData()
  } catch {} finally {
    rollbackLoading.value = false
  }
}

async function confirmModify() {
  if (!modifyNewDetail.value) {
    ElMessage.warning('请输入修改后的内容')
    return
  }
  if (!modifyRemark.value) {
    ElMessage.warning('请输入修改原因')
    return
  }
  modifyLoading.value = true
  try {
    await modifyRecheck(currentRow.value.id, modifyNewDetail.value, modifyRemark.value)
    ElMessage.success('修改成功')
    modifyVisible.value = false
    loadData()
  } catch {} finally {
    modifyLoading.value = false
  }
}
</script>
