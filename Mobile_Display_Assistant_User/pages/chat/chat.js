const app = getApp()
const imService = require('../../utils/im-service.js')

Page({
  data: {
    conversationId: null,
    merchantId: null,
    userName: '商家',
    opponentAvatar: '',
    userAvatar: '',
    phoneInfo: null,
    phoneCardSent: false,
    messages: [],
    inputValue: '',
    scrollToMessage: '',
    lastMessageId: 0,
    keyboardHeight: 0,
    imagePath: '',
    hasMoreHistory: true,
    loadingHistory: false,
    useImPolling: true
  },

  onLoad(options) {
    const merchantId = Number(options.merchantId || options.targetUserId || 0) || null
    const displayName = options.userName || options.merchantName || '商家'
    const avatar = options.opponentAvatar || options.merchantAvatar || ''
    const phoneInfoParam = options.phoneInfo || options.productInfo

    if (options.conversationId) {
      this.setData({
        conversationId: Number(options.conversationId),
        merchantId,
        userName: decodeURIComponent(displayName),
        // 保存实际的商家 IM 账号，用于发送消息
        opponentImAccount: merchantId ? 'merchant_' + merchantId : null
      })
    }

    if (avatar) {
      const decodedAvatar = decodeURIComponent(avatar)
      // 只有当头像是有效的COS URL时才使用，否则后续通过接口补充
      if (decodedAvatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(decodedAvatar)) {
        this.setData({ opponentAvatar: decodedAvatar })
      }
    }

    // 用户头像
    const userInfo = app.globalData.userInfo
    if (userInfo && userInfo.avatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(userInfo.avatar)) {
      this.setData({ userAvatar: userInfo.avatar })
    }

    // 商品卡片信息
    if (phoneInfoParam) {
      try {
        const phoneInfo = JSON.parse(decodeURIComponent(phoneInfoParam))
        this.setData({ phoneInfo })
      } catch (e) {}
    }

    // 如果没有 conversationId 但有 targetUserId，先发起会话
    if (!options.conversationId && options.targetUserId) {
      this.startConversation(options.targetUserId, options.offerId)
    }

    imService.setOnMessageListener(this.handleNewMessage.bind(this))

    // 监听键盘高度变化
    this._onKeyboardHeightChange = (res) => {
      const keyboardHeight = res.height
      this.setData({ keyboardHeight })
      if (keyboardHeight > 0) {
        setTimeout(() => this.scrollToBottom(), 100)
      }
    }
    wx.onKeyboardHeightChange(this._onKeyboardHeightChange)

    if (options.conversationId) {
      this.fetchMessageHistory()
    }
  },

  startConversation(merchantId, offerId) {
    wx.showLoading({ title: '加载中...', mask: true })

    app.request({
      url: '/user/conversations/start-with-merchant',
      method: 'POST',
      data: { merchantId: Number(merchantId) },
      auth: true,
      useUserModule: true
    }).then(result => {
      wx.hideLoading()

      this.setData({
        conversationId: result.conversationId,
        merchantId: result.merchantId || Number(merchantId),
        userName: decodeURIComponent(result.merchantName || '商家'),
        opponentAvatar: result.merchantAvatar || '',
        opponentImAccount: 'merchant_' + (result.merchantId || Number(merchantId))
      })

      // 如果有商品ID，获取商品详情
      if (offerId) {
        app.request({
          url: `/phones/merchant/${offerId}`,
          auth: true,
          useUserModule: true
        }).then(data => {
          const productInfo = {
            id: data.id,
            phoneName: data.phoneName,
            price: data.price,
            skuSpecs: data.skuSpecs,
            image: data.images && data.images[0] || '',
            autoSend: true
          }
          this.setData({ phoneInfo: productInfo })
        }).catch(() => {})
      }

      this.fetchMessageHistory()
    }).catch(() => {
      wx.hideLoading()
      wx.showToast({ title: '发起聊天失败', icon: 'none' })
    })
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
    // 取消键盘高度监听
    if (this._onKeyboardHeightChange) {
      wx.offKeyboardHeightChange(this._onKeyboardHeightChange)
    }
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
    wx.showLoading({ title: '加载中' })
    app.request({
      url: `/user/conversations/${this.data.conversationId}/messages`,
      data: { limit: 50 },
      auth: true,
      useUserModule: true
    }).then(messages => {
      const list = messages || []
      const formatted = this.formatMessages(list)
      const merchantMessage = formatted.find(item => item.senderType !== 1 && item.senderId)
      this.setData({
        messages: formatted,
        merchantId: this.data.merchantId || (merchantMessage ? merchantMessage.senderId : null),
        lastMessageId: list.length > 0 ? list[list.length - 1].id : 0,
        hasMoreHistory: list.length >= 50
      })
      setTimeout(() => this.scrollToBottom(), 100)
      this.syncMessageBadge()
      // 若商家头像尚未加载（URL参数未传或为临时路径），从会话列表补充
      if (!this.data.opponentAvatar) {
        this.fetchOpponentAvatarFromList()
      }
      wx.hideLoading()
    }).catch(() => {
      wx.hideLoading()
    })
  },

  fetchNewMessages(scrollOnNew) {
    if (!this.data.conversationId || !this.data.lastMessageId) return
    const afterId = this.data.lastMessageId > 1000000000000 ? 0 : this.data.lastMessageId

    app.request({
      url: `/user/conversations/${this.data.conversationId}/messages`,
      data: { after: afterId, limit: 50 },
      auth: true,
      useUserModule: true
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

    const firstMessage = this.data.messages[0]
    this.setData({ loadingHistory: true })
    app.request({
      url: `/user/conversations/${this.data.conversationId}/messages`,
      data: { before: firstMessage.id, limit: 50 },
      auth: true,
      useUserModule: true
    }).then(messages => {
      const older = messages || []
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
    const currentUserId = app.globalData.userInfo?.id

    return messages.map((msg, index) => {
      let showTime = false
      if (index === 0) {
        // 与上一批最后一条消息比较，而不是与自身批次的第一条比较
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

      // 根据发送者ID判断消息方向，统一转为字符串比较避免类型不一致
      if (msg.senderId != null && currentUserId != null) {
        msg.senderType = String(msg.senderId) === String(currentUserId) ? 1 : 2
      } else if (!msg.senderType) {
        msg.senderType = 2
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

  handleNewMessage(imMessage) {
    if (!this.data.conversationId) return
    setTimeout(() => this.fetchNewMessages(true), 300)
  },

  // 当头像 URL 未从路由参数传入时，从会话列表接口补充商家头像
  fetchOpponentAvatarFromList() {
    app.request({
      url: '/user/conversations',
      data: { page: 1, limit: 100 },
      auth: true,
      useUserModule: true
    }).then(res => {
      const list = res && res.list ? res.list : []
      const conv = list.find(item => item.id === this.data.conversationId || item.id === Number(this.data.conversationId))
      if (conv && conv.merchantAvatar && /^https:\/\/displayphone-1254057461\.cos\.ap-beijing\.myqcloud\.com\//.test(conv.merchantAvatar)) {
        this.setData({ opponentAvatar: conv.merchantAvatar })
        if (conv.merchantId && !this.data.merchantId) {
          this.setData({ merchantId: conv.merchantId })
        }
      }
    }).catch(() => {})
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

  // 发送商品卡片
  sendPhoneCard() {
    const { phoneInfo } = this.data
    if (!phoneInfo || this.data.phoneCardSent) return

    // 从 skuSpecs 构建规格文本
    let specText = ''
    if (phoneInfo.skuSpecs) {
      const specs = typeof phoneInfo.skuSpecs === 'string' ? JSON.parse(phoneInfo.skuSpecs) : phoneInfo.skuSpecs
      specText = Object.values(specs).filter(Boolean).join(' / ')
    }

    const cardContent = {
      type: 'product_card',
      id: phoneInfo.id,
      name: phoneInfo.phoneName || phoneInfo.name,
      price: phoneInfo.price,
      image: phoneInfo.image,
      spec: specText
    }

    const messageContent = JSON.stringify(cardContent)
    const localId = Date.now()

    this.addMessageToList({
      id: localId,
      senderType: 1,
      content: messageContent,
      msgType: 1,
      createdAt: new Date().toISOString(),
      isProductCard: true,
      productCardData: cardContent,
      timeFormatted: this.formatNow(),
      showTime: false,
      sendStatus: 'sending'
    })

    this.sendTextMessage(messageContent, localId, () => {
      this.notifyMerchantByIM(messageContent)
      this.setData({ phoneCardSent: true, phoneInfo: null })
      wx.showToast({ title: '已发送', icon: 'none' })
    })
  },

  // 移除商品卡片
  removePhoneInfo() {
    this.setData({ phoneInfo: null, phoneCardSent: false })
  },

  // 点击商品卡片
  onProductCardTap(e) {
    const productId = e.currentTarget.dataset.productId
    if (productId) {
      wx.navigateTo({
        url: `/pages/listing-detail/listing-detail?id=${productId}`
      })
    }
  },

  // 长按消息
  onMessageLongPress(e) {
    const { messageId, senderType } = e.currentTarget.dataset
    
    if (senderType !== 1) {
      wx.showToast({ title: '只能撤回自己发送的消息', icon: 'none' })
      return
    }
    
    const message = this.data.messages.find(m => m.id == messageId)
    if (!message) return
    
    // 检查时间（2分钟）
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

  // 撤回消息
  revokeMessage(messageId) {
    app.request({
      url: `/user/conversations/${this.data.conversationId}/messages/${messageId}/revoke`,
      method: 'DELETE',
      auth: true,
      useUserModule: true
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

  // 添加消息到列表
  addMessageToList(msg) {
    const messages = [...this.data.messages, msg]
    const nextData = { messages }
    if (msg.id && msg.id < 1000000000000) {
      nextData.lastMessageId = msg.id
    }
    this.setData(nextData)
    this.scrollToBottom()
  },

  // 更新消息发送状态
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
    const { inputValue, imagePath } = this.data
    if (!inputValue.trim() && !imagePath) return

    if (imagePath) {
      this.uploadAndSendImage(imagePath)
      this.setData({ imagePath: '' })
    } else {
      const content = inputValue.trim()
      const localId = Date.now()

      // 先添加乐观消息，显示发送中状态
      const msg = {
        id: localId,
        senderType: 1,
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

      this.sendTextMessage(content, localId, () => {
        this.notifyMerchantByIM(content)
      })
    }
  },

  uploadAndSendImage(imagePath) {
    const localId = Date.now()

    // 先添加乐观消息
    const msg = {
      id: localId,
      senderType: 1,
      content: imagePath,
      msgType: 2,
      createdAt: new Date().toISOString(),
      timeFormatted: this.formatNow(),
      showTime: false,
      sendStatus: 'sending'
    }
    this.setData({ messages: [...this.data.messages, msg] })
    this.scrollToBottom()
    this.uploadImageAndSaveMessage(imagePath, localId)
    return

    if (imService.isReady()) {
      const toAccount = this.data.opponentImAccount || ('merchant_' + this.data.conversationId)
      imService.sendImageMessage(toAccount, imagePath, (res) => {
        this.updateMessageStatus(localId, res.code === 0 ? 'sent' : 'failed')
        if (res.code !== 0) {
          wx.showToast({ title: '发送失败', icon: 'none' })
        }
      })
    } else {
      const baseUrl = app.globalData.userBaseUrl || `${app.globalData.baseUrl || 'http://39.106.102.144:8001'}/v1`
      wx.uploadFile({
        url: `${String(baseUrl).replace(/\/$/, '')}/user/conversations/${this.data.conversationId}/messages`,
        filePath: imagePath,
        name: 'image',
        header: { 'Authorization': 'Bearer ' + wx.getStorageSync('token') },
        success: (res) => {
          try {
            const data = JSON.parse(res.data)
            if (data.code === 200 || data.code === 0) {
              // 更新消息内容为服务器返回的 URL
              const messages = this.data.messages.map(m => {
                if (m.id === localId) {
                  return { ...m, content: data.data?.imageUrl || data.data, sendStatus: 'sent' }
                }
                return m
              })
              this.setData({ messages })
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
    }
  },

  uploadImageAndSaveMessage(imagePath, localId) {
    const baseUrl = app.globalData.baseUrl || 'http://39.106.102.144:8001'
    wx.uploadFile({
      url: baseUrl + '/v1/upload/image/user',
      filePath: imagePath,
      name: 'file',
      header: { 'Authorization': 'Bearer ' + wx.getStorageSync('token') },
      success: (res) => {
        try {
          const data = JSON.parse(res.data)
          if (data.code === 200 || data.code === 0) {
            const imageUrl = data.data?.url || data.data?.imageUrl || data.data
            this.sendTextMessage(imageUrl, localId, () => {
              this.notifyMerchantByIM(imageUrl)
            }, 2)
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

  sendTextMessage(content, localId, afterSaved, msgType = 1) {
    app.request({
      url: `/user/conversations/${this.data.conversationId}/messages`,
      method: 'POST',
      data: { content: content, msgType },
      auth: true,
      useUserModule: true
    }).then(data => {
      if (data && data.id) {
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
      } else if (localId) {
        this.updateMessageStatus(localId, 'sent')
      }
      if (afterSaved) {
        afterSaved(data)
      }
    }).catch(() => {
      if (localId) {
        this.updateMessageStatus(localId, 'failed')
      }
    })
  },

  notifyMerchantByIM(content) {
    if (!imService.isReady()) return
    const toAccount = this.data.opponentImAccount || ('merchant_' + this.data.conversationId)
    imService.sendTextMessage(toAccount, content, () => {})
  },

  onFocus() {
    setTimeout(() => this.scrollToBottom(), 100)
  },

  onBlur() {
    // 键盘高度由wx.onKeyboardHeightChange统一处理
  },

  hideKeyboard() {
    wx.hideKeyboard()
  },

  scrollToBottom() {
    const msgs = this.data.messages
    if (msgs.length > 0) {
      this.setData({ scrollToMessage: `msg-${msgs[msgs.length - 1].id}` })
    }
  },

  previewImage(e) {
    wx.previewImage({
      urls: [e.currentTarget.dataset.url],
      current: e.currentTarget.dataset.url
    })
  },

  goBack() {
    wx.navigateBack()
  },

  goMerchantShop() {
    const { merchantId, userName, opponentAvatar } = this.data
    if (!merchantId) {
      wx.showToast({ title: '商家信息缺失', icon: 'none' })
      return
    }
    const name = encodeURIComponent(userName || '商家')
    const logo = encodeURIComponent(opponentAvatar || '')
    wx.navigateTo({
      url: `/pages/merchant-shop/merchant-shop?merchantId=${merchantId}&merchantName=${name}&logo=${logo}`
    })
  },

  goUserHome() {
    wx.switchTab({
      url: '/pages/profile/profile'
    })
  },

  goToPhoneDetail() {
    if (this.data.phoneInfo && this.data.phoneInfo.id) {
      wx.navigateTo({
        url: `/pages/listing-detail/listing-detail?id=${this.data.phoneInfo.id}`
      })
    }
  },

  formatNow() {
    const d = new Date()
    return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  }
})
