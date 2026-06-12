const app = getApp()

const HISTORY_KEY = 'phoneSearchHistory'
const MAX_HISTORY = 10

Page({
  data: {
    statusBarHeight: 0,
    navBarHeight: 0,
    keyword: '',
    loading: false,
    goodsList: [],
    hasMore: true,
    page: 1,
    limit: 10,
    sortKey: 'default',
    sortBy: '',
    sortOrder: 'desc',
    sortTabs: [
      { key: 'default', label: '综合' },
      { key: 'collections', label: '收藏量' },
      { key: 'views', label: '浏览量' },
      { key: 'price', label: '价格' }
    ]
  },

  onLoad(options) {
    const { statusBarHeight, navBarHeight } = app.getNavMetrics()
    const keyword = options.keyword ? decodeURIComponent(options.keyword) : ''
    this.setData({ statusBarHeight, navBarHeight, keyword })
    if (keyword.trim()) {
      this.saveHistory(keyword.trim())
      this.search(true)
    }
  },

  onSearchInput(e) {
    this.setData({ keyword: e.detail.value })
  },

  onSearchConfirm() {
    const keyword = this.data.keyword.trim()
    if (!keyword) {
      wx.showToast({ title: '请输入搜索内容', icon: 'none' })
      return
    }
    this.saveHistory(keyword)
    this.search(true)
  },

  onSearchClear() {
    this.setData({ keyword: '' })
  },

  search(reset = false, sortOptions = {}) {
    const keyword = this.data.keyword.trim()
    if (this.data.loading || (!reset && !this.data.hasMore)) return

    const nextPage = reset ? 1 : this.data.page
    const sortBy = sortOptions.sortBy !== undefined ? sortOptions.sortBy : this.data.sortBy
    const sortOrder = sortOptions.sortOrder || this.data.sortOrder

    this.setData({
      loading: true,
      page: nextPage,
      hasMore: reset ? true : this.data.hasMore,
      goodsList: reset ? [] : this.data.goodsList
    })

    app.request({
      url: '/phones',
      data: {
        keyword,
        page: nextPage,
        limit: this.data.limit,
        sortBy,
        sortOrder
      },
      useUserModule: true
    }).then(data => {
      const items = data.list || []
      const total = data.total || 0
      const goodsList = reset ? [] : [...this.data.goodsList]
      const nextItems = items.map(item => ({
        ...item,
        id: String(item.spuId || item.id),
        spuId: String(item.spuId || item.id),
        imageUrl: item.image || item.imageUrl,
        tags: Array.isArray(item.tags) ? item.tags.slice(0, 4) : []
      }))

      this.setData({
        goodsList: goodsList.concat(nextItems),
        hasMore: total > nextPage * this.data.limit,
        page: nextPage + 1,
        loading: false
      })
    }).catch(() => {
      this.setData({ loading: false })
      wx.showToast({ title: '搜索失败', icon: 'none' })
    })
  },

  onReachBottom() {
    this.search(false)
  },

  onSortTap(e) {
    const key = e.currentTarget.dataset.key
    if (!key) return

    let sortBy = ''
    let sortOrder = 'desc'
    let sortKey = key

    if (key === 'collections') {
      sortBy = 'collections'
    } else if (key === 'views') {
      sortBy = 'views'
    } else if (key === 'price') {
      sortBy = 'price'
      sortOrder = this.data.sortKey === 'price' && this.data.sortOrder === 'asc' ? 'desc' : 'asc'
      sortKey = 'price'
    }

    this.setData({ sortKey, sortBy, sortOrder })
    this.search(true, { sortBy, sortOrder })
  },

  goListingDetail(e) {
    const id = e.currentTarget.dataset.spuId || e.currentTarget.dataset.id
    if (id) {
      wx.navigateTo({ url: `/pages/spu-detail/spu-detail?id=${id}` })
    }
  },

  saveHistory(keyword) {
    const historyList = (wx.getStorageSync(HISTORY_KEY) || []).filter(item => item !== keyword)
    historyList.unshift(keyword)
    wx.setStorageSync(HISTORY_KEY, historyList.slice(0, MAX_HISTORY))
  },

  goBack() {
    wx.navigateBack()
  }
})
