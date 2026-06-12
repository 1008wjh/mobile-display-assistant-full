// pages/edit-profile/edit-profile.js
const app = getApp()

Page({
  data: {
    statusBarHeight: 0,
    navBarHeight: 0,
    navPaddingTop: 0,
    form: {
      nickname: '',
      phone: '',
      bio: '',
      avatar: ''
    },
    saving: false
  },

  onLoad() {
    const { statusBarHeight, navBarHeight, navPaddingTop } = app.getNavMetrics()
    this.setData({ statusBarHeight, navBarHeight, navPaddingTop })
    this.loadProfile()
  },

  loadProfile() {
    app.request({ url: '/user/profile', auth: true, useUserModule: true }).then(data => {
      this.setData({
        form: {
          nickname: data.nickname || '',
          phone: data.phone || '',
          bio: data.bio || '',
          avatar: data.avatar || ''
        }
      })
    }).catch(() => {
      wx.showToast({ title: '加载失败', icon: 'none' })
    })
  },

  onNicknameInput(e) {
    this.setData({ 'form.nickname': e.detail.value })
  },

  onPhoneInput(e) {
    this.setData({ 'form.phone': e.detail.value })
  },

  onBioInput(e) {
    this.setData({ 'form.bio': e.detail.value })
  },

  onChooseAvatar(e) {
    const tempPath = e.detail.avatarUrl
    if (!tempPath) {
      wx.showToast({ title: '获取头像失败，请重试', icon: 'none' })
      return
    }
    this.setData({ 'form.avatar': tempPath })
  },

  onNicknameBlur(e) {
    // type="nickname" 在 blur 时也会触发，确保拿到值
    if (e.detail.value) {
      this.setData({ 'form.nickname': e.detail.value })
    }
  },

  save() {
    const { form, saving } = this.data
    if (saving) return
    if (!form.nickname.trim()) {
      wx.showToast({ title: '昵称不能为空', icon: 'none' })
      return
    }
    this.setData({ saving: true })

    const doSave = (avatarUrl) => {
      app.request({
        url: '/user/profile',
        method: 'PUT',
        data: { nickname: form.nickname, phone: form.phone, bio: form.bio, avatar: avatarUrl },
        auth: true,
        useUserModule: true
      }).then(() => {
        const userInfo = app.globalData.userInfo || {}
        app.globalData.userInfo = { ...userInfo, nickname: form.nickname, avatar: avatarUrl }
        wx.setStorageSync('userInfo', app.globalData.userInfo)
        wx.showToast({ title: '保存成功', icon: 'success' })
        setTimeout(() => wx.navigateBack(), 1500)
      }).catch(() => {
        this.setData({ saving: false })
        wx.showToast({ title: '保存失败，请重试', icon: 'none' })
      })
    }

    // 如果头像是临时路径（以 wxfile:// 或 http://tmp 开头），先上传到用户模块
    const avatar = form.avatar
    const isTempPath = avatar && (avatar.startsWith('wxfile://') || avatar.includes('/tmp/') || !/^https?:\/\//.test(avatar))
    if (isTempPath) {
      wx.uploadFile({
        url: `${app.globalData.userBaseUrl}/upload/image/user`,
        filePath: avatar,
        name: 'file',
        header: { Authorization: `Bearer ${app.globalData.token}` },
        success: (uploadRes) => {
          try {
            const result = JSON.parse(uploadRes.data)
            if (result.code === 200 && result.data && result.data.url) {
              doSave(result.data.url)
            } else {
              // 上传失败，保留原头像
              const oldAvatar = app.globalData.userInfo?.avatar || ''
              doSave(oldAvatar)
            }
          } catch {
            const oldAvatar = app.globalData.userInfo?.avatar || ''
            doSave(oldAvatar)
          }
        },
        fail: () => {
          // 上传失败，保留原头像
          const oldAvatar = app.globalData.userInfo?.avatar || ''
          doSave(oldAvatar)
        }
      })
    } else {
      doSave(avatar)
    }
  },

  goBack() {
    wx.navigateBack()
  }
})
