const { request } = require('../../utils/request.js')
const { chooseMediaWithPermission } = require('../../utils/media-permission.js')

Page({
  data: {
    loading: true,
    hasPendingUpdate: false,
    latestAuditStatus: null,
    latestRejectReason: '',
    formData: {
      logo: '',
      shopName: '',
      contactName: '',
      phone: '',
      licenseImage: '',
      description: '',
      openTime: '09:00',
      closeTime: '18:00',
      address: ''
    }
  },

  onLoad() {
    this.fetchShopInfo()
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({ [`formData.${field}`]: e.detail.value })
  },

  onOpenTimeChange(e) {
    this.setData({ 'formData.openTime': e.detail.value })
  },

  onCloseTimeChange(e) {
    this.setData({ 'formData.closeTime': e.detail.value })
  },

  onChooseLogo() {
    // 待审核状态下不允许修改
    if (this.data.hasPendingUpdate) {
      wx.showToast({ title: '店铺信息审核中，暂不能修改', icon: 'none' })
      return
    }
    chooseMediaWithPermission({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        this.uploadImage(res.tempFiles[0].tempFilePath, '/v1/merchant/shop-info/logo', 'logo')
      }
    })
  },

  onChooseLicense() {
    // 待审核状态下不允许修改
    if (this.data.hasPendingUpdate) {
      wx.showToast({ title: '店铺信息审核中，暂不能修改', icon: 'none' })
      return
    }
    chooseMediaWithPermission({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        this.uploadImage(res.tempFiles[0].tempFilePath, '/v1/upload/image/merchant', 'licenseImage')
      }
    })
  },

  onRemoveLicense() {
    if (this.data.hasPendingUpdate) {
      wx.showToast({ title: '店铺信息审核中，暂不能修改', icon: 'none' })
      return
    }
    this.setData({ 'formData.licenseImage': '' })
  },

  onPreviewLicense() {
    const { licenseImage } = this.data.formData
    if (licenseImage) {
      wx.previewImage({ urls: [licenseImage] })
    }
  },

  uploadImage(filePath, path, field) {
    wx.showLoading({ title: '上传中...' })
    wx.uploadFile({
      url: getApp().globalData.baseUrl + path,
      filePath,
      name: 'file',
      header: { Authorization: `Bearer ${getApp().globalData.token}` },
      success: (uploadRes) => {
        wx.hideLoading()
        try {
          const data = JSON.parse(uploadRes.data)
          if (data.code === 200) {
            this.setData({ [`formData.${field}`]: data.data.url })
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
  },

  fetchShopInfo() {
    request({ url: '/v1/merchant/shop-info', method: 'GET' })
      .then(data => {
        const hasPendingUpdate = data.hasPendingUpdate || false
        const latestAuditStatus = data.latestAuditStatus
        const latestRejectReason = data.latestRejectReason || ''

        const formData = {
          logo: data.logo || '',
          shopName: data.shopName || '',
          contactName: data.contactName || '',
          phone: data.phone || '',
          licenseImage: data.licenseImage || '',
          description: data.description || '',
          openTime: data.openTime || '09:00',
          closeTime: data.closeTime || '18:00',
          address: data.address || ''
        }

        this.setData({
          loading: false,
          hasPendingUpdate,
          latestAuditStatus,
          latestRejectReason,
          formData
        })
      })
      .catch(() => {
        this.setData({ loading: false })
        wx.showToast({ title: '加载失败', icon: 'none' })
      })
  },

  onSave() {
    const { formData, hasPendingUpdate } = this.data

    // 待审核状态下不允许提交
    if (hasPendingUpdate) {
      wx.showToast({ title: '店铺信息审核中，请等待审核完成', icon: 'none' })
      return
    }

    if (!formData.shopName) {
      wx.showToast({ title: '请输入店铺名称', icon: 'none' })
      return
    }
    if (!/^1[3-9]\d{9}$/.test(formData.phone)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }

    wx.showModal({
      title: '确认提交',
      content: '提交后需要管理员审核通过才能生效，确定要提交吗？',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '提交中...' })
          request({
            url: '/v1/merchant/shop-info',
            method: 'PUT',
            data: formData
          }).then(() => {
            wx.hideLoading()
            wx.showToast({ title: '提交审核成功', icon: 'success' })
            setTimeout(() => wx.navigateBack(), 1500)
          }).catch((err) => {
            wx.hideLoading()
            wx.showToast({ title: err.message || '提交失败', icon: 'none' })
          })
        }
      }
    })
  }
})
