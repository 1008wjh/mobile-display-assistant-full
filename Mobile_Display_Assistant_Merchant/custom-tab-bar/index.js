const app = getApp();

Component({
  data: {
    selected: 0,
    inventoryCount: 0,
    messageCount: 0
  },
  
  methods: {
    switchTab(e) {
      const data = e.currentTarget.dataset;
      const url = data.url;
      
      wx.vibrateShort({ type: 'light' }); // 物理触感反馈
      
      wx.switchTab({
        url: url
      });
    },

    updateBadges() {
      if (app && app.globalData) {
        this.setData({
          inventoryCount: app.globalData.inventoryBadge || 0,
          messageCount: app.globalData.messageBadge || 0
        });
      }
    }
  }
});