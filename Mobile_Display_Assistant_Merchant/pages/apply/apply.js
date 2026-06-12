const { request } = require('../../utils/request')
const { chooseMediaWithPermission } = require('../../utils/media-permission')

Page({
  data: {
    form: {
      shopName: '',
      contactPhone: '',
      licenseImage: '',
      description: ''
    },
    submitting: false
  },

  onInput(e) {
    const { field } = e.currentTarget.dataset
    this.setData({ [`form.${field}`]: e.detail.value })
  },

  onChooseLicense() {
    chooseMediaWithPermission({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        wx.showLoading({ title: '上传中...' })
        wx.uploadFile({
          url: getApp().globalData.baseUrl + '/v1/upload/image/merchant',
          filePath: res.tempFiles[0].tempFilePath,
          name: 'file',
          header: { Authorization: `Bearer ${getApp().globalData.token}` },
          success: (uploadRes) => {
            wx.hideLoading()
            try {
              const data = JSON.parse(uploadRes.data)
              if (data.code === 200) {
                this.setData({ 'form.licenseImage': data.data.url })
                wx.showToast({ title: '上传成功', icon: 'success' })
              } else {
                wx.showToast({ title: data.message || '上传失败', icon: 'none' })
              }
            } catch (e) {
              wx.showToast({ title: '上传失败', icon: 'none' })
            }
          },
          fail: () => {
            wx.hideLoading()
            wx.showToast({ title: '上传失败', icon: 'none' })
          }
        })
      }
    })
  },

  onRemoveLicense() {
    this.setData({ 'form.licenseImage': '' })
  },

  onPreviewLicense() {
    const { licenseImage } = this.data.form
    if (licenseImage) {
      wx.previewImage({ urls: [licenseImage] })
    }
  },

  async handleSubmit() {
    const { form } = this.data
    if (!form.shopName || form.shopName.length < 2) {
      wx.showToast({ title: '请输入店铺名称（2-50字）', icon: 'none' })
      return
    }
    if (!/^1[3-9]\d{9}$/.test(form.contactPhone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }

    this.setData({ submitting: true })
    try {
      await request({
        url: '/v1/user/apply-merchant',
        method: 'POST',
        data: form
      })
      wx.showModal({
        title: '提交成功',
        content: '申请已提交，请等待管理员审核',
        showCancel: false,
        success() {
          wx.redirectTo({ url: '/pages/apply-status/apply-status' })
        }
      })
    } catch (e) {} finally {
      this.setData({ submitting: false })
    }
  }
})
