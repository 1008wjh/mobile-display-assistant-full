<template>
  <div>
    <h2>商品审核</h2>
    <el-card>
      <el-tabs v-model="activeTab" @tab-change="loadData">
        <el-tab-pane label="待审核" name="pending" />
        <el-tab-pane label="已上架" name="listed" />
      </el-tabs>

      <div v-if="activeTab === 'pending'" style="margin-bottom: 16px;">
        <el-button type="primary" @click="batchApprove" :disabled="!selectedIds.length">
          批量通过 ({{ selectedIds.length }})
        </el-button>
        <el-button type="danger" @click="batchForceOffline" :disabled="!selectedIds.length">
          批量强制下架 ({{ selectedIds.length }})
        </el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" stripe @selection-change="onSelect">
        <el-table-column type="selection" v-if="activeTab === 'pending'" width="50" />
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column label="图片" width="70" align="center">
          <template #default="{ row }">
            <el-image
              v-if="getFirstImage(row)"
              :src="getFirstImage(row)"
              style="width: 40px; height: 40px; border-radius: 4px;"
              fit="cover"
            >
              <template #error><span style="font-size: 12px; color: #ccc;">无图</span></template>
            </el-image>
            <span v-else style="font-size: 12px; color: #ccc;">--</span>
          </template>
        </el-table-column>
        <el-table-column label="商品名" show-overflow-tooltip min-width="160">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="viewDetail(row)">{{ row.title || row.phoneName || row.customName || '--' }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="商家" show-overflow-tooltip>
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="$router.push('/merchants/' + row.merchantId)">
              {{ row.merchantName || ('商家 ' + row.merchantId) }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="price" label="报价" width="100">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="250">
          <template #default="{ row }">
            <template v-if="activeTab === 'pending'">
              <el-button size="small" type="success" @click="approve(row)">通过</el-button>
              <el-button size="small" type="danger" @click="openReject(row)">拒绝</el-button>
            </template>
            <el-button v-if="activeTab === 'listed'" size="small" type="warning" @click="openForceOffline(row)">强制下架</el-button>
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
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

    <el-dialog v-model="detailVisible" title="商品详情" width="720px" top="5vh">
      <template v-if="detailData">
        <div style="display: flex; gap: 20px;">
          <div style="flex-shrink: 0;">
            <template v-if="detailImages.length">
              <el-image
                :src="detailImages[currentImageIndex]"
                style="width: 200px; height: 200px; border-radius: 8px; border: 1px solid #eee;"
                fit="cover"
              >
                <template #error>
                  <div style="width: 200px; height: 200px; background: #f5f5f5; display: flex; align-items: center; justify-content: center; color: #ccc; border-radius: 8px;">暂无图片</div>
                </template>
              </el-image>
              <div v-if="detailImages.length > 1" style="text-align: center; margin-top: 8px;">
                <el-button size="small" :disabled="currentImageIndex === 0" @click="currentImageIndex--">‹</el-button>
                <span style="margin: 0 8px; font-size: 12px;">{{ currentImageIndex + 1 }}/{{ detailImages.length }}</span>
                <el-button size="small" :disabled="currentImageIndex === detailImages.length - 1" @click="currentImageIndex++">›</el-button>
              </div>
            </template>
            <div v-else style="width: 200px; height: 200px; background: #f5f5f5; display: flex; align-items: center; justify-content: center; color: #ccc; border-radius: 8px;">暂无图片</div>
          </div>
          <div style="flex: 1;">
            <h3 style="margin: 0 0 12px;">{{ detailData.title || detailData.phoneName || detailData.model || detailData.customName || '未命名商品' }}</h3>
            <div style="display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 12px;">
              <el-tag v-if="detailData.brand" size="small">{{ detailData.brand }}</el-tag>
              <el-tag v-if="detailData.model" size="small" type="info">{{ detailData.model }}</el-tag>
              <el-tag v-if="detailData.color" size="small">{{ detailData.color }}</el-tag>
              <el-tag v-if="detailData.ram" size="small">{{ detailData.ram }}</el-tag>
              <el-tag v-if="detailData.rom" size="small">{{ detailData.rom }}</el-tag>
            </div>
            <div style="font-size: 24px; font-weight: bold; color: #f56c6c; margin-bottom: 8px;">¥{{ detailData.price }}</div>
            <div style="color: #999; font-size: 13px;">
              <span v-if="detailData.conditionLevel != null">成色：{{ conditionLevelText(detailData.conditionLevel) }}</span>
              <span v-if="detailData.stock != null"> | 库存：{{ detailData.stock }}</span>
            </div>
            <div v-if="detailData.conditionDesc" style="color: #999; font-size: 12px; margin-top: 4px;">{{ detailData.conditionDesc }}</div>
          </div>
        </div>

        <el-divider />

        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="商品ID">{{ detailData.id }}</el-descriptions-item>
          <el-descriptions-item label="商家">
            <el-link type="primary" :underline="false" @click="$router.push('/merchants/' + (detailData.merchantId || detailData.sellerId))">
              {{ detailData.merchantName || ('商家 ' + (detailData.merchantId || detailData.sellerId)) }}
            </el-link>
          </el-descriptions-item>
          <el-descriptions-item label="品牌">{{ detailData.brand || '--' }}</el-descriptions-item>
          <el-descriptions-item label="颜色">{{ detailData.color || '--' }}</el-descriptions-item>
          <el-descriptions-item label="运行内存">{{ detailData.ram || '--' }}</el-descriptions-item>
          <el-descriptions-item label="存储容量">{{ detailData.rom || '--' }}</el-descriptions-item>
          <el-descriptions-item label="新机参考价">{{ detailData.originalPrice ? '¥' + detailData.originalPrice : '--' }}</el-descriptions-item>
          <el-descriptions-item label="成色">{{ conditionLevelText(detailData.conditionLevel) }}</el-descriptions-item>
          <el-descriptions-item label="电池健康度">{{ detailData.batteryHealth != null ? detailData.batteryHealth + '%' : '--' }}</el-descriptions-item>
          <el-descriptions-item label="屏幕状况">{{ detailData.screenCondition || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机身状况">{{ detailData.bodyCondition || '--' }}</el-descriptions-item>
          <el-descriptions-item label="网络类型">{{ detailData.networkType || '--' }}</el-descriptions-item>
          <el-descriptions-item label="保修状态">{{ detailData.warrantyStatus || '--' }}</el-descriptions-item>
          <el-descriptions-item label="配件清单" :span="2">{{ detailData.accessories || '--' }}</el-descriptions-item>
          <el-descriptions-item label="维修历史" :span="2">{{ detailData.repairHistory || '--' }}</el-descriptions-item>
          <el-descriptions-item label="提交次数">{{ detailData.submitCount != null ? detailData.submitCount : '--' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="detailData.status === 1 ? 'success' : detailData.status === 4 ? 'warning' : 'danger'">
              {{ detailData.statusText || (detailData.status === 1 ? '已上架' : detailData.status === 4 ? '待审核' : detailData.status === 5 ? '已拒绝' : detailData.status === 6 ? '已下架' : '未知') }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间" :span="2">{{ detailData.createdAt ? formatDateTime(detailData.createdAt) : '--' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间" :span="2">{{ detailData.updatedAt ? formatDateTime(detailData.updatedAt) : '--' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="detailData.description" style="margin-top: 16px;">
          <strong style="font-size: 14px;">商品描述</strong>
          <p style="margin: 8px 0 0; color: #666; line-height: 1.6; white-space: pre-wrap;">{{ detailData.description }}</p>
        </div>

        <div v-if="detailData.rejectReason" style="margin-top: 16px; padding: 12px; background: #fef0f0; border-radius: 4px;">
          <strong style="color: #f56c6c;">拒绝原因</strong>
          <p style="margin: 4px 0 0; color: #f56c6c;">{{ detailData.rejectReason }}</p>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPendingList, getListedList, approvePhone, rejectPhone, forceOffline, batchApprovePhones, batchForceOfflinePhones, getPhoneDetail } from '@/api/audit'
import { formatDateTime } from '@/utils/format'

const CONDITION_MAP = { 1: '全新未拆封', 2: '几乎全新', 3: '轻微使用痕迹', 4: '明显使用痕迹', 5: '功能正常有瑕疵' }

function getFirstImage(row) {
  if (row.image) return row.image
  if (row.images) {
    try {
      const arr = typeof row.images === 'string' ? JSON.parse(row.images) : row.images
      if (Array.isArray(arr) && arr.length) return arr[0]
    } catch {}
  }
  return null
}

function conditionLevelText(level) {
  return level != null ? (CONDITION_MAP[level] || '--') : '--'
}

const activeTab = ref('pending')
const tableData = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const selectedIds = ref([])
const detailVisible = ref(false)
const detailData = ref(null)
const currentImageIndex = ref(0)

const detailImages = computed(() => {
  if (!detailData.value) return []
  const raw = detailData.value.images
  if (!raw) return []
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(arr) ? arr.filter(Boolean) : []
  } catch {
    return typeof raw === 'string' && raw.startsWith('http') ? [raw] : []
  }
})

onMounted(() => loadData())

function onSelect(rows) {
  selectedIds.value = rows.map(r => r.id)
}

async function loadData() {
  loading.value = true
  try {
    const params = { page: page.value, limit: limit.value }
    const res = activeTab.value === 'pending'
      ? await getPendingList(params)
      : await getListedList(params)
    tableData.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function approve(row) {
  ElMessageBox.confirm('确认通过该商品？', '确认通过', { type: 'success' }).then(async () => {
    await approvePhone(row.id)
    ElMessage.success('已通过')
    loadData()
  }).catch(() => {})
}

function openReject(row) {
  ElMessageBox.prompt('请输入拒绝原因', '审核拒绝', {
    confirmButtonText: '确认拒绝',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await rejectPhone(row.id, value)
    ElMessage.success('已拒绝')
    loadData()
  }).catch(() => {})
}

function openForceOffline(row) {
  ElMessageBox.prompt('请输入下架原因', '强制下架', {
    confirmButtonText: '确认下架',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空',
    beforeClose: async (action, instance, done) => {
      if (action === 'confirm') {
        try {
          await ElMessageBox.confirm('确定强制下架该商品？此操作不可逆', '二次确认', { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' })
          done()
        } catch { done(false) }
      } else {
        done()
      }
    }
  }).then(async ({ value }) => {
    await forceOffline(row.id, value)
    ElMessage.success('已下架')
    loadData()
  }).catch(() => {})
}

async function batchApprove() {
  if (!selectedIds.value.length) { ElMessage.warning('请选择商品'); return }
  try {
    await ElMessageBox.confirm(`确认批量通过 ${selectedIds.value.length} 个商品？`, '批量操作确认', { confirmButtonText: '确认', cancelButtonText: '取消', type: 'success' })
    await batchApprovePhones(selectedIds.value)
    ElMessage.success('批量通过成功')
    selectedIds.value = []
    loadData()
  } catch {}
}

async function batchForceOffline() {
  if (!selectedIds.value.length) { ElMessage.warning('请选择商品'); return }
  ElMessageBox.prompt('请输入下架原因', '批量强制下架', {
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await batchForceOfflinePhones(selectedIds.value, value)
    ElMessage.success('批量下架成功')
    selectedIds.value = []
    loadData()
  }).catch(() => {})
}

async function viewDetail(row) {
  try {
    const res = await getPhoneDetail(row.id)
    detailData.value = res.data
    currentImageIndex.value = 0
    detailVisible.value = true
  } catch {}
}
</script>

<style scoped>
.filter-bar {
  margin-bottom: 16px;
}

.product-image {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.dialog-image-container {
  width: 200px;
  height: 200px;
  border-radius: 8px;
  border: 1px solid var(--el-border-color);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.dialog-image-nav {
  text-align: center;
  margin-top: 8px;
}

.dialog-product-info {
  flex: 1;
}

.dialog-product-title {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
}

.dialog-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.dialog-price {
  font-size: 24px;
  font-weight: 700;
  color: var(--el-color-danger);
  margin-bottom: 8px;
}

.dialog-meta {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.dialog-description {
  margin-top: 16px;
}

.dialog-description strong {
  font-size: 14px;
}

.dialog-description p {
  margin: 8px 0 0;
  color: var(--el-text-color-regular);
  line-height: 1.6;
  white-space: pre-wrap;
}

.reject-reason-box {
  margin-top: 16px;
  padding: 12px;
  background: #fef0f0;
  border-radius: 4px;
}

.reject-reason-box strong {
  color: var(--el-color-danger);
}

.reject-reason-box p {
  margin: 4px 0 0;
  color: var(--el-color-danger);
}
</style>
