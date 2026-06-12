<template>
  <div>
    <el-button style="margin-bottom: 16px;" @click="$router.push('/conversations')">← 返回会话列表</el-button>

    <el-row :gutter="20">
      <!-- 左侧：会话信息 -->
      <el-col :span="7">
        <el-card>
          <template #header>
            <span style="font-weight: bold;">会话信息</span>
          </template>
          <el-descriptions :column="1" direction="vertical" border size="small">
            <el-descriptions-item label="会话ID">{{ conversation.id }}</el-descriptions-item>
            <el-descriptions-item label="买家">
              <el-link type="primary" :underline="false" @click="$router.push('/users/' + conversation.buyerId)" v-if="conversation.buyerId">
                {{ conversation.buyerName || ('用户 ' + conversation.buyerId) }}
              </el-link>
              <span v-else>--</span>
              <div v-if="conversation.buyerPhone" style="color: #999; font-size: 12px;">{{ conversation.buyerPhone }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="商家">
              <el-link type="primary" :underline="false" @click="$router.push('/merchants/' + conversation.sellerId)" v-if="conversation.sellerId">
                {{ conversation.sellerName || ('商家 ' + conversation.sellerId) }}
              </el-link>
              <span v-else>--</span>
              <div v-if="conversation.shopName" style="color: #999; font-size: 12px;">店铺：{{ conversation.shopName }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="conversation.status >= 0 ? 'success' : 'danger'" size="small">
                {{ conversation.status >= 0 ? '正常' : '已标记违规' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="消息数">{{ conversation.messageCount ?? 0 }}</el-descriptions-item>
            <el-descriptions-item label="最后消息">
              <span style="color: #666; font-size: 12px; word-break: break-all;">{{ conversation.lastMsg || '--' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="创建时间">{{ conversation.createdAt ? formatDateTime(conversation.createdAt) : '--' }}</el-descriptions-item>
            <el-descriptions-item label="最后更新">{{ conversation.lastMsgTime ? formatDateTime(conversation.lastMsgTime) : (conversation.updatedAt ? formatDateTime(conversation.updatedAt) : '--') }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>

      <!-- 右侧：聊天记录 -->
      <el-col :span="17">
        <el-card>
          <template #header>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <span style="font-weight: bold;">聊天记录</span>
              <div>
                <el-button type="success" size="small" @click="unflagConversation" :disabled="conversation.status >= 0">
                  取消违规
                </el-button>
                <el-button type="danger" size="small" @click="flagConversation" :disabled="conversation.status < 0">
                  标记违规
                </el-button>
              </div>
            </div>
          </template>

          <div v-loading="loading" class="chat-messages">
            <div v-if="!messages.length && !loading" class="empty-chat">
              暂无聊天记录
            </div>
            <div v-for="msg in messages" :key="msg.id" :class="['msg-row', msg.senderRole === 'merchant' ? 'msg-left' : 'msg-right']">
              <div :class="['msg-avatar', msg.senderRole === 'merchant' ? 'avatar-merchant' : 'avatar-buyer']">
                {{ msg.senderRole === 'merchant' ? '商' : '买' }}
              </div>
              <div :class="['msg-body', msg.senderRole === 'merchant' ? 'body-merchant' : 'body-buyer']">
                <div class="msg-sender">
                  <el-link type="primary" :underline="false" @click="router.push(msg.senderRole === 'merchant' ? '/merchants/' + msg.senderId : '/users/' + msg.senderId)">
                    {{ msg.senderRole === 'merchant' ? (conversation.sellerName || '商家 ' + msg.senderId) : (conversation.buyerName || '买家 ' + msg.senderId) }}
                  </el-link>
                </div>
                <div class="msg-bubble">
                  <span v-if="msg.revoked" style="color: #bbb; font-style: italic;">消息已撤回</span>
                  <span v-else-if="msg.msgType === 2">[图片] {{ msg.content }}</span>
                  <span v-else>{{ msg.content }}</span>
                </div>
                <div class="msg-time">{{ msg.createdAt ? formatDateTime(msg.createdAt) : '' }}</div>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getConversationDetail, getConversationMessages, flagConversation as flagConversationApi, unflagConversation as unflagConversationApi } from '@/api/conversations'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const conversation = ref({})
const messages = ref([])
const loading = ref(false)

onMounted(() => {
  loadConversation()
  loadMessages()
})

async function loadConversation() {
  try {
    const res = await getConversationDetail(route.params.id)
    conversation.value = res.data
  } catch {}
}

async function loadMessages() {
  loading.value = true
  try {
    const res = await getConversationMessages(route.params.id)
    messages.value = res.data || []
  } catch {} finally {
    loading.value = false
  }
}

function flagConversation() {
  ElMessageBox.prompt('请填写违规原因', '标记违规', {
    confirmButtonText: '确认标记',
    inputType: 'textarea',
    inputValidator: val => val ? true : '原因不能为空'
  }).then(async ({ value }) => {
    await flagConversationApi(route.params.id, value)
    ElMessage.success('已标记违规')
    conversation.value.status = -1
  }).catch(() => {})
}
</script>

<style scoped>
.chat-messages {
  min-height: 400px;
  max-height: 600px;
  overflow-y: auto;
  padding: 16px;
}

.empty-chat {
  text-align: center;
  color: var(--el-text-color-secondary);
  padding: 60px 0;
}

.msg-row {
  margin-bottom: 20px;
  display: flex;
  align-items: flex-start;
  gap: 10px;
  max-width: 85%;
}

.msg-left {
  align-self: flex-start;
}

.msg-right {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.msg-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: #fff;
  flex-shrink: 0;
}

.avatar-merchant {
  background: #67C23A;
}

.avatar-buyer {
  background: #409EFF;
}

.msg-body {
  max-width: calc(100% - 50px);
}

.msg-right .msg-body {
  text-align: right;
}

.msg-sender {
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.msg-bubble {
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 14px;
  line-height: 1.6;
  word-break: break-word;
}

.body-merchant .msg-bubble {
  background: #f0f9eb;
  border-bottom-left-radius: 2px;
}

.body-buyer .msg-bubble {
  background: #ecf5ff;
  border-bottom-right-radius: 2px;
}

.msg-time {
  font-size: 11px;
  color: #bbb;
  margin-top: 3px;
}
</style>
