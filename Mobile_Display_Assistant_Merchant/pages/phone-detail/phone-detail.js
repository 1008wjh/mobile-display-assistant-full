const { request } = require('../../utils/request')

Page({
  data: {
    phone: null,
    images: [],
    currentImageIndex: 0
  },

  onLoad(options) {
    this.loadDetail(options.id)
  },

  async loadDetail(id) {
    try {
      wx.showLoading({ title: '加载中' })
      const data = await request({ url: `/v1/phone-items/${id}/detail` })

      // 解析图片列表
      let images = []
      try {
        images = typeof data.images === 'string' ? JSON.parse(data.images) : (data.images || [])
      } catch (e) { images = [] }

      // 解析 skuSpecs
      let skuSpecs = {}
      try {
        skuSpecs = typeof data.skuSpecs === 'string' ? JSON.parse(data.skuSpecs) : (data.skuSpecs || {})
      } catch (e) { skuSpecs = {} }

      // 解析 dynamicAttributes
      let dynamicAttrs = {}
      try {
        dynamicAttrs = typeof data.dynamicAttributes === 'string' ? JSON.parse(data.dynamicAttributes) : (data.dynamicAttributes || {})
      } catch (e) { dynamicAttrs = {} }

      this.setData({
        phone: {
          ...data,
          deviceName: `${data.brand || ''} ${data.model || ''}`.trim(),
          statusText: data.statusText || this.getStatusText(data.status),
          conditionText: data.conditionText || this.getConditionText(data.conditionLevel),
          // 从 skuSpecs 提取展示字段
          color: skuSpecs.color || '',
          ram: skuSpecs.ram || '',
          rom: skuSpecs.rom || '',
          networkType: skuSpecs.network_type || skuSpecs.networkType || '',
          // 从 dynamicAttributes 提取展示字段
          batteryHealth: dynamicAttrs.battery_health || dynamicAttrs.batteryHealth || '',
          screenCondition: dynamicAttrs.screen_condition || dynamicAttrs.screenCondition || '',
          bodyCondition: dynamicAttrs.body_condition || dynamicAttrs.bodyCondition || '',
          warrantyStatus: dynamicAttrs.warranty_status || dynamicAttrs.warrantyStatus || '',
          repairHistory: dynamicAttrs.repair_history || dynamicAttrs.repairHistory || '',
          accessories: dynamicAttrs.accessories || '',
          views: this.normalizeCount(data.views),
          collections: this.normalizeCount(data.collections)
        },
        images
      })
      wx.hideLoading()
    } catch (e) {
      wx.hideLoading()
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  getStatusText(status) {
    const map = { 1: '出售中', 2: '已下架', 3: '已售出', 4: '待审核', 5: '已驳回', 6: '管理员下架' }
    return map[status] || '未知'
  },

  getConditionText(level) {
    const map = { 1: '全新', 2: '充新', 3: '靓', 4: '小花', 5: '大花' }
    return map[level] || ''
  },

  normalizeCount(n) {
    const num = Number(n)
    if (!Number.isFinite(num) || num < 0) return 0
    return Math.floor(num)
  },

  onImageChange(e) {
    this.setData({ currentImageIndex: e.detail.current })
  },

  previewImage(e) {
    const current = e.currentTarget.dataset.src
    wx.previewImage({ current, urls: this.data.images })
  },

  handleEdit() {
    const app = getApp()
    if (!app.globalData) app.globalData = {}
    app.globalData.editGoodsId = this.data.phone.itemId
    wx.switchTab({ url: '/pages/publish/publish' })
  }
})
