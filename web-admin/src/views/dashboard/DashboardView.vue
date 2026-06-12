<template>
  <div>
    <h2>仪表盘</h2>
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/audit')">
          <div class="stat-item">
            <div class="stat-label">待审商品</div>
            <div class="stat-value warning">{{ stats.pendingPhoneCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/merchants/applications')">
          <div class="stat-item">
            <div class="stat-label">待审入驻申请</div>
            <div class="stat-value warning">{{ stats.pendingApplicationCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/logs')">
          <div class="stat-item">
            <div class="stat-label">今日已处理</div>
            <div class="stat-value success">{{ stats.todayProcessedCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="stat-row-super" v-if="authStore.isSuperAdmin">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/users')">
          <div class="stat-item">
            <div class="stat-label">总用户数</div>
            <div class="stat-value primary">{{ stats.totalUserCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/merchants')">
          <div class="stat-item">
            <div class="stat-label">总商家数</div>
            <div class="stat-value primary">{{ stats.totalMerchantCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/audit')">
          <div class="stat-item">
            <div class="stat-label">总商品数</div>
            <div class="stat-value primary">{{ stats.totalPhoneCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card" @click="$router.push('/users')">
          <div class="stat-item">
            <div class="stat-label">总处罚数</div>
            <div class="stat-value danger">{{ stats.totalPunishmentCount ?? '--' }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { getDashboard } from '@/api/dashboard'

const authStore = useAuthStore()
const stats = ref({})

onMounted(async () => {
  try {
    const res = await getDashboard()
    stats.value = res.data
  } catch {}
})
</script>

<style scoped>
.stat-row-super {
  margin-top: 20px;
}

.stat-card {
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.stat-item {
  text-align: center;
  padding: 8px 0;
}

.stat-label {
  font-size: var(--el-font-size-small);
  color: var(--el-text-color-secondary);
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
}

.stat-value.warning {
  color: var(--el-color-warning);
}

.stat-value.success {
  color: var(--el-color-success);
}

.stat-value.primary {
  color: var(--el-color-primary);
}

.stat-value.danger {
  color: var(--el-color-danger);
}
</style>
