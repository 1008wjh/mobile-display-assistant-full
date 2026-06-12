const app = getApp()
const imService = require('../../utils/im-service.js')

Page({
  data: {
    conversationId: null,
    userId: null,
    userName: '客户',
    merchantAvatar: '',
    userAvatar: '',
    phoneInfo: null,
    messages: [],
    inputValue: '',
    scrollToMessage: '',
    keyboardHeight: 0,
    imagePath: '',
    lastMessageId: 0,
    hasMoreHistory: true,
    loadingHistory: false,
    currentUserId: '',
    opponentImAccount: ''
  },

  onLoad(options) {
    if (options.conversationId) {
      // userId 是用户的实际 ID，用于 IM 账号匹配；conversationId 是会话 ID，可能与 userId 不同
      const userId = options.userId || options.conversationId
      this.setData({
        conversationId: options.conversationId,
        userId: userId,
        userName: decodeURIComponent(options.userName || '客户'),
        currentUserId: 'user_' + userId,
        opponentImAccount: 'user_' + userId
      })
      wx.setNavigationBarTitle({ title: this.data.userName })
    }

    if (options.userAvatar) {
      const decodedAvatar = decodeURIComponent(options.userAvatar)
      // 只有COS URL才存入，临时路径通过接口补充
      if (decodedAvatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(decodedAvatar)) {
        this.setData({ userAvatar: decodedAvatar })
      }
    }

    if (options.phoneInfo) {
      try {
        const phoneInfo = JSON.parse(decodeURIComponent(options.phoneInfo))
        this.setData({ phoneInfo })
      } catch (e) {
        // 商品信息解析失败，忽略
      }
    }

    const merchantInfo = wx.getStorageSync('merchant_info') || {}
    // 优先使用店铺logo，其次使用个人头像
    const merchantAvatar = merchantInfo.shopLogo || merchantInfo.avatar
    if (merchantAvatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(merchantAvatar)) {
      this.setData({ merchantAvatar })
    }

    this.setupIMListener()
    this.fetchMessageHistory()
  },

  onShow() {
    this.startPolling()
  },

  onHide() {
    this.stopPolling()
  },

  onUnload() {
    this.stopPolling()
    imService.setOnMessageListener(null)
  },

  setupIMListener() {
    imService.setOnMessageListener((imMessage) => {
      const fromAccount = imMessage.fromAccount
      if (fromAccount !== this.data.opponentImAccount) {
        return
      }
      setTimeout(() => this.fetchNewMessages(true), 300)
    })
  },

  // 当头像 URL 未从路由参数传入时，从会话列表接口补充用户头像
  fetchUserAvatarFromList() {
    const { request } = require('../../utils/request.js')
    request({
      url: '/v1/conversations',
      method: 'GET',
      data: { page: 1, limit: 100 }
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conv = list.find(item => item.id === this.data.conversationId || item.id === Number(this.data.conversationId))
      if (conv && conv.userId) {
        this.setData({
          userId: conv.userId,
          currentUserId: 'user_' + conv.userId,
          opponentImAccount: 'user_' + conv.userId
        })
      }
      if (conv && conv.userAvatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(conv.userAvatar)) {
        this.setData({ userAvatar: conv.userAvatar })
      }
    }).catch(() => {})
  },

  startPolling() {
    this.stopPolling()
    this._pollTimer = setInterval(() => {
      this.fetchNewMessages()
    }, 3000)
  },

  stopPolling() {
    if (this._pollTimer) {
      clearInterval(this._pollTimer)
      this._pollTimer = null
    }
  },

  fetchMessageHistory() {
    const { request } = require('../../utils/request.js')
    wx.showLoading({ title: '加载中' })
    request({
      url: `/v1/conversations/${this.data.conversationId}/messages`,
      method: 'GET',
      data: { limit: 50 }
    }).then(data => {
      const messages = this.formatMessages(data || [])
      this.setData({
        messages: messages,
        lastMessageId: messages.length > 0 ? messages[messages.length - 1].id : 0,
        hasMoreHistory: messages.length >= 50
      })
      setTimeout(() => this.scrollToBottom(), 100)
      this.syncMessageBadge()
      // 若用户头像尚未加载，从会话列表补充
      if (!this.data.userAvatar || !this.data.userId || this.data.userId === this.data.conversationId) {
        this.fetchUserAvatarFromList()
      }
      wx.hideLoading()
    }).catch(() => {
      wx.hideLoading()
    })
  },

  fetchNewMessages(scrollOnNew) {
    const { request } = require('../../utils/request.js')
    if (!this.data.conversationId) return
    const afterId = this.data.lastMessageId > 1000000000000 ? 0 : this.data.lastMessageId
    request({
      url: `/v1/conversations/${this.data.conversationId}/messages`,
      method: 'GET',
      data: { after: afterId, limit: 50 }
    }).then(data => {
      if (!data || data.length === 0) return

      const serverMap = new Map(data.map(m => [m.id, m]))
      const currentIds = new Set(this.data.messages.map(m => m.id))

      // 合并：更新已有消息状态 + 追加新消息
      const updated = this.data.messages.map(m => {
        if (serverMap.has(m.id)) {
          return { ...m, ...serverMap.get(m.id), sendStatus: m.sendStatus }
        }
        return m
      })
      const newFromServer = data.filter(m => !currentIds.has(m.id))
      const merged = [...updated, ...newFromServer].sort((a, b) => {
        const idA = a.id > 1000000000000 ? Infinity : a.id
        const idB = b.id > 1000000000000 ? Infinity : b.id
        return idA - idB
      })

      const serverMessages = merged.filter(m => m.id && m.id < 1000000000000)
      const newLastId = serverMessages.length > 0 ? serverMessages[serverMessages.length - 1].id : this.data.lastMessageId

      this.setData({
        messages: this.formatMessages(merged),
        lastMessageId: newLastId
      })

      if (newFromServer.length > 0 && scrollOnNew) {
        this.scrollToBottom()
      }
      this.syncMessageBadge()
    }).catch(() => {})
  },

  loadMoreMessages() {
    if (this.data.loadingHistory || !this.data.hasMoreHistory || this.data.messages.length === 0) return

    const { request } = require('../../utils/request.js')
    const firstMessage = this.data.messages[0]
    this.setData({ loadingHistory: true })
    request({
      url: `/v1/conversations/${this.data.conversationId}/messages`,
      method: 'GET',
      data: { before: firstMessage.id, limit: 50 }
    }).then(data => {
      const older = data || []
      if (older.length === 0) {
        this.setData({ hasMoreHistory: false, loadingHistory: false })
        return
      }

      const existingIds = new Set(this.data.messages.map(m => m.id))
      const merged = [...older.filter(m => !existingIds.has(m.id)), ...this.data.messages]
      this.setData({
        messages: this.formatMessages(merged),
        hasMoreHistory: older.length >= 50,
        loadingHistory: false,
        scrollToMessage: `msg-${firstMessage.id}`
      })
    }).catch(() => {
      this.setData({ loadingHistory: false })
    })
  },

  syncMessageBadge() {
    if (app && typeof app.refreshMessageBadge === 'function') {
      app.refreshMessageBadge()
    }
  },

  formatDisplayContent(content) {
    if (content == null) return ''
    return String(content).replace(/[A-Za-z0-9_./?=&%#:+-]{12,}/g, (segment) => {
      return segment.replace(/(.{8})/g, '$1\u200B')
    })
  },

  formatMessages(messages, prevLastMsg) {
    return messages.map((msg, index) => {
      let showTime = false
      if (index === 0) {
        const refMsg = prevLastMsg || messages[0]
        if (msg.createdAt && refMsg.createdAt) {
          showTime = new Date(msg.createdAt) - new Date(refMsg.createdAt) > 5 * 60 * 1000
        } else {
          showTime = true
        }
      } else {
        const prev = messages[index - 1]
        if (prev && msg.createdAt && prev.createdAt) {
          showTime = new Date(msg.createdAt) - new Date(prev.createdAt) > 5 * 60 * 1000
        }
      }
      if (!msg.timeFormatted && msg.createdAt) {
        const d = new Date(msg.createdAt)
        msg.timeFormatted = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
      }
      if (msg.revoked) {
        msg.content = '[已撤回的消息]'
      }
      // 判断是否为商品卡片消息
      if (!msg.revoked && !msg.isProductCard) {
        try {
          const content = JSON.parse(msg.content)
          if (content && content.type === 'product_card') {
            msg.isProductCard = true
            msg.productCardData = content
          }
        } catch (e) {}
      }
      return {
        ...msg,
        showTime,
        displayContent: this.formatDisplayContent(msg.content)
      }
    })
  },

  onMessageLongPress(e) {
    const { messageId, senderType } = e.currentTarget.dataset
    
    if (senderType !== 2) {
      wx.showToast({ title: '只能撤回自己发送的消息', icon: 'none' })
      return
    }
    
    const message = this.data.messages.find(m => m.id == messageId)
    if (!message) return
    
    if (message.revoked) {
      wx.showToast({ title: '消息已被撤回', icon: 'none' })
      return
    }
    
    const messageTime = message.createdAt ? new Date(message.createdAt).getTime() : message.id
    const now = Date.now()
    if (now - messageTime > 2 * 60 * 1000) {
      wx.showToast({ title: '消息已超过2分钟，无法撤回', icon: 'none' })
      return
    }
    
    wx.showModal({
      title: '撤回消息',
      content: '确定要撤回这条消息吗？',
      success: (res) => {
        if (res.confirm) {
          this.revokeMessage(messageId)
        }
      }
    })
  },

  revokeMessage(messageId) {
    const { request } = require('../../utils/request.js')
    request({
      url: `/v1/merchant/conversations/${this.data.conversationId}/messages/${messageId}/revoke`,
      method: 'DELETE'
    }).then(() => {
      const messages = this.data.messages.map(m => {
        if (m.id == messageId) {
          return { ...m, revoked: true, content: '[已撤回的消息]' }
        }
        return m
      })
      this.setData({ messages })
      wx.showToast({ title: '消息已撤回', icon: 'none' })
    }).catch(() => {
      wx.showToast({ title: '撤回失败', icon: 'none' })
    })
  },

  onInput(e) {
    this.setData({ inputValue: e.detail.value })
  },

  chooseImage() {
    const { chooseMediaWithPermission } = require('../../utils/media-permission.js')
    chooseMediaWithPermission({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        this.setData({ imagePath: res.tempFiles[0].tempFilePath })
      },
      fail: () => {
        wx.showToast({ title: '选择图片失败', icon: 'none' })
      }
    })
  },

  removeImage() {
    this.setData({ imagePath: '' })
  },

  updateMessageStatus(localId, status) {
    const messages = this.data.messages.map(m => {
      if (m.id === localId) {
        return { ...m, sendStatus: status }
      }
      return m
    })
    this.setData({ messages })
  },

  sendMessage() {
    const { inputValue, imagePath, conversationId } = this.data
    if (!inputValue.trim() && !imagePath) return

    if (imagePath) {
      this.uploadAndSendImage(imagePath, conversationId)
      this.setData({ imagePath: '' })
    } else {
      const content = inputValue.trim()
      const localId = Date.now()

      const msg = {
        id: localId,
        senderType: 2,
        content: content,
        displayContent: this.formatDisplayContent(content),
        msgType: 1,
        createdAt: new Date().toISOString(),
        timeFormatted: this.formatNow(),
        showTime: false,
        sendStatus: 'sending'
      }
      this.setData({
        messages: [...this.data.messages, msg],
        inputValue: ''
      })
      this.scrollToBottom()

      this.sendTextMessage(content, conversationId, localId)
    }
  },

  uploadAndSendImage(imagePath, conversationId) {
    const localId = Date.now()
    const targetUserId = this.data.opponentImAccount || ('user_' + conversationId)

    const msg = {
      id: localId,
      senderType: 2,
      content: imagePath,
      msgType: 2,
      createdAt: new Date().toISOString(),
      timeFormatted: this.formatNow(),
      showTime: false,
      sendStatus: 'sending'
    }
    this.setData({ messages: [...this.data.messages, msg] })
    this.scrollToBottom()

    this.fallbackUploadImage(imagePath, localId, targetUserId)
  },

  fallbackUploadImage(imagePath, localId, targetUserId) {
    const baseUrl = getApp().globalData.baseUrl || 'http://39.106.102.144:8002'
    wx.uploadFile({
      url: baseUrl + '/v1/upload/image/merchant',
      filePath: imagePath,
      name: 'file',
      header: { 'Authorization': 'Bearer ' + wx.getStorageSync('merchant_token') },
      success: (res) => {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200 || data.code === 0) {
            const imageUrl = data.data?.url || data.data?.imageUrl || data.data
            const { request } = require('../../utils/request.js')
            request({
              url: `/v1/merchant/conversations/${this.data.conversationId}/messages`,
              method: 'POST',
              data: { content: imageUrl, msgType: 2 }
            }).then(saved => {
              const messages = [...this.data.messages]
              const index = messages.findIndex(m => m.id === localId)
              if (index > -1) {
                messages[index] = {
                  ...messages[index],
                  id: saved.id,
                  content: imageUrl,
                  createdAt: saved.createdAt || messages[index].createdAt,
                  sendStatus: 'sent'
                }
                this.setData({ messages })
              }
              const nextLastMessageId = this.data.lastMessageId > 1000000000000 ? saved.id : Math.max(this.data.lastMessageId, saved.id)
              this.setData({ lastMessageId: nextLastMessageId })
              const imTarget = saved.toAccount || targetUserId
              if (saved.userId) {
                this.setData({
                  userId: saved.userId,
                  currentUserId: imTarget,
                  opponentImAccount: imTarget
                })
              }
              if (imService.isReady()) {
                imService.sendTextMessage(imTarget, imageUrl, () => {})
              }
            }).catch(() => {
              this.updateMessageStatus(localId, 'failed')
            })
          } else {
            this.updateMessageStatus(localId, 'failed')
          }
        } catch (e) {
          this.updateMessageStatus(localId, 'failed')
        }
      },
      fail: () => {
        this.updateMessageStatus(localId, 'failed')
      }
    })
  },

  sendTextMessage(content, conversationId, localId) {
    this.fallbackSendTextMessage(content, localId, (saved) => {
      const targetUserId = (saved && saved.toAccount) || this.data.opponentImAccount || ('user_' + conversationId)
      if (imService.isReady()) {
        imService.sendTextMessage(targetUserId, content, () => {})
      }
    })
  },

  fallbackSendTextMessage(content, localId, afterSaved) {
    const { request } = require('../../utils/request.js')
    request({
      url: `/v1/merchant/conversations/${this.data.conversationId}/messages`,
      method: 'POST',
      data: { content: content, msgType: 1 }
    }).then(data => {
      if (data && data.id) {
        if (data.toAccount) {
          this.setData({
            userId: data.userId || this.data.userId,
            currentUserId: data.toAccount,
            opponentImAccount: data.toAccount
          })
        }
        const messages = [...this.data.messages]
        const index = messages.findIndex(m => m.id === localId)
        if (index > -1) {
          messages[index] = {
            ...messages[index],
            id: data.id,
            createdAt: data.createdAt || messages[index].createdAt,
            sendStatus: 'sent'
          }
          this.setData({ messages })
        }
        const nextLastMessageId = this.data.lastMessageId > 1000000000000 ? data.id : Math.max(this.data.lastMessageId, data.id)
        this.setData({ lastMessageId: nextLastMessageId })
      } else {
        this.updateMessageStatus(localId, 'sent')
      }
      if (afterSaved) {
        afterSaved(data)
      }
    }).catch(() => {
      this.updateMessageStatus(localId, 'failed')
    })
  },

  onFocus(e) {
    this.setData({ keyboardHeight: e.detail.height || 0 })
    setTimeout(() => this.scrollToBottom(), 100)
  },

  onBlur() {
    this.setData({ keyboardHeight: 0 })
  },

  hideKeyboard() {
    wx.hideKeyboard()
  },

  scrollToBottom() {
    const msgs = this.data.messages
    if (msgs.length > 0) {
      this.setData({
        scrollToMessage: `msg-${msgs[msgs.length - 1].id}`
      })
    }
  },

  previewImage(e) {
    wx.previewImage({
      urls: [e.currentTarget.dataset.url],
      current: e.currentTarget.dataset.url
    })
  },

  goToPhoneDetail() {
    const { phoneInfo } = this.data
    if (phoneInfo && phoneInfo.id) {
      wx.navigateTo({
        url: `/pages/phone-detail/phone-detail?id=${phoneInfo.id}`,
        fail: () => {
          wx.showToast({ title: '无法跳转', icon: 'none' })
        }
      })
    }
  },

  onProductCardTap(e) {
    const productId = e.currentTarget.dataset.productId
    if (productId) {
      wx.navigateTo({
        url: `/pages/phone-detail/phone-detail?id=${productId}`
      })
    }
  },

  goUserHome() {
    const { userId, userName, userAvatar } = this.data
    const name = encodeURIComponent(userName || '')
    const avatar = encodeURIComponent(userAvatar || '')
    wx.navigateTo({
      url: `/pages/user-home/user-home?userId=${userId || ''}&userName=${name}&avatar=${avatar}`
    })
  },

  goMerchantHome() {
    wx.switchTab({
      url: '/pages/profile/profile'
    })
  },

  formatNow() {
    const d = new Date()
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  }
})
