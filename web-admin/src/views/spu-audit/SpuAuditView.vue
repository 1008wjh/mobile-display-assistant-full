<template>
  <div>
    <h2>新机型审核</h2>
    <el-card>
      <div class="filter-bar">
        <el-input v-model="keyword" placeholder="搜索品牌/型号" style="width: 240px;" clearable @keyup.enter="reload" />
        <el-select v-model="statusTab" style="width: 140px; margin-left: 12px;" @change="reload">
          <el-option label="待审核" value="pending" />
          <el-option label="已认证" value="approved" />
          <el-option label="已驳回" value="rejected" />
        </el-select>
        <el-button type="primary" style="margin-left: 12px;" @click="reload">查询</el-button>
        <el-button
          v-if="statusTab === 'pending' && selectedIds.length"
          type="success"
          @click="batchApprove"
        >批量通过 ({{ selectedIds.length }})</el-button>
      </div>

      <el-table
        :data="list"
        v-loading="loading"
        stripe
        @selection-change="onSelectionChange"
      >
        <el-table-column v-if="statusTab === 'pending'" type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="categoryName" label="类目" width="100" />
        <el-table-column label="品牌型号" min-width="200">
          <template #default="{ row }">
            <div style="font-weight: 600;">{{ row.brand }} {{ row.model }}</div>
            <div v-if="row.officialPrice" style="color: #999; font-size: 12px;">官方指导价: ¥{{ row.officialPrice }}</div>
          </template>
        </el-table-column>
        <el-table-column label="提交商家" min-width="160">
          <template #default="{ row }">
            <el-link
              v-if="row.creatorId"
              type="primary"
              :underline="false"
              @click="$router.push('/merchants/' + row.creatorId)"
            >
              {{ row.creatorNickname || '商家 ' + row.creatorId }}
            </el-link>
            <span v-else>--</span>
            <div v-if="row.creatorPhone" style="color: #999; font-size: 12px;">{{ row.creatorPhone }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="offerCount" label="关联报价" width="90" align="center" />
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="viewDetail(row)">查看</el-button>
            <template v-if="statusTab === 'pending'">
              <el-button type="success" link size="small" @click="approve(row)">通过</el-button>
              <el-button type="danger" link size="small" @click="reject(row)">驳回</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="reload"
        style="margin-top: 16px;"
      />
    </el-card>

    <!-- 详情对话框 -->
    <el-dialog v-model="detailVisible" title="机型详情" width="700px">
      <div v-loading="detailLoading">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="类目">{{ currentDetail.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="品牌">{{ currentDetail.brand }}</el-descriptions-item>
          <el-descriptions-item label="型号">{{ currentDetail.model }}</el-descriptions-item>
          <el-descriptions-item label="官方指导价">¥{{ currentDetail.officialPrice || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机型图片" :span="2">
            <div v-if="officialImagesList.length" class="image-gallery">
              <el-image
                v-for="(url, idx) in officialImagesList"
                :key="idx"
                :src="url"
                :preview-src-list="officialImagesList"
                :initial-index="idx"
                fit="cover"
                style="width: 80px; height: 80px; margin-right: 8px; border-radius: 4px;"
              />
            </div>
            <span v-else style="color: #999;">暂无图片</span>
          </el-descriptions-item>
          <el-descriptions-item label="来源" :span="2">
            <template v-if="currentDetail.source === 'merchant'">
              <el-tag type="warning" size="small" style="margin-right: 8px;">商家提交</el-tag>
              <el-link
                v-if="currentDetail.creatorId"
                type="primary"
                :underline="false"
                @click="$router.push('/merchants/' + currentDetail.creatorId)"
              >
                {{ currentDetail.creatorNickname || '商家 #' + currentDetail.creatorId }}
              </el-link>
              <span v-else style="color: #999;">提交人信息已删除</span>
              <span v-if="currentDetail.creatorId" style="color: #999; font-size: 12px; margin-left: 6px;">(ID: {{ currentDetail.creatorId }})</span>
              <div v-if="currentDetail.creatorPhone" style="color: #999; font-size: 12px; margin-top: 4px;">
                联系电话：{{ currentDetail.creatorPhone }}
              </div>
            </template>
            <template v-else-if="currentDetail.source === 'system'">
              <el-tag type="info" size="small">系统预置</el-tag>
            </template>
            <template v-else-if="currentDetail.source === 'import'">
              <el-tag type="info" size="small">数据导入</el-tag>
            </template>
            <template v-else>
              <el-tag size="small">{{ currentDetail.source || '未知' }}</el-tag>
            </template>
          </el-descriptions-item>
          <el-descriptions-item label="认证状态">
            <el-tag :type="getStatusType(currentDetail.verificationStatus)" size="small">
              {{ getStatusText(currentDetail.verificationStatus) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="提交时间" :span="2">{{ currentDetail.createdAt ? formatDateTime(currentDetail.createdAt) : '--' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="dynamicAttrsList.length" style="margin-top: 16px;">
          <h4>动态参数</h4>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item v-for="item in dynamicAttrsList" :key="item.key" :label="item.key">{{ item.value }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div v-if="currentDetail.offers && currentDetail.offers.length" style="margin-top: 16px;">
          <h4>关联报价 ({{ currentDetail.offers.length }})</h4>
          <el-table :data="currentDetail.offers" size="small" border>
            <el-table-column prop="id" label="ID" width="60" />
            <el-table-column prop="sellerName" label="商家" />
            <el-table-column prop="price" label="价格" width="100">
              <template #default="{ row }">¥{{ row.price }}</template>
            </el-table-column>
            <el-table-column prop="conditionLevel" label="成色" width="80" />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="getOfferStatusType(row.status)" size="small">{{ getOfferStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <template #footer>
        <template v-if="statusTab === 'pending'">
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button type="danger" @click="reject(currentDetail)">驳回</el-button>
          <el-button type="success" @click="approve(currentDetail)">通过</el-button>
        </template>
        <el-button v-else @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getSpuPendingList, getSpuApprovedList, getSpuRejectedList,
  getSpuAuditDetail, approveSpu, rejectSpu, batchApproveSpu
} from '@/api/spuAudit'
import { formatDateTime } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const keyword = ref('')
const statusTab = ref('pending')
const selectedIds = ref([])

const detailVisible = ref(false)
const detailLoading = ref(false)
const currentDetail = ref({})

const officialImagesList = computed(() => {
  if (!currentDetail.value.officialImages) return []
  try {
    const arr = typeof currentDetail.value.officialImages === 'string'
      ? JSON.parse(currentDetail.value.officialImages)
      : currentDetail.value.officialImages
    return Array.isArray(arr) ? arr : []
  } catch {
    return []
  }
})

const dynamicAttrsList = computed(() => {
  if (!currentDetail.value.dynamicAttributes) return []
  try {
    const obj = typeof currentDetail.value.dynamicAttributes === 'string'
      ? JSON.parse(currentDetail.value.dynamicAttributes)
      : currentDetail.value.dynamicAttributes
    return Object.entries(obj).map(([key, value]) => ({ key, value }))
  } catch {
    return []
  }
})

onMounted(() => reload())

async function reload() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    if (keyword.value) params.keyword = keyword.value
    const api = statusTab.value === 'pending' ? getSpuPendingList
              : statusTab.value === 'approved' ? getSpuApprovedList
              : getSpuRejectedList
    const res = await api(params)
    list.value = res.data.list || []
    total.value = res.data.total || 0
  } catch {} finally {
    loading.value = false
  }
}

function onSelectionChange(rows) {
  selectedIds.value = rows.map(r => r.id)
}

function viewDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  currentDetail.value = row
  getSpuAuditDetail(row.id).then(res => {
    currentDetail.value = res.data
  }).catch(() => {}).finally(() => {
    detailLoading.value = false
  })
}

async function approve(row) {
  if (!row || !row.id) return
  let remark = ''
  try {
    const { value } = await ElMessageBox.prompt('可填写审核备注（选填）', '审核通过', {
      confirmButtonText: '确认通过',
      cancelButtonText: '取消',
      inputPlaceholder: '备注选填',
    })
    remark = (value || '').trim()
  } catch {
    // 用户点击取消，直接返回，不执行任何操作
    return
  }
  await approveSpu(row.id, remark)
  ElMessage.success('已审核通过')
  // 关闭详情弹窗（如当前打开）
  detailVisible.value = false
  reload()
}

async function reject(row) {
  let reason = ''
  try {
    const { value } = await ElMessageBox.prompt('请填写驳回原因', '驳回机型', {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消',
      inputType: 'textarea',
      inputValidator: val => val && val.trim() ? true : '驳回原因不能为空',
    })
    reason = value
  } catch {
    return
  }
  await rejectSpu(row.id, reason)
  ElMessage.success('已驳回')
  reload()
}

async function batchApprove() {
  if (!selectedIds.value.length) return
  try {
    await ElMessageBox.confirm(`确定批量通过 ${selectedIds.value.length} 个机型？`, '批量审核')
  } catch {
    return
  }
  await batchApproveSpu(selectedIds.value, '批量通过')
  ElMessage.success('已批量通过')
  selectedIds.value = []
  reload()
}

function getStatusText(v) {
  return v === 0 ? '待审核' : v === 1 ? '已认证' : v === 2 ? '已驳回' : '未知'
}

function getStatusType(v) {
  return v === 0 ? 'warning' : v === 1 ? 'success' : 'danger'
}

function getOfferStatusText(s) {
  return s === 1 ? '出售中' : s === 2 ? '已下架' : s === 3 ? '已售' : s === 4 ? '待审核' : s === 5 ? '已驳回' : '未知'
}

function getOfferStatusType(s) {
  return s === 1 ? 'success' : s === 4 ? 'warning' : 'danger'
}
</script>

<style scoped>
.filter-bar {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
}
.image-gallery {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
