<template>
  <div>
    <h2>管理员管理</h2>
    <el-card>
      <div style="margin-bottom: 16px;">
        <el-button type="primary" @click="openCreate">新增管理员</el-button>
      </div>

      <el-table :data="admins" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="nickname" label="昵称" />
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-tag :type="row.role === 'super_admin' ? 'warning' : 'primary'" size="small">
              {{ row.role === 'super_admin' ? '超级管理员' : '运营' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              @change="(val) => toggleStatus(row, val)"
              :loading="row._statusLoading"
            />
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">{{ row.createdAt ? formatDateTime(row.createdAt) : '--' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" @click="resetPassword(row)">重置密码</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        :page-size="limit"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="loadAdmins"
        style="margin-top: 16px;"
      />
    </el-card>

    <el-dialog :title="isEdit ? '编辑管理员' : '新增管理员'" v-model="dialogVisible" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
        <el-form-item label="用户名" prop="username" v-if="!isEdit">
          <el-input v-model="form.username" />
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!isEdit">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%;">
            <el-option label="运营" value="admin" />
            <el-option label="超级管理员" value="super_admin" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminList, createAdmin, updateAdmin, toggleAdminStatus, resetAdminPassword } from '@/api/admins'
import { formatDateTime } from '@/utils/format'

const admins = ref([])
const total = ref(0)
const page = ref(1)
const limit = ref(10)
const loading = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)
const editId = ref(null)

const form = reactive({
  username: '',
  password: '',
  nickname: '',
  role: 'admin'
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, min: 8, message: '密码至少8位', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

onMounted(() => loadAdmins())

async function loadAdmins() {
  loading.value = true
  try {
    const res = await getAdminList({ page: page.value, limit: limit.value })
    admins.value = res.data.list
    total.value = res.data.total
  } catch {} finally {
    loading.value = false
  }
}

function openCreate() {
  isEdit.value = false
  editId.value = null
  form.username = ''
  form.password = ''
  form.nickname = ''
  form.role = 'admin'
  dialogVisible.value = true
}

function openEdit(row) {
  isEdit.value = true
  editId.value = row.id
  form.nickname = row.nickname
  form.role = row.role
  dialogVisible.value = true
}

async function submitForm() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitLoading.value = true
  try {
    if (isEdit.value) {
      await updateAdmin(editId.value, { nickname: form.nickname, role: form.role })
      ElMessage.success('编辑成功')
    } else {
      await createAdmin({ username: form.username, password: form.password, nickname: form.nickname, role: form.role })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadAdmins()
  } catch {} finally {
    submitLoading.value = false
  }
}

async function toggleStatus(row, val) {
  try {
    await ElMessageBox.confirm(`确定${val ? '启用' : '禁用'}该管理员？`, '确认操作', { confirmButtonText: '确认', cancelButtonText: '取消', type: 'warning' })
    row._statusLoading = true
    try {
      await toggleAdminStatus(row.id, val ? 1 : 0)
      row.status = val ? 1 : 0
      ElMessage.success(`${val ? '启用' : '禁用'}成功`)
    } catch {} finally {
      row._statusLoading = false
    }
  } catch {}
}

async function resetPassword(row) {
  ElMessageBox.prompt('请输入新密码（至少8位）', '重置密码', {
    inputValidator: val => val && val.length >= 8 ? true : '密码至少8位'
  }).then(async ({ value }) => {
    await resetAdminPassword(row.id, value)
    ElMessage.success('密码已重置')
  }).catch(() => {})
}
</script>

<style scoped>
.action-bar {
  margin-bottom: 16px;
}
</style>
