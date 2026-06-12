Page({
  data: {
    keyword: '',
    currentStatus: '',
    list: [],
    isLoading: false,
    page: 1,
    limit: 20,
    hasMore: true
  },

  onShow() {
    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().setData({ selected: 1 });
      this.getTabBar().updateBadges();
    }

    const app = getApp();
    if (app.globalData && app.globalData.inventoryStatus !== undefined) {
      const targetStatus = app.globalData.inventoryStatus === '' ? '' : Number(app.globalData.inventoryStatus);
      app.globalData.inventoryStatus = undefined;

      this.setData({ currentStatus: targetStatus, page: 1, list: [] });
      this.fetchData(true);
    } else if (this.data.list.length === 0) {
      this.fetchData(true);
    } else {
      this.fetchData(false);
    }
  },

  /** 搜索框输入 */
  onSearchInput(e) {
    this.setData({ keyword: e.detail.value });
  },

  /** 键盘回车触发搜索 */
  onSearchConfirm() {
    this.setData({ page: 1, list: [] });
    this.fetchData(true);
  },

  /** 清空搜索 */
  clearSearch() {
    this.setData({ keyword: '', page: 1, list: [] });
    this.fetchData(true);
  },

  /** Tab 切换 */
  switchTab(e) {
    this.setData({
      currentStatus: e.currentTarget.dataset.status,
      page: 1,
      list: []
    });
    this.fetchData(true);
  },

  onLoadMore() {
    if (!this.data.hasMore || this.data.isLoading) return;
    this.setData({ page: this.data.page + 1 });
    this.fetchData(false);
  },

  fetchData(showLoading = true) {
    const { request } = require('../../utils/request.js');

    if (this.data.isLoading) return;
    if (showLoading) {
      wx.showLoading({ title: '加载中', mask: true });
    }

    this.setData({ isLoading: true });

    const params = {
      page: this.data.page,
      limit: this.data.limit
    };

    if (this.data.currentStatus !== '') {
      params.status = this.data.currentStatus;
    }

    if (this.data.keyword.trim()) {
      params.keyword = this.data.keyword.trim();
    }

    request({
      url: '/v1/phone-items',
      method: 'GET',
      data: params
    }).then(data => {
      // 给每条数据补充状态文本、成色文本、首张图片
      const items = (data.list || []).map(item => {
        // images 可能是 JSON 字符串或数组，统一解析取第一张
        let coverImage = '/assets/default-phone.png';
        try {
          const arr = typeof item.images === 'string' ? JSON.parse(item.images) : item.images;
          if (Array.isArray(arr) && arr.length > 0) {
            coverImage = arr[0];
          }
        } catch (e) { /* 忽略解析异常 */ }

        // 解析 skuSpecs 生成规格展示文本
        let specText = '';
        try {
          const specs = typeof item.skuSpecs === 'string' ? JSON.parse(item.skuSpecs) : (item.skuSpecs || {});
          const parts = Object.values(specs).filter(Boolean);
          specText = parts.length > 0 ? parts.join(' / ') : '';
        } catch (e) { specText = ''; }

        return {
          ...item,
          coverImage,
          specText,
          statusText: this.getStatusText(item.status),
          conditionText: item.conditionText || this.getConditionText(item.conditionLevel)
        };
      });

      const newList = this.data.page === 1 ? items : [...this.data.list, ...items];
      this.setData({
        list: newList,
        hasMore: items.length >= this.data.limit,
        isLoading: false
      });
      if (showLoading) {
        try { wx.hideLoading(); } catch (e) { /* ignore */ }
      }
    }).catch((err) => {
      this.setData({ isLoading: false });
      if (showLoading) {
        try { wx.hideLoading(); } catch (e) { /* ignore */ }
      }
      if (!err || !err.isAuthError) {
        wx.showToast({ title: '加载失败', icon: 'none' });
      }
    });
  },

  getStatusText(status) {
    const map = { 1: '出售中', 2: '已下架', 3: '已售出', 4: '待审核', 5: '已驳回', 6: '管理员下架' };
    return map[status] || '未知';
  },

  getConditionText(level) {
    const map = { 1: '全新', 2: '充新', 3: '靓', 4: '小花', 5: '大花' };
    return map[level] || '';
  },

  handleOffline(e) {
    const goodsId = e.currentTarget.dataset.id;
    wx.showModal({
      title: '确认下架',
      content: '下架后买家将无法搜索或购买此商品，确定吗？',
      confirmColor: '#FF4D4F',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '处理中' });
          const { request } = require('../../utils/request.js');
          request({
            url: `/v1/phone-items/${goodsId}/offline`,
            method: 'PUT'
          }).then(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '下架成功', icon: 'success' });
            this.refreshList();
          }).catch(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '操作失败', icon: 'none' });
          });
        }
      }
    });
  },

  handleResubmit(e) {
    const goodsId = e.currentTarget.dataset.id;
    wx.showModal({
      title: '重新提交',
      content: '确定信息无误并重新提交平台审核吗？',
      confirmColor: '#1890FF',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '处理中' });
          const { request } = require('../../utils/request.js');
          request({
            url: `/v1/phone-items/${goodsId}/resubmit`,
            method: 'PUT'
          }).then(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '提交成功', icon: 'success' });
            this.refreshList();
          }).catch(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '操作失败', icon: 'none' });
          });
        }
      }
    });
  },

  handleRepublish(e) {
    const goodsId = e.currentTarget.dataset.id;
    wx.showModal({
      title: '重新上架',
      content: '该商品需要平台重新审核后方可上架。',
      confirmColor: '#1890FF',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '处理中' });
          const { request } = require('../../utils/request.js');
          request({
            url: `/v1/phone-items/${goodsId}/republish`,
            method: 'PUT'
          }).then(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '提交成功', icon: 'success' });
            this.refreshList();
          }).catch(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '操作失败', icon: 'none' });
          });
        }
      }
    });
  },

  handleDelete(e) {
    const goodsId = e.currentTarget.dataset.id;
    wx.showModal({
      title: '删除货源',
      content: '彻底删除后数据无法恢复，确定删除吗？',
      confirmColor: '#FF4D4F',
      success: (res) => {
        if (res.confirm) {
          wx.showLoading({ title: '删除中' });
          const { request } = require('../../utils/request.js');
          request({
            url: `/v1/phone-items/${goodsId}`,
            method: 'DELETE'
          }).then(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '已删除', icon: 'success' });
            this.refreshList();
          }).catch(() => {
            try { wx.hideLoading(); } catch (e) { /* ignore */ }
            wx.showToast({ title: '删除失败', icon: 'none' });
          });
        }
      }
    });
  },

  refreshList() {
    this.setData({ page: 1, list: [] });
    this.fetchData(false);
  },

  handleViewReason(e) {
    const reason = e.currentTarget.dataset.reason || '暂无详细原因';
    const title = e.currentTarget.dataset.title || '驳回原因';
    wx.showModal({
      title,
      content: reason,
      showCancel: false
    });
  },

  handleEdit(e) {
    const goodsId = e.currentTarget.dataset.id;

    const app = getApp();
    if (!app.globalData) app.globalData = {};
    app.globalData.editGoodsId = goodsId;

    wx.switchTab({
      url: '/pages/publish/publish'
    });
  },

  handleViewDetail(e) {
    const goodsId = e.currentTarget.dataset.id;
    wx.navigateTo({
      url: `/pages/phone-detail/phone-detail?id=${goodsId}`
    });
  }
});
