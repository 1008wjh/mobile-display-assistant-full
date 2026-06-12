// pages/listing-detail/listing-detail.js
const app = getApp()

// 类别名映射（用于在标题/分类栏展示）
const CATEGORY_LABEL_MAP = {
  1: '手机',
  2: '平板',
  3: '笔记本电脑',
  4: '相机',
  5: '智能手表',
  6: '其他',
  7: '耳机',
  8: '无人机',
  9: '智能手环'
}

// 通用属性名 -> 中文标签 的本地映射表（用于类目属性配置失败时的兜底）
const ATTR_LABEL_FALLBACK = {
  color: '颜色',
  ram: '运行内存',
  rom: '存储容量',
  network_type: '网络类型',
  networkType: '网络类型',
  battery_health: '电池健康度',
  batteryHealth: '电池健康度',
  screen_condition: '屏幕状况',
  screenCondition: '屏幕状况',
  body_condition: '机身状况',
  bodyCondition: '机身状况',
  warranty_status: '保修状态',
  warrantyStatus: '保修状态',
  repair_history: '维修历史',
  repairHistory: '维修历史',
  accessories: '配件清单',
  processor: '处理器',
  screen_size: '屏幕尺寸',
  screenSize: '屏幕尺寸',
  keyboard_condition: '键盘状况',
  keyboardCondition: '键盘状况',
  lens_type: '镜头规格',
  lensType: '镜头规格',
  shutter_count: '快门次数',
  shutterCount: '快门次数',
  sensor_size: '传感器尺寸',
  sensorSize: '传感器尺寸',
  band_type: '表带类型',
  bandType: '表带类型',
  case_size: '表盘尺寸',
  caseSize: '表盘尺寸',
  connectivity: '连接方式',
  headphone_type: '耳机类型',
  headphoneType: '耳机类型',
  model_variant: '版本',
  flight_hours: '飞行时长',
  flightHours: '飞行时长',
  battery_count: '电池数量',
  batteryCount: '电池数量'
}

Page({
  data: {
    id: null,
    phone: null,
    images: [],
    listing: null,
    loading: true,
    favorited: false,
    favoriteCount: 0,
    favoriteCountText: '0',
    statusBarHeight: 0,
    navBarHeight: 0,
    currentImageIndex: 0,
    cartAdded: false,
    cartChecking: false,
    cartAdding: false,
    // 类目相关
    categoryId: null,
    categoryName: '',
    detailTitle: '商品详情',
    attributeItems: [],   // 动态属性条目 [{key,label,value,unit}]
    specItems: []         // 规格条目（color/ram/rom等）[{label,value}]
  },

  onLoad(options) {
    const { statusBarHeight, navBarHeight } = app.getNavMetrics()
    this.setData({ id: options.id, statusBarHeight, navBarHeight })
    this.loadDetail(options.id)
  },

  onShow() {
    if (this.data.listing && app.globalData.token) {
      this.checkCartAdded(this.data.listing.id)
    }
  },

  loadDetail(id) {
    app.request({
      url: `/phones/merchant/${id}`,
      // 有 token 时带上登录态，后端可返回是否已收藏等信息；未登录则按游客加载
      auth: !!app.globalData.token,
      useUserModule: true
    }).then(data => {
      // 解析 skuSpecs JSON
      let skuSpecs = {}
      try {
        skuSpecs = typeof data.skuSpecs === 'string' ? JSON.parse(data.skuSpecs) : (data.skuSpecs || {})
      } catch (e) { skuSpecs = {} }

      // 解析 dynamicAttributes JSON
      let dynamicAttrs = {}
      try {
        dynamicAttrs = typeof data.dynamicAttributes === 'string' ? JSON.parse(data.dynamicAttributes) : (data.dynamicAttributes || {})
      } catch (e) { dynamicAttrs = {} }

      let images = []
      try {
        images = typeof data.images === 'string' ? JSON.parse(data.images) : (data.images || [])
      } catch (e) { images = [] }

      const phoneName = data.phoneName || `${data.brand || ''} ${data.model || ''}`.trim() || '商品详情'
      const merchantName = data.merchantName || ''
      const province = data.province || data.shipProvince || data.merchantProvince || ''
      const city = data.city || data.shipCity || data.merchantCity || ''
      const district = data.district || data.shipDistrict || data.merchantDistrict || ''
      const collections = this.normalizeCount(
        data.collections ??
        data.favoriteCount ??
        data.favoritesCount ??
        data.collectCount ??
        0
      )

      // 类目识别
      const categoryId = data.categoryId ? Number(data.categoryId) : null
      const categoryName = data.categoryName || (categoryId ? (CATEGORY_LABEL_MAP[categoryId] || '') : '') || ''

      const phone = {
        ...data,
        phoneName,
        deviceName: phoneName,
        images: Array.isArray(images) ? images.filter(Boolean) : [],
        // 从 skuSpecs 提取展示字段
        color: skuSpecs.color || '',
        ram: skuSpecs.ram || '',
        rom: skuSpecs.rom || '',
        networkType: skuSpecs.network_type || skuSpecs.networkType || '',
        // 兼容保留字段
        batteryHealth: dynamicAttrs.battery_health || dynamicAttrs.batteryHealth || '',
        screenCondition: dynamicAttrs.screen_condition || dynamicAttrs.screenCondition || '',
        bodyCondition: dynamicAttrs.body_condition || dynamicAttrs.bodyCondition || '',
        warrantyStatus: dynamicAttrs.warranty_status || dynamicAttrs.warrantyStatus || '',
        repairHistory: dynamicAttrs.repair_history || dynamicAttrs.repairHistory || '',
        accessories: dynamicAttrs.accessories || '',
        conditionText: data.conditionText || data.condition || this.getConditionText(data.conditionLevel),
        conditionDesc: data.conditionDesc || dynamicAttrs.condition_desc || dynamicAttrs.conditionDesc || '',
        shortDesc: data.subTitle || data.sellingPoint || '',
        status: data.status || 1,
        statusText: data.statusText || this.getStatusText(data.status) || '出售中',
        merchantInitials: merchantName ? merchantName.slice(0, 2) : '商家',
        locationText: [province, city, district].filter(Boolean).join(' ') || '商家发货',
        views: this.normalizeCount(data.views),
        collections,
        categoryId,
        categoryName
      }
      const listing = phone
      const favorited = !!(data.favorited || data.isFavorited || data.favorite || data.collected)
      const favoriteCount = this.normalizeCount(
        data.collections ??
        data.favoriteCount ??
        data.favoritesCount ??
        data.collectCount ??
        data.favCount ??
        data.favorites ??
        0
      )

      // 动态生成规格条目 + 属性条目（依赖类目属性配置）
      const specItems = this.buildSpecItems(skuSpecs)
      const attributeItems = this.buildAttributeItems(dynamicAttrs, null, skuSpecs)

      const detailTitle = categoryName ? `${categoryName}详情` : '商品详情'
      const navTitle = phoneName && phoneName.length > 12 ? phoneName.slice(0, 12) + '…' : phoneName

      this.setData({
        phone,
        images: phone.images,
        listing,
        loading: false,
        favorited,
        favoriteCount,
        favoriteCountText: this.formatCount(favoriteCount),
        categoryId,
        categoryName,
        detailTitle,
        specItems,
        attributeItems
      })
      wx.setNavigationBarTitle({ title: navTitle || '商品详情' })

      // 异步加载类目属性配置，用于更新属性条目标签和单位
      if (categoryId) {
        this.loadCategoryAttributes(categoryId)
      }

      if (app.globalData.token) {
        this.checkCartAdded(listing.id)
      } else {
        this.setData({ cartAdded: false })
      }

      // 上报浏览历史
      if (app.globalData.token) {
        app.request({
          url: '/user/history',
          method: 'POST',
          data: { phoneId: data.id },
          auth: true,
          useUserModule: true
        }).then(result => {
          if (result && result.viewCount !== undefined) {
            const nextViews = this.normalizeCount(result.viewCount)
            this.setData({
              'phone.views': nextViews,
              'listing.views': nextViews
            })
          } else if (result && result.viewCounted) {
            const nextViews = this.normalizeCount(this.data.phone && this.data.phone.views) + 1
            this.setData({
              'phone.views': nextViews,
              'listing.views': nextViews
            })
          }
        }).catch(() => {})
      }
    }).catch(() => {
      this.setData({ loading: false })
      wx.showToast({ title: '加载失败', icon: 'none' })
    })
  },

  getStatusText(status) {
    const map = {
      1: '出售中',
      2: '已下架',
      3: '已售出',
      4: '待审核',
      5: '已驳回',
      6: '已下架'
    }
    return map[status] || ''
  },

  getConditionText(level) {
    const map = {
      1: '全新',
      2: '充新',
      3: '靓机',
      4: '小花',
      5: '大花'
    }
    return map[level] || ''
  },

  onImageChange(e) {
    this.setData({ currentImageIndex: e.detail.current })
  },

  onSwiperChange(e) {
    this.onImageChange(e)
  },

  previewImage(e) {
    const { index, src } = e.currentTarget.dataset
    const { images, listing } = this.data
    const urls = images && images.length ? images : (listing.images || [])
    if (!urls.length) return
    wx.previewImage({
      current: src || urls[index] || urls[0],
      urls
    })
  },

  contactMerchant() {
    if (!app.globalData.token) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }
    const { listing } = this.data
    wx.showLoading({ title: '加载中...', mask: true })
    
    const productInfo = {
      id: listing.id,
      phoneName: listing.phoneName,
      price: listing.price,
      skuSpecs: listing.skuSpecs,
      image: listing.images && listing.images[0] || '',
      autoSend: true
    }
    
    app.request({
      url: '/user/conversations/start-with-merchant',
      method: 'POST',
      data: { merchantId: listing.merchantId },
      auth: true,
      useUserModule: true
    }).then(result => {
      wx.hideLoading()
      wx.navigateTo({
        url: `/pages/chat/chat?conversationId=${result.conversationId}&merchantId=${result.merchantId || listing.merchantId}&userName=${encodeURIComponent(result.merchantName || listing.merchantName || '商家')}&opponentAvatar=${encodeURIComponent(result.merchantAvatar || listing.merchantAvatar || '')}&phoneInfo=${encodeURIComponent(JSON.stringify(productInfo))}`
      })
    }).catch(() => {
      wx.hideLoading()
      wx.showToast({ title: '发起聊天失败', icon: 'none' })
    })
  },

  toggleFavorite() {
    if (!app.globalData.token) {
      app.login().then(() => this.doToggleFavorite()).catch(() => {})
      return
    }
    this.doToggleFavorite()
  },

  doToggleFavorite() {
    const { listing } = this.data
    const wasFavorited = !!this.data.favorited
    app.request({
      url: '/user/favorites/toggle',
      method: 'POST',
      data: { phoneId: listing.id },
      auth: true,
      useUserModule: true
    }).then(data => {
      const nowFavorited = !!data.favorited
      let favoriteCount = this.normalizeCount(this.data.favoriteCount)
      if (!wasFavorited && nowFavorited) favoriteCount += 1
      if (wasFavorited && !nowFavorited) favoriteCount = Math.max(0, favoriteCount - 1)

      this.setData({
        favorited: nowFavorited,
        favoriteCount,
        favoriteCountText: this.formatCount(favoriteCount),
        'phone.collections': favoriteCount,
        'listing.collections': favoriteCount
      })
      wx.showToast({
        title: nowFavorited ? '已收藏' : '已取消收藏',
        icon: 'none',
        duration: 1500
      })
    }).catch(() => {})
  },

  addToCart() {
    if (this.data.cartChecking || this.data.cartAdding) {
      wx.showToast({ title: '请稍候', icon: 'none' })
      return
    }
    if (this.data.cartAdded) {
      wx.showToast({ title: '已在购物车中', icon: 'none' })
      return
    }
    if (!app.globalData.token) {
      app.login().then(() => {
        const listingId = this.data.listing && this.data.listing.id
        if (!listingId) return
        this.checkCartAdded(listingId).then((added) => {
          if (!added) this.doAddToCart()
        })
      }).catch(() => {})
      return
    }
    this.doAddToCart()
  },

  doAddToCart() {
    const { listing } = this.data
    if (!listing || this.data.cartAdded || this.data.cartAdding) {
      return
    }
    this.setData({ cartAdding: true })
    wx.showLoading({ title: '加入购物车...', mask: true })
    app.request({
      url: '/user/cart',
      method: 'POST',
      data: {
        listingId: listing.id,
        quantity: 1
      },
      auth: true,
      useUserModule: true
    }).then(() => {
      wx.hideLoading()
      this.setData({
        cartAdded: true,
        cartAdding: false
      })
      wx.showToast({
        title: '已加入购物车',
        icon: 'success',
        duration: 2000
      })
      // 更新全局购物车数量
      this.updateCartBadge()
    }).catch((err) => {
      wx.hideLoading()
      this.setData({ cartAdding: false })
      wx.showToast({
        title: err.message || '加入购物车失败',
        icon: 'none',
        duration: 2000
      })
    })
  },

  checkCartAdded(listingId) {
    if (!app.globalData.token || !listingId) {
      this.setData({ cartAdded: false })
      return Promise.resolve(false)
    }

    this.setData({ cartChecking: true })
    return app.request({
      url: '/user/cart',
      method: 'GET',
      auth: true,
      useUserModule: true
    }).then(data => {
      const added = (data || []).some(item => String(item.listingId) === String(listingId))
      this.setData({
        cartAdded: added,
        cartChecking: false
      })
      return added
    }).catch(() => {
      this.setData({ cartChecking: false })
      return false
    })
  },

  updateCartBadge() {
    app.request({
      url: '/user/cart/count',
      method: 'GET',
      auth: true,
      useUserModule: true
    }).then(data => {
      const cartCount = data.totalCount || 0
      app.globalData.cartCount = cartCount
    }).catch(() => {})
  },

  normalizeCount(n) {
    const num = Number(n)
    if (!Number.isFinite(num) || num < 0) return 0
    return Math.floor(num)
  },

  formatCount(n) {
    const num = this.normalizeCount(n)
    if (num >= 10000) return `${Math.floor(num / 10000)}w+`
    return `${num}`
  },

  goBack() {
    wx.navigateBack()
  },

  /**
   * 加载类目属性配置（来自商家端字典接口）
   * 加载完成后使用配置中的中文名/单位/排序重写属性条目
   */
  loadCategoryAttributes(categoryId) {
    app.request({
      url: `/dict/categories/${categoryId}/attributes`,
      // merchantBaseUrl 端口8080
      useUserModule: false
    }).then(attrs => {
      // 缓存到data
      this._categoryAttributes = attrs || []
      const dynamicAttrs = this.parseJsonField(this.data.phone && this.data.phone.dynamicAttributes)
      const skuSpecs = this.parseJsonField(this.data.phone && this.data.phone.skuSpecs)
      const attributeItems = this.buildAttributeItems(dynamicAttrs, attrs, skuSpecs)
      this.setData({ attributeItems })
    }).catch(() => {
      // 静默失败，已使用兜底标签
    })
  },

  parseJsonField(value) {
    if (!value) return {}
    if (typeof value === 'object') return value
    try { return JSON.parse(value) } catch (e) { return {} }
  },

  /**
   * 构建规格条目（颜色/内存/容量/网络等）
   * 每项包含 label 和 value，label 在此统一生成，避免 WXML 内嵌套三元
   */
  buildSpecItems(skuSpecs) {
    if (!skuSpecs) return []
    const LABEL = {
      color: '颜色',
      capacity: '规格',
      ram: '运行内存',
      rom: '存储容量',
      network_type: '网络类型',
      networkType: '网络类型',
      processor: '处理器',
      screen_size: '屏幕尺寸',
      screenSize: '屏幕尺寸',
      band_type: '表带类型',
      bandType: '表带类型',
      case_size: '表盘尺寸',
      caseSize: '表盘尺寸',
      connectivity: '连接方式',
      headphone_type: '耳机类型',
      headphoneType: '耳机类型',
      model_variant: '版本'
    }
    const order = ['color', 'ram', 'rom', 'network_type', 'networkType',
                   'band_type', 'bandType', 'case_size', 'caseSize',
                   'connectivity', 'headphone_type', 'headphoneType',
                   'model_variant', 'processor', 'screen_size', 'screenSize']
    const result = []
    for (const key of order) {
      const v = skuSpecs[key]
      if (v === undefined || v === null || v === '') continue
      result.push({ key, value: String(v) })
    }
    // ram + rom 合并展示
    const ram = (skuSpecs.ram || '').toString()
    const rom = (skuSpecs.rom || '').toString()
    const combined = [ram, rom].filter(Boolean).join('+')
    const merged = []
    if (combined) {
      merged.push({ key: 'capacity', value: combined })
    }
    // 移除已合并的 ram/rom
    const others = result.filter(it => it.key !== 'ram' && it.key !== 'rom')
    // 给所有项打 label
    const final = merged.concat(others).map(it => ({
      key: it.key,
      label: LABEL[it.key] || '规格',
      value: it.value
    }))
    return final
  },

  /**
   * 构建属性条目（电池健康/屏幕/机身/保修/维修/配件等）
   * 优先使用服务端类目属性配置，否则使用本地兜底标签
   */
  buildAttributeItems(dynamicAttrs, categoryAttrs, skuSpecs) {
    if (!dynamicAttrs) return []
    const attrConfig = {}
    if (Array.isArray(categoryAttrs)) {
      categoryAttrs.forEach(a => { attrConfig[a.attrKey] = a })
    }
    const items = []
    // 维护一个常用 key 顺序，其余 key 追加在尾部
    const orderedKeys = [
      'battery_health', 'screen_condition', 'body_condition', 'warranty_status',
      'repair_history', 'accessories', 'processor', 'screen_size',
      'keyboard_condition', 'lens_type', 'shutter_count', 'sensor_size',
      'battery_count', 'flight_hours'
    ]
    const seen = new Set()
    for (const key of orderedKeys) {
      const camel = this._camel(key)
      const value = dynamicAttrs[key] || dynamicAttrs[camel]
      if (value === undefined || value === null || value === '') continue
      const cfg = attrConfig[key] || attrConfig[camel] || {}
      const label = cfg.attrName || ATTR_LABEL_FALLBACK[key] || ATTR_LABEL_FALLBACK[camel] || key
      const unit = cfg.unit || ''
      items.push({
        key,
        label,
        value: String(value),
        unit,
        valueWithUnit: String(value) + (unit ? (' ' + unit) : '')
      })
      seen.add(key)
      seen.add(camel)
    }
    // 追加未在 orderedKeys 中的其它属性
    for (const key of Object.keys(dynamicAttrs)) {
      if (seen.has(key)) continue
      const value = dynamicAttrs[key]
      if (value === undefined || value === null || value === '') continue
      if (typeof value === 'object') continue
      const cfg = attrConfig[key] || {}
      const label = cfg.attrName || ATTR_LABEL_FALLBACK[key] || key
      const unit = cfg.unit || ''
      items.push({
        key,
        label,
        value: String(value),
        unit,
        valueWithUnit: String(value) + (unit ? (' ' + unit) : '')
      })
    }
    return items
  },

  _camel(snake) {
    return String(snake).replace(/_([a-z])/g, (_, c) => c.toUpperCase())
  },

  onShareAppMessage() {
    const { listing } = this.data
    return {
      title: listing ? `${listing.phoneName} 仅售¥${listing.price}` : '好物推荐',
      path: `/pages/listing-detail/listing-detail?id=${this.data.id}`
    }
  }
})
