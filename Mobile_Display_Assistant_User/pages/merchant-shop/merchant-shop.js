const app = getApp()

const DEFAULT_CATEGORIES = [
  { id: 'all', name: '全部' }
]

Page({
  data: {
    merchantId: null,
    navHeight: 0,
    navTop: 0,
    navButtonHeight: 32,
    loading: true,
    loadingMore: false,
    hasMore: true,
    page: 1,
    pageSize: 10,
    total: 0,
    activeCategoryId: 'all',
    activeCategoryName: '全部',
    categories: DEFAULT_CATEGORIES,
    shop: {
      shopName: '',
      merchantName: '',
      merchantAvatar: '',
      logo: '',
      contactName: '',
      phone: '',
      businessHours: '',
      address: '',
      bio: '',
      goodsCount: 0
    },
    goods: [],
    leftGoods: [],
    rightGoods: []
  },

  onLoad(options) {
    const { navBarHeight, navButtonTop, navButtonHeight } = app.getNavMetrics()
    const merchantId = Number(options.merchantId || options.id || 0)

    this.setData({
      merchantId,
      navHeight: navBarHeight,
      navTop: navButtonTop,
      navButtonHeight: navButtonHeight || 32,
      shop: {
        ...this.data.shop,
        shopName: options.shopName ? decodeURIComponent(options.shopName) : this.data.shop.shopName,
        merchantName: options.merchantName ? decodeURIComponent(options.merchantName) : this.data.shop.merchantName,
        merchantAvatar: options.logo ? decodeURIComponent(options.logo) : '',
        logo: options.logo ? decodeURIComponent(options.logo) : ''
      }
    })

    if (!merchantId) {
      this.setData({ loading: false })
      wx.showToast({ title: '商家信息缺失', icon: 'none' })
      return
    }

    this.loadCategories()
    this.loadShop(true)
  },

  loadCategories() {
    app.request({
      url: '/home/zones',
      useUserModule: true
    }).then(data => {
      if (!Array.isArray(data) || data.length === 0) return

      const categories = [
        { id: 'all', name: '全部' },
        ...data.map(item => ({
          id: String(item.categoryId),
          name: item.categoryName === '笔记本电脑' ? '电脑' : item.categoryName
        })).filter(item => item.id && item.name)
      ]

      this.setData({ categories })
    }).catch(() => {})
  },

  loadShop(reset = false) {
    if (this.data.loadingMore || (!reset && !this.data.hasMore)) return

    const nextPage = reset ? 1 : this.data.page
    const params = {
      page: nextPage,
      pageSize: this.data.pageSize
    }
    if (this.data.activeCategoryId !== 'all') {
      params.categoryId = Number(this.data.activeCategoryId)
    }

    this.setData({
      loading: reset,
      loadingMore: !reset,
      hasMore: reset ? true : this.data.hasMore,
      goods: reset ? [] : this.data.goods,
      leftGoods: reset ? [] : this.data.leftGoods,
      rightGoods: reset ? [] : this.data.rightGoods
    })

    app.request({
      url: `/merchants/${this.data.merchantId}/shop`,
      method: 'GET',
      data: params,
      useUserModule: true
    }).then(data => {
      const currentGoods = reset ? [] : this.data.goods
      const nextGoods = this.normalizeGoods(data && data.goods ? data.goods : [], currentGoods.length)
      const goods = currentGoods.concat(nextGoods)
      const columns = this.splitGoods(goods)
      const hasMore = typeof data.hasMore === 'boolean'
        ? data.hasMore
        : nextGoods.length >= this.data.pageSize

      this.setData({
        shop: this.normalizeShop(data || {}),
        goods,
        leftGoods: columns.left,
        rightGoods: columns.right,
        total: data && data.total !== undefined ? data.total : goods.length,
        hasMore,
        page: nextPage + 1,
        loading: false,
        loadingMore: false
      })
    }).catch(() => {
      if (reset) {
        this.setData({ loading: false, loadingMore: false, hasMore: false })
        wx.showToast({ title: '店铺加载失败', icon: 'none' })
      } else {
        this.setData({ loading: false, loadingMore: false, hasMore: false })
        wx.showToast({ title: '商品加载失败', icon: 'none' })
      }
    })
  },

  normalizeShop(data) {
    return {
      merchantId: data.merchantId || this.data.merchantId,
      shopName: data.shopName || '',
      merchantName: data.merchantName || '',
      merchantAvatar: data.merchantAvatar || data.logo || '',
      logo: data.merchantAvatar || data.logo || '',
      contactName: data.contactName || data.merchantName || '',
      phone: data.phone || '',
      businessHours: data.businessHours || '',
      address: data.address || '',
      bio: data.bio || data.description || '',
      goodsCount: data.goodsCount || 0
    }
  },

  normalizeGoods(list, offset = 0) {
    return list.map((item, index) => {
      const idSeed = Number(item.id) || offset + index + 1
      return {
        id: item.spuId || item.id,
        spuId: item.spuId || item.id,
        name: item.name || '',
        price: this.formatPrice(item.price),
        image: item.image || item.imageUrl || '/assets/default-phone.png',
        stock: item.stock || 0,
        views: item.views || 0,
        collections: item.collections || 0,
        conditionLevel: item.conditionLevel || 0,
        offerCount: item.offerCount || 0,
        categoryName: item.categoryName || '',
        imageHeight: 260 + (idSeed % 3) * 34
      }
    })
  },

  splitGoods(goods) {
    const left = []
    const right = []
    goods.forEach((item, index) => {
      if (index % 2 === 0) left.push(item)
      else right.push(item)
    })
    return { left, right }
  },

  formatPrice(price) {
    const value = Number(price)
    if (!Number.isFinite(value)) return '0'
    return value % 1 === 0 ? String(value) : value.toFixed(2)
  },

  onCategoryTap(e) {
    const id = String(e.currentTarget.dataset.id || 'all')
    if (id === this.data.activeCategoryId) return

    const active = this.data.categories.find(item => item.id === id) || this.data.categories[0]
    this.setData({
      activeCategoryId: active.id,
      activeCategoryName: active.name
    })
    this.loadShop(true)
  },

  loadMoreGoods() {
    this.loadShop(false)
  },

  goBack() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      wx.navigateBack()
    } else {
      wx.switchTab({ url: '/pages/messages/messages' })
    }
  },

  goGoodsDetail(e) {
    const id = e.currentTarget.dataset.spuId || e.currentTarget.dataset.id
    if (!id) return
    wx.navigateTo({ url: `/pages/spu-detail/spu-detail?id=${id}` })
  },

  contactMerchant() {
    if (!app.globalData.token) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }

    const { merchantId, shop } = this.data
    const pages = getCurrentPages()
    const previous = pages[pages.length - 2]
    if (previous && previous.route === 'pages/chat/chat') {
      wx.navigateBack()
      return
    }

    wx.showLoading({ title: '加载中...', mask: true })
    app.request({
      url: '/user/conversations/start-with-merchant',
      method: 'POST',
      data: { merchantId },
      auth: true,
      useUserModule: true
    }).then(data => {
      wx.hideLoading()
      const name = encodeURIComponent(data.merchantName || shop.shopName || '商家')
      const avatar = encodeURIComponent(data.merchantAvatar || shop.logo || '')
      wx.navigateTo({
        url: `/pages/chat/chat?conversationId=${data.conversationId}&merchantId=${data.merchantId || merchantId}&userName=${name}&opponentAvatar=${avatar}`
      })
    }).catch(() => {
      wx.hideLoading()
      wx.showToast({ title: '发起聊天失败', icon: 'none' })
    })
  }
})
