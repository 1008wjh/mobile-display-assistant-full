// pages/index/index.js
const app = getApp()

Page({
  data: {
    statusBarHeight: 0,
    navBarHeight: 0,
    keyword: '',
    categoryList: [],
    currentCategoryId: null,
    zones: [],
    loading: false,
    refreshing: false,
    hasInitialized: false
  },

  onLoad() {
    const { statusBarHeight, navBarHeight } = app.getNavMetrics()
    this.setData({ statusBarHeight, navBarHeight })
    this.fetchZones()
  },

  fetchZones() {
    if (this.data.loading) return
    this.setData({ loading: true })

    app.request({
      url: '/home/zones',
      useUserModule: true
    }).then(data => {
      if (!Array.isArray(data)) {
        this.setData({ zones: [], loading: false, refreshing: false, hasInitialized: true })
        return
      }

      const categoryList = data.map(zone => ({
        id: String(zone.categoryId),
        name: zone.categoryName,
        icon: zone.categoryIcon
      }))

      const zones = data.map(zone => {
        const leftItems = []
        const rightItems = [];
        (zone.items || []).forEach((item, index) => {
          const card = {
            ...item,
            id: String(item.id),
            name: item.name || ((item.brand || '') + ' ' + (item.model || '')).trim()
          }
          if (index % 2 === 0) leftItems.push(card)
          else rightItems.push(card)
        })
        return {
          ...zone,
          categoryId: String(zone.categoryId),
          leftItems,
          rightItems,
          page: 1,
          hasMore: (zone.items || []).length >= 20,
          loadingMore: false
        }
      })

      this.setData({
        zones,
        categoryList,
        loading: false,
        refreshing: false,
        hasInitialized: true
      })
    }).catch(() => {
      this.setData({ loading: false, refreshing: false, hasInitialized: true })
    })
  },

  onRefresh() {
    if (this.data.refreshing) return
    this.setData({ refreshing: true })
    this.fetchZones()
  },

  onCategoryTap(e) {
    const id = e.currentTarget.dataset.id
    this.setData({ currentCategoryId: id === 'null' ? null : id })
  },

  goSearch() {
    wx.navigateTo({ url: '/pages/search/search' })
  },

  onSearchInput(e) {
    this.setData({ keyword: e.detail.value })
  },

  onSearchConfirm() {
    if (this.data.keyword.trim()) {
      wx.navigateTo({
        url: `/pages/search/search?keyword=${encodeURIComponent(this.data.keyword)}`
      })
    }
  },

  onSearchClear() {
    this.setData({ keyword: '' })
  },

  onReachBottom() {
    if (this.data.currentCategoryId !== null) {
      const zoneIndex = this.data.zones.findIndex(z => z.categoryId === this.data.currentCategoryId)
      if (zoneIndex !== -1) {
        this.loadMoreForZone(zoneIndex)
      }
    }
  },

  loadMoreForZone(zoneIndex) {
    const zones = this.data.zones
    const zone = zones[zoneIndex]

    if (!zone.hasMore || zone.loadingMore) return

    zones[zoneIndex] = { ...zone, loadingMore: true }
    this.setData({ zones })

    app.request({
      url: `/home/category/${zone.categoryId}/list`,
      data: {
        page: zone.page + 1,
        pageSize: 20
      },
      useUserModule: true
    }).then(data => {
      const items = data || []
      const hasMore = items.length >= 20

      const leftItems = [...zone.leftItems]
      const rightItems = [...zone.rightItems]

      items.forEach((item, index) => {
        const card = {
          ...item,
          id: String(item.id),
          name: item.name || ((item.brand || '') + ' ' + (item.model || '')).trim(),
          imageUrl: item.image || item.imageUrl
        }
        const actualIndex = leftItems.length + rightItems.length + index
        if (actualIndex % 2 === 0) {
          leftItems.push(card)
        } else {
          rightItems.push(card)
        }
      })

      zones[zoneIndex] = {
        ...zone,
        leftItems,
        rightItems,
        page: zone.page + 1,
        hasMore,
        loadingMore: false
      }

      this.setData({ zones })
    }).catch(() => {
      zones[zoneIndex] = { ...zone, loadingMore: false }
      this.setData({ zones })
    })
  },

  goSpuDetail(e) {
    const id = e.currentTarget.dataset.id
    if (id) {
      wx.navigateTo({ url: `/pages/spu-detail/spu-detail?id=${id}` })
    }
  }
})
