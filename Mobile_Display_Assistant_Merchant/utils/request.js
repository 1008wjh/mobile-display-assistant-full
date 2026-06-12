const app = getApp()

function request(options) {
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.baseUrl + options.url,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        'Authorization': app.globalData.token ? `Bearer ${app.globalData.token}` : ''
      },
      success(res) {
        if (res.statusCode === 200) {
          const { code, data, message } = res.data
          if (code === 200) {
            resolve(data)
          } else {
            wx.showToast({ title: message || '请求失败', icon: 'none' })
            reject(new Error(message))
          }
        } else if (res.statusCode === 401) {
          wx.removeStorageSync('merchant_token')
          wx.removeStorageSync('merchant_info')
          app.globalData.token = ''
          wx.reLaunch({ url: '/pages/login/login' })
          const err = new Error('登录已过期')
          err.isAuthError = true
          reject(err)
        } else {
          wx.showToast({ title: res.data?.message || '服务器错误', icon: 'none' })
          reject(new Error(res.data?.message))
        }
      },
      fail(err) {
        wx.showToast({ title: '网络连接失败', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = { request }
