// pages/history/history.js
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
    this._ready = true
    this.loadHistory()
  },

  loadHistory() {
    this.setData({ loading: true })
    app.request({ url: '/user/history', auth: true, useUserModule: true }).then(data => {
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
          tags: Array.isArray(tags) ? tags : [],
          viewedAt: this.formatTime(item.viewed_at)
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

  formatTime(str) {
    if (!str) return ''
    const d = new Date(str)
    const now = new Date()
    const diff = now - d
    if (diff < 60000) return '刚刚'
    if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
    if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
    return `${d.getMonth() + 1}/${d.getDate()}`
  },

  goDetail(e) {
    wx.navigateTo({ url: `/pages/listing-detail/listing-detail?id=${e.currentTarget.dataset.id}` })
  },

  goBack() {
    wx.navigateBack()
  }
})
