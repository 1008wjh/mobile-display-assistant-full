<template>
  <div>
    <el-button style="margin-bottom: 16px;" @click="$router.push('/users')">← 返回用户列表</el-button>
    <h2>用户详情</h2>

    <template v-if="user">
      <!-- 基本资料 -->
      <el-card style="margin-bottom: 20px;">
        <template #header>
          <div style="display: flex; align-items: center; gap: 12px;">
            <el-avatar :src="user.avatar" :size="48">{{ (user.nickname || '?').slice(0, 1) }}</el-avatar>
            <div>
              <div style="font-weight: bold; font-size: 16px;">{{ user.nickname || '--' }}</div>
              <div style="color: #999; font-size: 12px;">用户ID: {{ user.id }}</div>
            </div>
          </div>
        </template>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="手机号">{{ user.phone || '--' }}</el-descriptions-item>
          <el-descriptions-item label="角色">
            <el-tag :type="user.role === 'merchant' ? 'warning' : (user.role === 'admin' ? 'danger' : 'info')" size="small">
              {{ user.role === 'merchant' ? '商家' : (user.role === 'admin' ? '管理员' : '普通用户') }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="user.status === 1 ? 'success' : 'danger'" size="small">
              {{ user.status === 1 ? '正常' : '已封禁' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="店铺名称">{{ user.shopName || '--' }}</el-descriptions-item>
          <el-descriptions-item label="个人简介">{{ user.bio || '--' }}</el-descriptions-item>
          <el-descriptions-item label="封禁原因">{{ user.disableReason || '--' }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ user.createdAt ? formatDateTime(user.createdAt) : '--' }}</el-descriptions-item>
          <el-descriptions-item label="最后更新">{{ user.updatedAt ? formatDateTime(user.updatedAt) : '--' }}</el-descriptions-item>
        </el-descriptions>
      </el-card>

      <!-- 业务数据概览 -->
      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">业务数据</span>
        </template>
        <el-row :gutter="16">
          <el-col :span="6">
            <el-statistic title="会话数" :value="user.conversationCount || 0" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="上架商品" :value="user.sellPhoneCount || 0" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="买家订单" :value="user.orderStats?.buyTotal || 0" />
          </el-col>
          <el-col :span="6">
            <el-statistic title="卖出订单" :value="user.orderStats?.sellTotal || 0" />
          </el-col>
        </el-row>
        <el-row :gutter="16" style="margin-top: 12px;">
          <el-col :span="12">
            <el-statistic title="累计买入金额" :value="Number(user.orderStats?.buyAmount || 0)" :precision="2" prefix="¥" />
          </el-col>
          <el-col :span="12">
            <el-statistic title="累计卖出金额" :value="Number(user.orderStats?.sellAmount || 0)" :precision="2" prefix="¥" />
          </el-col>
        </el-row>
      </el-card>

      <!-- 入驻申请 -->
      <el-card v-if="user.merchantApplications && user.merchantApplications.length" style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">商家入驻记录</span>
        </template>
        <el-table :data="user.merchantApplications" border>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="type" label="类型" width="120">
            <template #default="{ row }">{{ row.type === 'initial' ? '入驻申请' : '信息修改' }}</template>
          </el-table-column>
          <el-table-column prop="shopName" label="店铺名" />
          <el-table-column prop="contactName" label="联系人" width="100" />
          <el-table-column prop="contactPhone" label="联系电话" width="140" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : (row.status === 2 ? 'danger' : 'info')" size="small">
                {{ row.status === 1 ? '已通过' : (row.status === 2 ? '已驳回' : '审核中') }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="160">
            <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 上架商品 -->
      <el-card v-if="user.phones && user.phones.length" style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">上架商品</span>
        </template>
        <el-table :data="user.phones" border>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column label="品牌型号" min-width="180">
            <template #default="{ row }">{{ row.brand }} {{ row.model }}</template>
          </el-table-column>
          <el-table-column prop="price" label="价格" width="100">
            <template #default="{ row }">¥{{ row.price }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                {{ row.status === 1 ? '在售' : (row.status === 2 ? '已下架' : (row.status === 3 ? '已售出' : '其它')) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上架时间" width="160">
            <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 处罚记录 -->
      <el-card style="margin-bottom: 20px;">
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">
            处罚记录（共 {{ (user.punishmentRecords || []).length }} 条）
          </span>
        </template>
        <div v-if="user.punishmentRecords && user.punishmentRecords.length">
          <el-timeline>
            <el-timeline-item
              v-for="record in user.punishmentRecords"
              :key="record.id"
              :timestamp="record.createdAt ? formatDateTime(record.createdAt) : ''"
              :type="record.punishmentLevel >= 2 ? 'danger' : 'warning'"
            >
              <p style="margin: 0 0 4px;">
                <el-tag :type="record.punishmentLevel >= 2 ? 'danger' : 'warning'" size="small">
                  {{ record.punishmentLevel >= 2 ? '封禁' : '警告' }}
                </el-tag>
              </p>
              <p style="margin: 4px 0;">原因：{{ record.reason }}</p>
              <p style="margin: 4px 0 0; font-size: 12px; color: #999;">操作人ID：{{ record.operatorId }}</p>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-empty v-else description="暂无处罚记录" />
      </el-card>

      <!-- 操作 -->
      <el-card>
        <template #header>
          <span style="font-weight: bold; font-size: 16px;">操作</span>
        </template>
        <div style="display: flex; gap: 12px;">
          <el-button type="warning" @click="warnUser" :disabled="user.status === 0 || user.role === 'admin'">警告</el-button>
          <el-button type="danger" @click="banUser" :disabled="user.status === 0 || user.role === 'admin'">封禁</el-button>
          <el-button type="success" @click="unbanUser" v-if="user.status === 0">解封</el-button>
        </div>
      </el-card>
    </template>

    <el-empty v-else description="暂无数据" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserDetail, warnUser as warnUserApi, banUser as banUserApi, unbanUser as unbanUserApi } from '@/api/users'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const user = ref(null)

onMounted(() => refreshDetail())

function warnUser() {
  ElMessageBox.prompt('请输入警告原因', '警告用户', {
    confirmButtonText: '确认警告',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await warnUserApi(route.params.id, value)
    ElMessage.success('已警告')
    refreshDetail()
  }).catch(() => {})
}

function banUser() {
  ElMessageBox.prompt('请输入封禁原因', '封禁用户', {
    confirmButtonText: '确认封禁',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await banUserApi(route.params.id, value)
    ElMessage.success('已封禁')
    refreshDetail()
  }).catch(() => {})
}

function unbanUser() {
  ElMessageBox.prompt('请输入解封说明', '解封用户', {
    confirmButtonText: '确认解封',
    inputType: 'textarea',
    inputValidator: val => val ? true : '说明不能为空'
  }).then(async ({ value }) => {
    await unbanUserApi(route.params.id, value)
    ElMessage.success('已解封')
    refreshDetail()
  }).catch(() => {})
}

async function refreshDetail() {
  try {
    const res = await getUserDetail(route.params.id)
    user.value = res.data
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

.action-bar {
  display: flex;
  gap: 12px;
}
</style>
