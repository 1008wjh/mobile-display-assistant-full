const { request } = require('../../utils/request.js');

function parseJsonArray(value) {
  if (!value) return [];
  if (Array.isArray(value)) return value;
  try {
    const parsed = JSON.parse(value);
    return Array.isArray(parsed) ? parsed : [];
  } catch (e) {
    return [];
  }
}

Page({
  data: {
    keyword: '',
    currentStatus: '',
    list: [],
    isLoading: false,
    page: 1,
    limit: 20,
    hasMore: true,
    emptyText: '暂无新机型审核记录'
  },

  onShow() {
    this.refreshList();
  },

  onSearchInput(e) {
    this.setData({ keyword: e.detail.value });
  },

  onSearchConfirm() {
    this.refreshList();
  },

  clearSearch() {
    this.setData({ keyword: '' });
    this.refreshList();
  },

  switchTab(e) {
    const rawStatus = e.currentTarget.dataset.status;
    const status = rawStatus === '' ? '' : Number(rawStatus);
    this.setData({ currentStatus: status });
    this.refreshList();
  },

  onLoadMore() {
    if (!this.data.hasMore || this.data.isLoading) return;
    this.setData({ page: this.data.page + 1 });
    this.fetchData(false);
  },

  refreshList() {
    this.setData({ page: 1, list: [], hasMore: true });
    this.fetchData(true);
  },

  fetchData(showLoading = true) {
    if (this.data.isLoading) return;
    if (showLoading) {
      wx.showLoading({ title: '加载中', mask: true });
    }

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

    this.setData({ isLoading: true });
    request({
      url: '/v1/merchant/spu/audit',
      method: 'GET',
      data: params
    }).then(data => {
      const items = (data.list || []).map(item => {
        const officialImages = parseJsonArray(item.officialImages);
        return Object.assign({}, item, {
          coverImage: item.coverImage || officialImages[0] || '',
          statusText: this.getStatusText(item.verificationStatus)
        });
      });
      this.setData({
        list: this.data.page === 1 ? items : this.data.list.concat(items),
        hasMore: items.length >= this.data.limit,
        isLoading: false,
        emptyText: this.data.keyword.trim() ? '没有匹配的新机型记录' : '暂无新机型审核记录'
      });
      if (showLoading) wx.hideLoading();
    }).catch(() => {
      this.setData({ isLoading: false });
      if (showLoading) wx.hideLoading();
      wx.showToast({ title: '加载失败', icon: 'none' });
    });
  },

  getStatusText(status) {
    const map = { 0: '待审核', 1: '已通过', 2: '已驳回' };
    return map[Number(status)] || '未知';
  },

  handleViewReason(e) {
    wx.showModal({
      title: '驳回原因',
      content: e.currentTarget.dataset.reason || '暂无详细原因',
      showCancel: false
    });
  },

  handleViewDetail(e) {
    const id = e.currentTarget.dataset.id;
    request({
      url: `/v1/merchant/spu/audit/${id}`,
      method: 'GET'
    }).then(item => {
      wx.showModal({
        title: `${item.brand || ''} ${item.model || ''}`.trim() || '新机型详情',
        content: `类目：${item.categoryName || '-'}\n官方价：¥${item.officialPrice || '-'}\n状态：${this.getStatusText(item.verificationStatus)}`,
        showCancel: false
      });
    }).catch(() => {
      wx.showToast({ title: '详情加载失败', icon: 'none' });
    });
  },

  handleEdit(e) {
    const app = getApp();
    if (!app.globalData) app.globalData = {};
    app.globalData.editSpuAuditId = e.currentTarget.dataset.id;
    wx.switchTab({ url: '/pages/publish/publish' });
  },

  handleResubmit(e) {
    const id = e.currentTarget.dataset.id;
    wx.showModal({
      title: '重新提交',
      content: '确定信息无误并重新提交平台审核吗？',
      confirmColor: '#1890FF',
      success: res => {
        if (!res.confirm) return;
        wx.showLoading({ title: '处理中', mask: true });
        request({
          url: `/v1/merchant/spu/audit/${id}/resubmit`,
          method: 'POST',
          data: {}
        }).then(() => {
          wx.hideLoading();
          wx.showToast({ title: '提交成功', icon: 'success' });
          this.refreshList();
        }).catch(() => {
          wx.hideLoading();
          wx.showToast({ title: '操作失败', icon: 'none' });
        });
      }
    });
  }
});
