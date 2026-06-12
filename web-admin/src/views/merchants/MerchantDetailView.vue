<template>
  <div>
    <el-button style="margin-bottom: 16px;" @click="$router.push('/merchants')">← 返回商家列表</el-button>
    <h2>商家详情</h2>

    <template v-if="merchant">
      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">基本信息</span>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="商家ID">{{ merchant.id }}</el-descriptions-item>
          <el-descriptions-item label="商家名">{{ merchant.nickname || '--' }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ merchant.phone || '--' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="merchant.status === 1 ? 'success' : 'danger'" size="small">
              {{ merchant.status === 1 ? '正常' : '已封禁' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ merchant.createdAt ? formatDateTime(merchant.createdAt) : '--' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">
            商品列表（共 {{ (merchant.phones || []).length }} 件）
          </span>
        </template>
        <el-table :data="merchant.phones || []" stripe @row-click="viewProductDetail">
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column label="图片" width="70" align="center">
            <template #default="{ row }">
              <el-image
                v-if="row.image"
                :src="row.image"
                style="width: 40px; height: 40px; border-radius: 4px;"
                fit="cover"
              >
                <template #error><span style="font-size: 12px; color: #ccc;">无图</span></template>
              </el-image>
              <span v-else style="font-size: 12px; color: #ccc;">--</span>
            </template>
          </el-table-column>
          <el-table-column label="商品名" show-overflow-tooltip min-width="160">
            <template #default="{ row }">{{ row.title || row.phoneName || row.customName || '--' }}</template>
          </el-table-column>
          <el-table-column label="报价" width="100">
            <template #default="{ row }">¥{{ row.price }}</template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : row.status === 4 ? 'warning' : 'info'" size="small">
                {{ row.status === 1 ? '已上架' : row.status === 4 ? '待审核' : row.status === 5 ? '已拒绝' : '已下架' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" v-if="merchant.status === 1">
            <template #default="{ row }">
              <el-button size="small" @click.stop="viewProductDetail(row)">详情</el-button>
              <el-button size="small" type="warning" @click.stop="delistProduct(row)" :disabled="row.status !== 1">下架</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">
            入驻申请记录（共 {{ (merchant.applications || []).length }} 条）
          </span>
        </template>
        <el-table :data="merchant.applications || []" stripe>
          <el-table-column prop="id" label="申请ID" width="70" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 2 ? 'success' : 'info'" size="small">
                {{ row.status === 2 ? '已通过' : row.status === 1 ? '待审核' : '已拒绝' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="rejectReason" label="拒绝原因" show-overflow-tooltip />
          <el-table-column label="申请时间" width="180">
            <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">
            处罚记录（共 {{ (merchant.punishmentRecords || []).length }} 条）
          </span>
        </template>
        <div v-if="merchant.punishmentRecords && merchant.punishmentRecords.length">
          <el-timeline>
            <el-timeline-item
              v-for="record in merchant.punishmentRecords"
              :key="record.id"
              :timestamp="record.createdAt"
              :type="record.punishmentLevel >= 3 ? 'danger' : 'warning'"
            >
              <p style="margin: 0 0 4px;">
                <el-tag :type="record.punishmentLevel >= 3 ? 'danger' : 'warning'" size="small">
                  {{ record.punishmentLevel >= 3 ? '封禁' : record.punishmentLevel >= 2 ? '警告' : '下架' }}
                </el-tag>
              </p>
              <p style="margin: 4px 0;">原因：{{ record.reason }}</p>
              <p style="margin: 4px 0 0; font-size: 12px; color: #999;">操作人ID：{{ record.operatorId }}</p>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-empty v-else description="暂无处罚记录" />
      </el-card>

      <el-card>
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">操作</span>
        </template>
        <div style="display: flex; gap: 12px;">
          <el-button type="warning" @click="warnMerchant" :disabled="merchant.status === 0">警告商家</el-button>
          <el-button type="danger" @click="banMerchant" :disabled="merchant.status === 0">永久封禁</el-button>
          <el-button type="success" @click="unbanMerchant" v-if="isSuperAdmin && merchant.status === 0">解封</el-button>
        </div>
      </el-card>
    </template>

    <el-empty v-else description="暂无数据" />

    <el-dialog v-model="productDetailVisible" title="商品详情" width="720px" top="5vh">
      <template v-if="productDetail">
        <div style="display: flex; gap: 20px;">
          <div style="flex-shrink: 0;">
            <template v-if="productImages.length">
              <el-image
                :src="productImages[currentImageIndex]"
                style="width: 200px; height: 200px; border-radius: 8px; border: 1px solid #eee;"
                fit="cover"
              >
                <template #error>
                  <div style="width: 200px; height: 200px; background: #f5f5f5; display: flex; align-items: center; justify-content: center; color: #ccc; border-radius: 8px;">暂无图片</div>
                </template>
              </el-image>
              <div v-if="productImages.length > 1" style="text-align: center; margin-top: 8px;">
                <el-button size="small" :disabled="currentImageIndex === 0" @click="currentImageIndex--">‹</el-button>
                <span style="margin: 0 8px; font-size: 12px;">{{ currentImageIndex + 1 }}/{{ productImages.length }}</span>
                <el-button size="small" :disabled="currentImageIndex === productImages.length - 1" @click="currentImageIndex++">›</el-button>
              </div>
            </template>
            <div v-else style="width: 200px; height: 200px; background: #f5f5f5; display: flex; align-items: center; justify-content: center; color: #ccc; border-radius: 8px;">暂无图片</div>
          </div>
          <div style="flex: 1;">
            <h3 style="margin: 0 0 12px;">{{ productDetail.title || productDetail.phoneName || productDetail.model || productDetail.customName || '未命名商品' }}</h3>
            <div style="display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 12px;">
              <el-tag v-if="productDetail.brand" size="small">{{ productDetail.brand }}</el-tag>
              <el-tag v-if="productDetail.model" size="small" type="info">{{ productDetail.model }}</el-tag>
              <el-tag v-if="productDetail.color" size="small">{{ productDetail.color }}</el-tag>
              <el-tag v-if="productDetail.ram" size="small">{{ productDetail.ram }}</el-tag>
              <el-tag v-if="productDetail.rom" size="small">{{ productDetail.rom }}</el-tag>
            </div>
            <div style="font-size: 24px; font-weight: bold; color: #f56c6c; margin-bottom: 8px;">¥{{ productDetail.price }}</div>
            <div style="color: #999; font-size: 13px;">
              <span v-if="productDetail.conditionLevel != null">成色：{{ conditionLevelText(productDetail.conditionLevel) }}</span>
              <span v-if="productDetail.stock != null"> | 库存：{{ productDetail.stock }}</span>
            </div>
            <div v-if="productDetail.conditionDesc" style="color: #999; font-size: 12px; margin-top: 4px;">{{ productDetail.conditionDesc }}</div>
          </div>
        </div>

        <el-divider />

        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="商品ID">{{ productDetail.id }}</el-descriptions-item>
          <el-descriptions-item label="商家">
            {{ productDetail.merchantName || ('商家 ' + (productDetail.merchantId || productDetail.sellerId)) }}
          </el-descriptions-item>
          <el-descriptions-item label="品牌">{{ productDetail.brand || '--' }}</el-descriptions-item>
          <el-descriptions-item label="颜色">{{ productDetail.color || '--' }}</el-descriptions-item>
          <el-descriptions-item label="运行内存">{{ productDetail.ram || '--' }}</el-descriptions-item>
          <el-descriptions-item label="存储容量">{{ productDetail.rom || '--' }}</el-descriptions-item>
          <el-descriptions-item label="新机参考价">{{ productDetail.originalPrice ? '¥' + productDetail.originalPrice : '--' }}</el-descriptions-item>
          <el-descriptions-item label="成色">{{ conditionLevelText(productDetail.conditionLevel) }}</el-descriptions-item>
          <el-descriptions-item label="电池健康度">{{ productDetail.batteryHealth != null ? productDetail.batteryHealth + '%' : '--' }}</el-descriptions-item>
          <el-descriptions-item label="屏幕状况">{{ productDetail.screenCondition || '--' }}</el-descriptions-item>
          <el-descriptions-item label="机身状况">{{ productDetail.bodyCondition || '--' }}</el-descriptions-item>
          <el-descriptions-item label="网络类型">{{ productDetail.networkType || '--' }}</el-descriptions-item>
          <el-descriptions-item label="保修状态">{{ productDetail.warrantyStatus || '--' }}</el-descriptions-item>
          <el-descriptions-item label="配件清单" :span="2">{{ productDetail.accessories || '--' }}</el-descriptions-item>
          <el-descriptions-item label="维修历史" :span="2">{{ productDetail.repairHistory || '--' }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="productDetail.status === 1 ? 'success' : productDetail.status === 4 ? 'warning' : 'danger'">
              {{ productDetail.statusText || (productDetail.status === 1 ? '已上架' : productDetail.status === 4 ? '待审核' : productDetail.status === 5 ? '已拒绝' : productDetail.status === 6 ? '已下架' : '未知') }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ productDetail.createdAt ? formatDateTime(productDetail.createdAt) : '--' }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ productDetail.updatedAt ? formatDateTime(productDetail.updatedAt) : '--' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="productDetail.description" style="margin-top: 16px;">
          <strong style="font-size: 14px;">商品描述</strong>
          <p style="margin: 8px 0 0; color: #666; line-height: 1.6; white-space: pre-wrap;">{{ productDetail.description }}</p>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMerchantDetail, delistProduct as delistProductApi, warnMerchant as warnMerchantApi, banMerchant as banMerchantApi } from '@/api/merchants'
import { getPhoneDetail } from '@/api/audit'
import { unban as unbanApi } from '@/api/punishments'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const CONDITION_MAP = { 1: '全新未拆封', 2: '几乎全新', 3: '轻微使用痕迹', 4: '明显使用痕迹', 5: '功能正常有瑕疵' }

function conditionLevelText(level) {
  return level != null ? (CONDITION_MAP[level] || '--') : '--'
}

const route = useRoute()
const authStore = useAuthStore()
const isSuperAdmin = computed(() => authStore.isSuperAdmin)
const merchant = ref(null)
const productDetailVisible = ref(false)
const productDetail = ref(null)
const currentImageIndex = ref(0)

const productImages = computed(() => {
  if (!productDetail.value) return []
  const raw = productDetail.value.images
  if (!raw) return []
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(arr) ? arr.filter(Boolean) : []
  } catch {
    return typeof raw === 'string' && raw.startsWith('http') ? [raw] : []
  }
})

onMounted(async () => {
  try {
    const res = await getMerchantDetail(route.params.id)
    merchant.value = res.data
  } catch (e) {
    console.error('加载商家详情失败:', e)
  }
})

async function viewProductDetail(row) {
  try {
    const res = await getPhoneDetail(row.id)
    productDetail.value = res.data
    currentImageIndex.value = 0
    productDetailVisible.value = true
  } catch {}
}

function delistProduct(row) {
  ElMessageBox.prompt('请输入下架原因', '商品下架', {
    confirmButtonText: '确认下架',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await delistProductApi(route.params.id, { phoneId: row.id, reason: value })
    ElMessage.success('商品已下架')
    refreshDetail()
  }).catch(() => {})
}

function warnMerchant() {
  ElMessageBox.prompt('请输入警告原因', '警告商家', {
    confirmButtonText: '确认警告',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await warnMerchantApi(route.params.id, value)
    ElMessage.success('已警告')
    refreshDetail()
  }).catch(() => {})
}

function banMerchant() {
  ElMessageBox.prompt('请输入封禁原因', '永久封禁', {
    confirmButtonText: '确认封禁',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空',
    beforeClose: async (action, instance, done) => {
      if (action === 'confirm') {
        try {
          await ElMessageBox.confirm('确定永久封禁该商家？所有商品将同步下架，不可逆', '二次确认', { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' })
          done()
        } catch { done(false) }
      } else {
        done()
      }
    }
  }).then(async ({ value }) => {
    await banMerchantApi(route.params.id, value)
    ElMessage.success('已封禁')
    refreshDetail()
  }).catch(() => {})
}

function unbanMerchant() {
  ElMessageBox.confirm('确认解封该商家？', '解封确认', { type: 'warning' }).then(async () => {
    await unbanApi(route.params.id, 'merchant')
    ElMessage.success('已解封')
    refreshDetail()
  }).catch(() => {})
}

async function refreshDetail() {
  try {
    const res = await getMerchantDetail(route.params.id)
    merchant.value = res.data
  } catch {}
}
</script>

<style scoped>
.back-btn {
  margin-bottom: 16px;
}

.detail-card {
  margin-bottom: 20px;
}

.section-header {
  font-weight: 600;
  font-size: 16px;
}

.product-image {
  width: 40px;
  height: 40px;
  border-radius: 4px;
  object-fit: cover;
}

.action-bar {
  display: flex;
  gap: 12px;
}

.dialog-product-images {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
</style>
