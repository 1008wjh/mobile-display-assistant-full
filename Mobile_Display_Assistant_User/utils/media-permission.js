const PROMPT_KEY = 'media_permission_prompted_v1'

function showFirstUsePrompt() {
  if (wx.getStorageSync(PROMPT_KEY)) {
    return Promise.resolve()
  }

  return new Promise((resolve, reject) => {
    wx.showModal({
      title: '权限提示',
      content: '首次使用拍照或从相册选择图片时，需要您授权访问相机/相册。授权后后续不会重复提示。',
      confirmText: '继续',
      cancelText: '取消',
      success(res) {
        if (res.confirm) {
          wx.setStorageSync(PROMPT_KEY, true)
          resolve()
        } else {
          reject(new Error('用户取消媒体权限提示'))
        }
      },
      fail: reject
    })
  })
}

function isPermissionError(err) {
  const message = (err && err.errMsg) || String(err || '')
  return /auth deny|authorize|permission|scope\.camera|camera/i.test(message)
}

function showOpenSettingPrompt() {
  wx.showModal({
    title: '权限未开启',
    content: '请在设置中开启相机或相册权限后重试。',
    confirmText: '去设置',
    cancelText: '取消',
    success(res) {
      if (res.confirm) {
        wx.openSetting()
      }
    }
  })
}

function chooseWithPermission(apiName, options) {
  const { success, fail, complete, ...chooseOptions } = options || {}

  showFirstUsePrompt()
    .then(() => {
      wx[apiName]({
        ...chooseOptions,
        success,
        fail(err) {
          if (isPermissionError(err)) {
            showOpenSettingPrompt()
          }
          if (fail) fail(err)
        },
        complete
      })
    })
    .catch(err => {
      if (fail) fail(err)
      if (complete) complete(err)
    })
}

function chooseMediaWithPermission(options) {
  chooseWithPermission('chooseMedia', options)
}

function chooseImageWithPermission(options) {
  chooseWithPermission('chooseImage', options)
}

module.exports = {
  chooseMediaWithPermission,
  chooseImageWithPermission
}
