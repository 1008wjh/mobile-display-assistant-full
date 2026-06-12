Page({
  data: {
    userId: '',
    userName: '',
    avatar: ''
  },

  onLoad(options) {
    this.setData({
      userId: options.userId || '',
      userName: options.userName ? decodeURIComponent(options.userName) : '',
      avatar: options.avatar ? decodeURIComponent(options.avatar) : ''
    })
  }
})
