// pages/favorites/favorites.js
const app = getApp()

Page({
  data: {
    statusBarHeight: 0,
    navBarHeight: 0,
    navPaddingTop: 0,
    list: [],
    leftList: [],
    rightList: [],
    loading: true
  },

  onLoad() {
    const { statusBarHeight, navBarHeight, navPaddingTop } = app.getNavMetrics()
    this.setData({ statusBarHeight, navBarHeight, navPaddingTop })
    this.loadFavorites()
  },

  onShow() {
    if (this._ready) this.loadFavorites()
    this._ready = true
  },

  loadFavorites() {
    this.setData({ loading: true })
    app.request({ url: '/user/favorites', auth: true, useUserModule: true }).then(data => {
      const list = (data || []).map(item => {
        let images = item.images
        if (typeof images === 'string') {
          try { images = JSON.parse(images) } catch (e) { images = [] }
        }
        let tags = item.tags
        if (typeof tags === 'string') {
          try { tags = JSON.parse(tags) } catch (e) { tags = [] }
        }
        return {
          ...item,
          image: (Array.isArray(images) && images[0]) || '',
          tags: Array.isArray(tags) ? tags : []
        }
      })
      const leftList = list.filter((_, i) => i % 2 === 0)
      const rightList = list.filter((_, i) => i % 2 === 1)
      this.setData({ list, leftList, rightList, loading: false })
    }).catch(() => {
      this.setData({ loading: false })
      wx.showToast({ title: '加载失败', icon: 'none' })
    })
  },

  goDetail(e) {
    wx.navigateTo({ url: `/pages/listing-detail/listing-detail?id=${e.currentTarget.dataset.id}` })
  },

  toggleFavorite(e) {
    const { id } = e.currentTarget.dataset
    app.request({ url: '/user/favorites/toggle', method: 'POST', data: { phoneId: id }, auth: true, useUserModule: true })
      .then(() => this.loadFavorites())
      .catch(() => {})
  },

  goBack() {
    wx.navigateBack()
  }
})
