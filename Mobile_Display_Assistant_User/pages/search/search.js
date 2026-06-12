const app = getApp()

const HISTORY_KEY = 'phoneSearchHistory'
const MAX_HISTORY = 10

Page({
  data: {
    statusBarHeight: 0,
    navBarHeight: 0,
    keyword: '',
    historyList: []
  },

  onLoad(options) {
    const { statusBarHeight, navBarHeight } = app.getNavMetrics()
    this.setData({
      statusBarHeight,
      navBarHeight,
      keyword: options.keyword ? decodeURIComponent(options.keyword) : ''
    })
    this.loadHistory()
  },

  onShow() {
    this.loadHistory()
  },

  loadHistory() {
    const historyList = wx.getStorageSync(HISTORY_KEY) || []
    this.setData({ historyList: Array.isArray(historyList) ? historyList : [] })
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
    wx.navigateTo({
      url: `/pages/search-result/search-result?keyword=${encodeURIComponent(keyword)}`
    })
  },

  onHistoryTap(e) {
    const keyword = e.currentTarget.dataset.keyword
    if (!keyword) return
    this.setData({ keyword })
    this.saveHistory(keyword)
    wx.navigateTo({
      url: `/pages/search-result/search-result?keyword=${encodeURIComponent(keyword)}`
    })
  },

  saveHistory(keyword) {
    const historyList = (wx.getStorageSync(HISTORY_KEY) || []).filter(item => item !== keyword)
    historyList.unshift(keyword)
    const nextHistory = historyList.slice(0, MAX_HISTORY)
    wx.setStorageSync(HISTORY_KEY, nextHistory)
    this.setData({ historyList: nextHistory })
  },

  clearHistory() {
    wx.showModal({
      title: '清空搜索历史',
      content: '确定要清空全部搜索历史吗？',
      success: (res) => {
        if (!res.confirm) return
        wx.removeStorageSync(HISTORY_KEY)
        this.setData({ historyList: [] })
      }
    })
  },

  onSearchClear() {
    this.setData({ keyword: '' })
  },

  goBack() {
    wx.navigateBack()
  }
})
