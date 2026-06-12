// pages/recommend/recommend.js
const app = getApp()

// WebSocket 服务器地址
function getApiBaseUrl() {
  const baseUrl = app.globalData.baseUrl || 'http://39.106.102.144:8001'
  return String(baseUrl).replace(/\/$/, '')
}

function getWsBaseUrl() {
  return getApiBaseUrl()
    .replace(/^http:\/\//, 'ws://')
    .replace(/^https:\/\//, 'wss://')
}

// 心跳配置
const HEARTBEAT_INTERVAL = 25000
const RECONNECT_DELAY = 3000
const MAX_RECONNECT = 5
const USER_BUBBLE_MIN_WIDTH = 112
const USER_BUBBLE_MAX_WIDTH = 560
const USER_BUBBLE_HORIZONTAL_PADDING = 64

// 打字机效果配置
const TYPING_BATCH_INTERVAL = 50

/**
 * 【文本清洗函数】
 * 大模型流式返回的首块数据经常包含：
 *   - Markdown 符号：**加粗**、# 标题、* 列表项 等
 *   - 不可见 Unicode 零宽字符： (零宽空格)、‎、‍、﻿ (BOM) 等
 * 这些字符在小程序中无法渲染，会显示为 □□□□ 乱码。
 * 此函数在增量文本追加到页面之前，强制剔除这些脏字符。
 */
function sanitizeAiText(text) {
  if (!text) return ''
  return text
    // 剔除 Markdown 标记符号
    .replace(/[*#`>~\-\[\]()]/g, '')
    // 剔除不可见 Unicode 零宽字符
    .replace(/[\u200B-\u200F\uFEFF]/g, '')
    // 剔除其他控制字符（保留换行）
    .replace(/[\x00-\x09\x0B\x0C\x0E-\x1F\x7F]/g, '')
    // 剔除全角空格
    .replace(/\u3000/g, ' ')
    // 剔除 HTML 实体
    .replace(/&amp;/g, '&').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"')
    // 合并多余空行
    .replace(/\n{3,}/g, '\n\n')
    .trim()
}

function getUserBubbleTextWidth(text) {
  return Array.from(text || '').reduce((total, char) => {
    if (/[\u4e00-\u9fa5]/.test(char)) return total + 36
    if (/[A-Z0-9]/.test(char)) return total + 20
    if (/[a-z]/.test(char)) return total + 17
    if (/\s/.test(char)) return total + 12
    return total + 28
  }, 0)
}

function getUserBubbleStyle(content) {
  const contentWidth = getUserBubbleTextWidth(content)
  const bubbleWidth = Math.max(
    USER_BUBBLE_MIN_WIDTH,
    Math.min(USER_BUBBLE_MAX_WIDTH, Math.ceil(contentWidth + USER_BUBBLE_HORIZONTAL_PADDING))
  )
  return `width:${bubbleWidth}rpx;`
}

function normalizeMessageLayout(message) {
  if (!message || message.role !== 'user') {
    return message
  }
  return {
    ...message,
    bubbleStyle: getUserBubbleStyle(message.content || '')
  }
}

/**
 * 【解析AI消息文本中的Markdown链接和商品卡片】
 * 支持两种格式：
 * 1. Markdown链接格式：[商品名称](商品ID)
 * 2. 旧版标记格式：PRODUCT_CARD:商品ID
 *
 * 返回结构化节点数组，支持前端富文本渲染
 *
 * @param {string} text - 原始AI回复文本
 * @returns {Array<{type: 'text'|'link', content?: string, id?: string, text?: string}>}
 *
 * @example
 * 输入: "为您推荐 [iPhone 15 Pro](1024)，性价比很高。"
 * 输出: [
 *   {type: 'text', content: '为您推荐 '},
 *   {type: 'link', text: 'iPhone 15 Pro', id: '1024'},
 *   {type: 'text', content: '，性价比很高。'}
 * ]
 */
function parseProductCards(text) {
  if (!text) return []

  const parts = []

  // 正则表达式说明：
  // 1. Markdown链接：\[([^\]]+)\]\((\d+)\) - 匹配 [商品名称](商品ID)
  // 2. 旧版标记：PRODUCT_CARD:(\d+) - 匹配 PRODUCT_CARD:商品ID
  const markdownLinkRegex = /\[([^\]]+)\]\((\d+)\)/g
  const oldCardRegex = /PRODUCT_CARD:(\d+)/g

  let lastIndex = 0
  let match

  // 第一轮：优先解析 Markdown 链接格式
  const markdownMatches = []
  while ((match = markdownLinkRegex.exec(text)) !== null) {
    markdownMatches.push({
      index: match.index,
      length: match[0].length,
      text: match[1],      // 商品名称
      id: match[2]        // 商品ID
    })
  }

  // 如果找到 Markdown 链接，使用它们构建节点
  if (markdownMatches.length > 0) {
    for (let i = 0; i < markdownMatches.length; i++) {
      const m = markdownMatches[i]
      const prevIndex = i === 0 ? 0 : markdownMatches[i - 1].index + markdownMatches[i - 1].length

      // 添加链接前的文本
      if (m.index > prevIndex) {
        const content = text.slice(prevIndex, m.index)
        if (content.trim()) {
          parts.push({ type: 'text', content: content })
        }
      }

      // 添加链接节点
      parts.push({
        type: 'link',
        text: m.text,
        id: m.id
      })
    }

    // 添加最后一个链接后的剩余文本
    const lastMatch = markdownMatches[markdownMatches.length - 1]
    const remainingText = text.slice(lastMatch.index + lastMatch.length)
    if (remainingText.trim()) {
      parts.push({ type: 'text', content: remainingText })
    }
  } else {
    // 第二轮：如果没有 Markdown 链接，尝试解析旧版标记
    while ((match = oldCardRegex.exec(text)) !== null) {
      // 添加商品链接之前的文本
      if (match.index > lastIndex) {
        parts.push({
          type: 'text',
          content: text.slice(lastIndex, match.index)
        })
      }

      // 添加商品链接
      parts.push({
        type: 'link',
        text: `查看商品详情 →`,
        id: match[1]
      })

      lastIndex = match.index + match[0].length
    }

    // 添加剩余文本
    if (lastIndex < text.length) {
      parts.push({
        type: 'text',
        content: text.slice(lastIndex)
      })
    }
  }

  // 如果没有任何匹配，返回原文作为文本节点
  return parts.length > 0 ? parts : [{ type: 'text', content: text }]
}

Page({
  data: {
    isLoggedIn: false,
    userAvatar: '',
    messages: [],
    inputValue: '',
    scrollToView: '',
    aiTyping: false,
    streaming: false,
    showQuickReplies: true,
    uploadedImages: [],
    quickReplies: [
      '推荐一款2000元以内的手机',
      '有什么好的蓝牙耳机？',
      '推荐一台大疆无人机',
      '帮我找一个智能手环'
    ],
    showHistoryPanel: false,
    historyList: [
      { id: 1, summary: '推荐3000元以内的手机', time: '昨天 14:32' },
      { id: 2, summary: 'Apple有什么在售机型', time: '5月28日 09:15' },
      { id: 3, summary: '想找一台拍照好的手机', time: '5月25日 20:47' }
    ],
    // 动态适配样式（真机刘海屏 + 键盘）
    headerStyle: '',
    inputBarStyle: ''
  },

  _socketTask: null,
  _heartbeatTimer: null,
  _reconnectCount: 0,
  _reconnectTimer: null,
  _messageIdCounter: 0,
  _typingBuffer: '',
  _typingTimer: null,
  _currentAiMessageId: null,
  _welcomeHandled: false,
  _safeAreaBottom: 0,

  onLoad() {
    this._initLayout()
    this._checkLoginStatus()
    this._loadMessages()
  },

  /**
   * 动态计算 Header 高度和底部安全区
   * 使用 statusBarHeight + 胶囊按钮信息，精确对齐系统 UI
   */
  _initLayout() {
    const sysInfo = wx.getSystemInfoSync()
    const { statusBarHeight, navBarHeight } = app.getNavMetrics()

    // 底部安全区（iPhone 小白条）
    const safeBottom = sysInfo.safeArea
      ? Math.max(0, sysInfo.screenHeight - sysInfo.safeArea.bottom)
      : 0
    this._safeAreaBottom = safeBottom

    this.setData({
      headerStyle: `padding-top:${statusBarHeight}px;height:${navBarHeight}px;`,
      inputBarStyle: `padding-bottom:${safeBottom + 10}px;`
    })
  },

  onShow() {
    this._checkLoginStatus()
    // TabBar 页每次切回都可能需要重连
    if (this.data.isLoggedIn && !this._socketTask) {
      this._connectWebSocket()
    }
    // 重置欢迎消息标记（每次进入页面都视为首次）
    this._welcomeHandled = this.data.messages.length > 0
  },

  onHide() {
    // TabBar 页切走时断开，节省资源
    this._disconnectWebSocket()
  },

  onUnload() {
    this._disconnectWebSocket()
  },

  // ==================== 会话持久化 ====================

  _loadMessages() {
    try {
      const savedMessages = wx.getStorageSync('ai_chat_messages')
      if (savedMessages && Array.isArray(savedMessages)) {
        // 只保留最近20条消息
        const messages = savedMessages.slice(-20).map(normalizeMessageLayout)
        this.setData({ messages })
        if (messages.length > 0) {
          this._welcomeHandled = true
        }
      }
    } catch (e) {
      console.error('加载聊天记录失败', e)
    }
  },

  _saveMessages() {
    try {
      // 只保存最近20条消息
      const messagesToSave = this.data.messages.slice(-20)
      wx.setStorageSync('ai_chat_messages', messagesToSave)
    } catch (e) {
      console.error('保存聊天记录失败', e)
    }
  },

  _clearMessages() {
    try {
      wx.removeStorageSync('ai_chat_messages')
      this.setData({ messages: [] })
      this._welcomeHandled = false
    } catch (e) {
      console.error('清除聊天记录失败', e)
    }
  },

  // ==================== 登录状态 ====================

  _checkLoginStatus() {
    const token = wx.getStorageSync('token')
    const userInfo = wx.getStorageSync('userInfo')
    if (token && userInfo) {
      this.setData({
        isLoggedIn: true,
        userAvatar: userInfo.avatar || ''
      })
      // 已登录且未建立连接，发起 WebSocket
      if (!this._socketTask) {
        this._connectWebSocket()
      }
    } else {
      // 用户未登录，清除聊天记录
      this.setData({ isLoggedIn: false })
      this._clearMessages()
    }
  },

  goLogin() {
    wx.switchTab({ url: '/pages/profile/profile' })
  },

  // ==================== WebSocket 连接管理 ====================

  _connectWebSocket() {
    const token = wx.getStorageSync('token')
    if (!token) return

    const url = `${getWsBaseUrl()}/v1/ai/chat?token=${token}`

    this._socketTask = wx.connectSocket({ url })

    this._socketTask.onOpen(() => {
      this._reconnectCount = 0
      // 重连时重置欢迎消息标记，允许再次处理欢迎消息
      // 但如果是手动重连（在已有消息的情况下），可以保持 _welcomeHandled 为 true
      if (this.data.messages.length === 0) {
        this._welcomeHandled = false
      }
      this._startHeartbeat()
    })

    this._socketTask.onMessage((res) => {
      this._handleMessage(res.data)
    })

    this._socketTask.onClose((res) => {
      this._stopHeartbeat()
      if (res.code !== 1000) {
        this._scheduleReconnect()
      }
    })

    this._socketTask.onError(() => {
      this._stopHeartbeat()
    })
  },

  _disconnectWebSocket() {
    this._stopHeartbeat()
    this._clearReconnect()
    this._flushTypingBuffer()

    if (this._socketTask) {
      this._socketTask.close({ code: 1000, reason: '页面离开' })
      this._socketTask = null
    }
  },

  _scheduleReconnect() {
    if (this._reconnectCount >= MAX_RECONNECT) return
    this._clearReconnect()
    this._reconnectTimer = setTimeout(() => {
      this._reconnectCount++
      this._connectWebSocket()
    }, RECONNECT_DELAY)
  },

  _clearReconnect() {
    if (this._reconnectTimer) {
      clearTimeout(this._reconnectTimer)
      this._reconnectTimer = null
    }
  },

  // ==================== 心跳保活 ====================

  _startHeartbeat() {
    this._stopHeartbeat()
    // 服务端主动发 PING，客户端回复 PONG，此处仅维持定时器用于检测连接状态
    this._heartbeatTimer = setInterval(() => {
      if (!this._socketTask) {
        this._stopHeartbeat()
      }
    }, HEARTBEAT_INTERVAL)
  },

  _stopHeartbeat() {
    if (this._heartbeatTimer) {
      clearInterval(this._heartbeatTimer)
      this._heartbeatTimer = null
    }
  },

  // ==================== 消息处理 ====================

  _handleMessage(rawData) {
    try {
      const data = JSON.parse(rawData)

      switch (data.type) {
        case 'PING':
          this._sendRaw('PONG')
          break

        case 'SYSTEM':
          // 系统欢迎消息和审核拒绝消息
          // 检查是否是欢迎消息，如果是且已经处理过，则忽略
          if (this._welcomeHandled && data.content && data.content.includes('你好')) {
            // 这是欢迎消息且已经处理过，忽略
            return
          }

          const systemContent = sanitizeAiText(data.content)

          // 标记欢迎消息已处理
          if (data.content && data.content.includes('你好')) {
            this._welcomeHandled = true
          }

          // 如果已有AI占位符（_currentAiMessageId），更新它
          if (this._currentAiMessageId) {
            const updatedMessages = this.data.messages.map(msg => {
              if (msg.id === this._currentAiMessageId) {
                return {
                  ...msg,
                  content: systemContent,
                  typing: false
                }
              }
              return msg
            })
            this.setData({
              messages: updatedMessages,
              aiTyping: false,
              streaming: false
            })
          } else {
            // 没有AI占位符，创建新消息
            const msgId = `ai_${Date.now()}_${++this._messageIdCounter}`
            const msg = {
              id: msgId,
              role: 'ai',
              type: 'text',
              content: systemContent,
              products: [],
              typing: false
            }
            this.setData({
              messages: [...this.data.messages, msg]
            })
          }
          this._scrollToBottom()
          this._saveMessages()
          break

        case 'STREAM_CHUNK':
          // 流式增量文本，清洗后写入缓冲区
          this._typingBuffer += sanitizeAiText(data.content)
          if (!this._typingTimer) {
            this._startTypingFlush()
          }
          break

        case 'STREAM_END':
          this._flushTypingBuffer()
          this._onStreamEnd(data.products)
          break

        case 'ERROR':
          this._flushTypingBuffer()
          this._appendAiMessage(sanitizeAiText(data.content) || '抱歉，出现了错误')
          this.setData({ aiTyping: false, streaming: false })
          break

        case 'MEMORY_CLEARED':
          // 后端已清空记忆，前端也同步清空本地聊天记录
          wx.showToast({
            title: '已为您开启全新对话',
            icon: 'success',
            duration: 1500
          })
          // 清空本地消息和标记
          this._clearMessages()
          this._welcomeHandled = false
          break

        case 'NEW_CONVERSATION':
          // 后端返回的新对话欢迎消息
          const welcomeContent = sanitizeAiText(data.content || '有什么想买的电子产品？告诉我您的需求，我帮您找！')
          this._welcomeHandled = false
          // 添加欢迎消息到聊天列表
          const msgId = `ai_${Date.now()}_${++this._messageIdCounter}`
          this._currentAiMessageId = msgId
          this.setData({
            messages: [{
              id: msgId,
              role: 'ai',
              type: 'text',
              content: welcomeContent,
              products: [],
              typing: false
            }],
            aiTyping: false,
            streaming: false,
            showQuickReplies: true
          })
          this._saveMessages()
          this._scrollToBottom()
          break
      }
    } catch (e) {
      // 非 JSON 数据忽略（如心跳帧）
    }
  },

  /**
   * 打字机效果：定时将缓冲区内容批量刷新到 UI
   * 避免每个字符都 setData 导致性能问题
   */
  _startTypingFlush() {
    this._typingTimer = setInterval(() => {
      if (this._typingBuffer.length === 0) {
        this._stopTypingFlush()
        return
      }
      this._flushTypingBuffer()
    }, TYPING_BATCH_INTERVAL)
  },

  _stopTypingFlush() {
    if (this._typingTimer) {
      clearInterval(this._typingTimer)
      this._typingTimer = null
    }
  },

  /**
   * 将打字机缓冲区内容追加到当前 AI 消息并 setData
   */
  _flushTypingBuffer() {
    this._stopTypingFlush()

    if (!this._typingBuffer || !this._currentAiMessageId) {
      this._typingBuffer = ''
      return
    }

    const messageId = this._currentAiMessageId
    const delta = this._typingBuffer
    this._typingBuffer = ''

    const messages = this.data.messages
    const index = messages.findIndex(m => m.id === messageId)
    if (index === -1) return

    // 解析文本中的商品卡片标记
    const contentParts = parseProductCards((messages[index].content || '') + delta)

    this.setData({
      [`messages[${index}].content`]: (messages[index].content || '') + delta,
      [`messages[${index}].contentParts`]: contentParts,
      [`messages[${index}].typing`]: true,
      streaming: true
    })

    this._scrollToBottom()
  },

  /**
   * 新建一条 AI 消息占位
   */
  _appendAiMessage(content) {
    const msgId = `ai_${Date.now()}_${++this._messageIdCounter}`
    this._currentAiMessageId = msgId

    const msg = {
      id: msgId,
      role: 'ai',
      type: 'text',
      content: content || '',
      products: [],
      typing: !content
    }

    this.setData({
      messages: [...this.data.messages, msg],
      aiTyping: true,
      streaming: true
    })

    this._scrollToBottom()
    this._saveMessages()
  },

  /**
   * 流结束：解析商品卡片，关闭打字状态
   */
  _onStreamEnd(productsData) {
    if (!this._currentAiMessageId) {
      this.setData({ aiTyping: false, streaming: false })
      return
    }

    const messageId = this._currentAiMessageId
    this._currentAiMessageId = null

    // 解析商品数据
    let products = []
    if (productsData && productsData.products) {
      products = productsData.products.map(p => ({
        id: p.id,
        name: p.name || '',
        brand: p.brand || '',
        price: p.price || 0,
        conditionText: p.conditionText || '',
        stock: p.stock || 0,
        image: p.image || ''
      }))
    }

    const messages = this.data.messages
    const index = messages.findIndex(m => m.id === messageId)
    if (index !== -1) {
      const updates = {
        [`messages[${index}].typing`]: false,
        aiTyping: false,
        streaming: false
      }
      if (products.length > 0) {
        updates[`messages[${index}].products`] = products
      }
      this.setData(updates)
    } else {
      this.setData({ aiTyping: false, streaming: false })
    }

    this.setData({ showQuickReplies: false })
    this._scrollToBottom()
    this._saveMessages()
  },

  // ==================== 用户操作 ====================

  onInput(e) {
    this.setData({ inputValue: e.detail.value })
  },

  /**
   * 键盘弹起：接管键盘高度，手动定位输入栏
   * adjust-position="{{false}}" 已禁止系统自动上推页面
   */
  onKeyboardHeightChange(e) {
    const kbHeight = e.detail.height || 0
    if (kbHeight > 0) {
      this.setData({
        inputBarStyle: `padding-bottom:${kbHeight}px;`
      })
      this._scrollToBottom()
    } else {
      this.setData({
        inputBarStyle: `padding-bottom:${this._safeAreaBottom + 10}px;`
      })
    }
  },

  onInputFocus() {
    setTimeout(() => this._scrollToBottom(), 200)
  },

  onInputBlur() {
    // 键盘收起时恢复底部安全区间距
    this.setData({
      inputBarStyle: `padding-bottom:${this._safeAreaBottom + 10}px;`
    })
  },

  hideKeyboard() {
    wx.hideKeyboard()
  },

  sendMessage() {
    const text = this.data.inputValue.trim()
    const uploadedImages = this.data.uploadedImages

    // 如果AI正在回复，点击按钮停止AI输出
    if (this.data.aiTyping) {
      this._stopAiResponse()
      return
    }

    // 检查是否有内容发送（文本或图片）
    if (!text && uploadedImages.length === 0) {
      return
    }

    this._doSendMessage(text, uploadedImages)
    this.setData({ 
      inputValue: '', 
      uploadedImages: [],  // 清空已上传的图片
      showQuickReplies: false 
    })
  },

  _stopAiResponse() {
    // 停止AI输出
    this._flushTypingBuffer()
    this._onStreamEnd(null)
    wx.showToast({
      title: '已停止输出',
      icon: 'none',
      duration: 1000
    })
  },

  sendQuickReply(e) {
    const text = e.currentTarget.dataset.text
    if (!text) return

    // 如果AI正在回复，点击按钮停止AI输出
    if (this.data.aiTyping) {
      this._stopAiResponse()
      return
    }

    this._doSendMessage(text)
    this.setData({ showQuickReplies: false })
  },

  // ==================== 图片上传功能 ====================

  chooseImage() {
    // 如果AI正在回复，点击按钮停止AI输出
    if (this.data.aiTyping) {
      this._stopAiResponse()
      return
    }

    const { chooseImageWithPermission } = require('../../utils/media-permission.js')
    chooseImageWithPermission({
      count: 3 - this.data.uploadedImages.length,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const newImages = [...this.data.uploadedImages, ...res.tempFilePaths]
        this.setData({ uploadedImages: newImages.slice(0, 3) })
      },
      fail: (err) => {
        console.error('选择图片失败', err)
        wx.showToast({ title: '请检查图片权限', icon: 'none' })
      }
    })
  },

  removeImage(e) {
    const index = e.currentTarget.dataset.index
    const images = [...this.data.uploadedImages]
    images.splice(index, 1)
    this.setData({ uploadedImages: images })
  },

  clearImages() {
    this.setData({ uploadedImages: [] })
  },

  _doSendMessage(text, uploadedImages = []) {
    // 判断消息类型：纯图片 vs 文本（可能附带图片）
    const hasText = text && text.trim().length > 0
    const hasImages = uploadedImages.length > 0

    // 纯图片消息拦截：小太暂不支持看图
    if (hasImages && !hasText) {
      const msgId = `ai_${Date.now()}_${++this._messageIdCounter}`
      const msg = {
        id: msgId,
        role: 'ai',
        type: 'text',
        content: '小太目前还在学习看图，请直接用文字描述您的需求哦~',
        products: [],
        typing: false
      }
      this.setData({
        messages: [...this.data.messages, msg],
        aiTyping: false,
        streaming: false
      })
      this._scrollToBottom()
      this._saveMessages()
      return
    }

    // 添加用户消息（纯图片已被拦截，到达此处一定有文本）
    const userMsg = {
      id: `user_${Date.now()}_${++this._messageIdCounter}`,
      role: 'user',
      type: 'text',
      content: text,
      bubbleStyle: getUserBubbleStyle(text),
      images: uploadedImages
    }

    this.setData({
      messages: [...this.data.messages, userMsg],
      aiTyping: true,
      streaming: true
    })

    this._scrollToBottom()
    this._saveMessages()

    // 创建 AI 占位消息
    this._appendAiMessage('')

    // 发送消息
    if (uploadedImages.length > 0) {
      // 如果有图片，先上传图片再发送文本
      this._uploadImagesAndSend(uploadedImages, text)
    } else {
      // 只发送文本
      this._sendRaw(text)
    }
  },

  /**
   * 上传图片并发送文本消息
   */
  _uploadImagesAndSend(images, text) {
    let uploadedCount = 0
    const uploadedUrls = []

    wx.showLoading({ title: '正在上传图片...', mask: true })

    // 逐个上传图片
    const uploadNext = (index) => {
      if (index >= images.length) {
        wx.hideLoading()
        // 所有图片上传完成，发送消息
        const messageWithImages = {
          type: 'TEXT_WITH_IMAGES',
          text: text,
          images: uploadedUrls
        }
        this._sendRaw(JSON.stringify(messageWithImages))
        return
      }

      wx.uploadFile({
        url: `${getApiBaseUrl()}/v1/upload/image/user`,
        filePath: images[index],
        name: 'file',
        header: {
          Authorization: `Bearer ${app.globalData.token || wx.getStorageSync('token') || ''}`
        },
        success: (res) => {
          try {
            const data = JSON.parse(res.data)
            if (data.code === 0 || data.code === 200) {
              uploadedUrls.push(data.url || data.data?.url || data.data?.imageUrl || data.data)
            }
          } catch (e) {
            console.error('解析上传响应失败', e)
          }
          uploadedCount++
          uploadNext(index + 1)
        },
        fail: (err) => {
          console.error('上传图片失败', err)
          wx.hideLoading()
          wx.showToast({ title: '图片上传失败', icon: 'none' })
          // 即使上传失败，也发送文本
          this._sendRaw(text)
        }
      })
    }

    uploadNext(0)
  },

  _sendRaw(text) {
    if (this._socketTask) {
      this._socketTask.send({ data: text })
    }
  },

  // ==================== 导航 ====================

  goProductDetail(e) {
    const id = e.currentTarget.dataset.id
    if (id) {
      wx.navigateTo({ url: `/pages/listing-detail/listing-detail?id=${id}` })
    }
  },

  /**
   * 预览用户发送的图片
   */
  previewImage(e) {
    const src = e.currentTarget.dataset.src
    const list = e.currentTarget.dataset.list || [src]
    wx.previewImage({
      current: src,
      urls: list
    })
  },

  /**
   * 开始新对话
   * 点击"新对话"按钮时调用，向后端发送清空记忆指令
   */
  startNewConversation() {
    // 如果AI正在回复，先停止
    if (this.data.aiTyping) {
      this._stopAiResponse()
    }

    // 显示加载提示
    wx.showLoading({ title: '正在开启新对话...', mask: true })

    // 如果WebSocket未连接，先连接
    if (!this._socketTask) {
      this._connectWebSocket()
      // 等待连接建立后发送清空指令
      setTimeout(() => {
        this._sendClearMemoryCommand()
        wx.hideLoading()
      }, 1500)
    } else {
      // 直接发送清空记忆指令
      this._sendClearMemoryCommand()
      wx.hideLoading()
    }
  },

  /**
   * 发送清空记忆指令到后端
   * 指令格式：{"type": "CLEAR_MEMORY"}
   */
  _sendClearMemoryCommand() {
    if (this._socketTask) {
      this._socketTask.send({
        data: JSON.stringify({ type: 'CLEAR_MEMORY' })
      })
    }
  },

  // ==================== 滚动 ====================

  /**
   * 滚动到底部：通过 scroll-into-view 定位到锚点元素
   */
  _scrollToBottom() {
    this.setData({ scrollToView: 'msg-anchor' })
  },

  // ==================== 历史会话面板 ====================

  toggleHistoryPanel() {
    this.setData({ showHistoryPanel: !this.data.showHistoryPanel })
  },

  closeHistoryPanel() {
    this.setData({ showHistoryPanel: false })
  },

  switchHistory(e) {
    const id = e.currentTarget.dataset.id
    this.setData({ showHistoryPanel: false })
    wx.showToast({ title: `切换到会话 ${id}`, icon: 'none' })
  }
})

