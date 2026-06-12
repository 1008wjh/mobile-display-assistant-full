const TencentCloudChat = require('@tencentcloud/chat')
const { MERCHANT_BASE_URL } = require('./config.js')

let imReady = false
let loginCallback = null
let onMessageCallback = null
let badgeRefreshCallback = null
let imInstance = null

function notifyBadgeRefresh(payload) {
  if (badgeRefreshCallback) {
    badgeRefreshCallback(payload || {})
  }
}

function initIM(sdkAppId, userId, userSig, callback) {
  imInstance = TencentCloudChat.create({ SDKAppID: Number(sdkAppId) })
  const imUserId = String(userId || '').startsWith('merchant_') ? String(userId) : 'merchant_' + userId

  imInstance.login({
    userID: imUserId,
    userSig: userSig
  }).then(() => {
    console.log('[IM] 商家端登录成功')
    imReady = true
    if (callback) callback(true)

    imInstance.on(TencentCloudChat.EVENT.MESSAGE_RECEIVED, function(event) {
      const messages = event.data || []
      if (messages.length > 0) {
        notifyBadgeRefresh({ source: 'message_received' })
      }
      messages.forEach(msg => {
        if (msg.type === TencentCloudChat.TYPES.MSG_TEXT) {
          console.log('[IM] 商家端收到消息:', msg.payload.text)
          if (onMessageCallback) {
            onMessageCallback({
              fromAccount: msg.from,
              content: msg.payload.text,
              msgKey: msg.sequence + '_' + msg.random
            })
          }
        } else if (msg.type === TencentCloudChat.TYPES.MSG_IMAGE) {
          console.log('[IM] 商家端收到图片消息')
          if (onMessageCallback) {
            const imageUrl = msg.payload.imageInfoArray?.[2]?.imageUrl
                              || msg.payload.imageInfoArray?.[1]?.imageUrl
                              || msg.payload.imageInfoArray?.[0]?.imageUrl
                              || ''
            onMessageCallback({
              fromAccount: msg.from,
              content: imageUrl,
              msgKey: msg.sequence + '_' + msg.random,
              msgType: 'image'
            })
          }
        }
      })
    })

    imInstance.on(TencentCloudChat.EVENT.MESSAGE_READ_BY_PEER, function(event) {
      console.log('[IM] 消息已读:', event.data)
    })

    if (TencentCloudChat.EVENT.CONVERSATION_LIST_UPDATED) {
      imInstance.on(TencentCloudChat.EVENT.CONVERSATION_LIST_UPDATED, function(event) {
        notifyBadgeRefresh({ source: 'conversation_list_updated', data: event.data })
      })
    }

    if (TencentCloudChat.EVENT.TOTAL_UNREAD_MESSAGE_COUNT_UPDATED) {
      imInstance.on(TencentCloudChat.EVENT.TOTAL_UNREAD_MESSAGE_COUNT_UPDATED, function(event) {
        notifyBadgeRefresh({ source: 'total_unread_updated', data: event.data })
      })
    }

    imInstance.on(TencentCloudChat.EVENT.SDK_NOT_READY, function(event) {
      console.log('[IM] SDK not ready:', event.data)
      imReady = false
    })

    imInstance.on(TencentCloudChat.EVENT.KICKED_OUT, function(event) {
      console.log('[IM] 被踢出:', event.data)
      imReady = false
    })

    imInstance.on(TencentCloudChat.EVENT.SDK_READY, function() {
      console.log('[IM] SDK ready')
      imReady = true
      notifyBadgeRefresh({ source: 'sdk_ready' })
    })

  }).catch(err => {
    console.error('[IM] 商家端登录失败:', err)
    if (callback) callback(false)
  })
}

function sendTextMessage(toAccount, content, callback) {
  if (!imInstance || !imReady) {
    if (callback) callback({ code: -1, message: 'IM未初始化' })
    return
  }

  const targetUserId = toAccount.startsWith('user_') ? toAccount : 'user_' + toAccount

  const message = imInstance.createTextMessage({
    to: targetUserId,
    conversationType: TencentCloudChat.TYPES.CONV_C2C,
    payload: { text: content }
  })

  imInstance.sendMessage(message).then(res => {
    console.log('[IM] 商家端发送文本成功:', res)
    if (callback) callback({ code: 0, messageId: res.data.messageID })
  }).catch(err => {
    console.error('[IM] 商家端发送文本失败:', err)
    if (callback) callback({ code: -2, message: err.message })
  })
}

function sendImageMessage(toAccount, imagePath, callback) {
  if (!imInstance || !imReady) {
    if (callback) callback({ code: -1, message: 'IM未初始化' })
    return
  }

  const targetUserId = toAccount.startsWith('user_') ? toAccount : 'user_' + toAccount

  const message = imInstance.createImageMessage({
    to: targetUserId,
    conversationType: TencentCloudChat.TYPES.CONV_C2C,
    payload: {
      file: imagePath
    }
  })

  imInstance.sendMessage(message).then(res => {
    console.log('[IM] 商家端发送图片成功:', res)
    if (callback) callback({ code: 0, messageId: res.data.messageID })
  }).catch(err => {
    console.error('[IM] 商家端发送图片失败:', err)
    if (callback) callback({ code: -2, message: err.message })
  })
}

function setOnMessageListener(callback) {
  onMessageCallback = callback
}

function setBadgeRefreshListener(callback) {
  badgeRefreshCallback = callback
}

function logout() {
  if (imInstance) {
    imInstance.logout()
    imReady = false
    imInstance = null
  }
}

function isReady() {
  return imReady
}

function setLoginSuccessCallback(callback) {
  loginCallback = callback
}

module.exports = {
  initIM,
  sendTextMessage,
  sendImageMessage,
  setOnMessageListener,
  setBadgeRefreshListener,
  logout,
  isReady,
  setLoginSuccessCallback,
  MERCHANT_BASE_URL
}
