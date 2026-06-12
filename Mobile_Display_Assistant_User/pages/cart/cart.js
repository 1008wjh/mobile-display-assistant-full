const app = getApp();
const MIN_CART_QTY = 1;
const MAX_CART_QTY = 99;

Page({
  data: {
    navHeight: 0,
    navTop: 0,
    cartItems: [],
    isAllSelected: false,
    totalPrice: '0.00',
    totalCount: 0,
    loading: true
  },

  onLoad() {
    const { navBarHeight, navButtonTop } = app.getNavMetrics()
    
    this.setData({
      navHeight: navBarHeight,
      navTop: navButtonTop
    });
  },

  onShow() {
    if (app.globalData.token) {
      this.loadCartList();
    } else {
      this.setData({
        loading: false,
        cartItems: []
      });
    }
  },

  loadCartList() {
    this.setData({ loading: true });
    app.request({
      url: '/user/cart',
      method: 'GET',
      auth: true,
      useUserModule: true
    }).then(data => {
      const items = (data || []).map(item => {
        let images = item.listing?.images || '[]';
        if (typeof images === 'string') {
          try {
            images = JSON.parse(images);
          } catch (e) {
            images = [];
          }
        }
        
        const phoneName = item.listing?.phone?.name || '商品';
        const conditionDesc = item.listing?.conditionDesc || '';
        const spec = conditionDesc ? conditionDesc : '';
        
        return {
          id: item.id,
          listingId: item.listingId,
          name: phoneName,
          spec: spec,
          price: parseFloat(item.listing?.price) || 0,
          priceStr: parseFloat(item.listing?.price || 0).toFixed(2),
          qty: this.normalizeQty(item.quantity),
          selected: item.selected !== false,
          images: Array.isArray(images) ? images : []
        };
      });
      
      this.setData({
        loading: false,
        cartItems: items,
        isAllSelected: items.length > 0 && items.every(item => item.selected)
      });
      this.calculateTotal();
    }).catch(() => {
      this.setData({
        loading: false,
        cartItems: []
      });
    });
  },

  goBack() {
    wx.navigateBack({
      fail: () => {
        wx.switchTab({
          url: '/pages/index/index'
        });
      }
    });
  },

  goToDetail(e) {
    const id = e.currentTarget.dataset.listingid;
    if (!id) {
      wx.showToast({ title: '商品信息缺失', icon: 'none' });
      return;
    }
    wx.navigateTo({
      url: `/pages/listing-detail/listing-detail?id=${id}`
    });
  },

  preventBubble() {},

  toggleSelect(e) {
    const index = e.currentTarget.dataset.index;
    const items = this.data.cartItems;
    const item = items[index];
    const newSelected = !item.selected;
    
    items[index].selected = newSelected;
    
    const isAllSelected = items.length > 0 && items.every(item => item.selected);
    
    this.setData({
      cartItems: items,
      isAllSelected
    });
    this.calculateTotal();
    
    this.updateSelectedStatus(item.id, newSelected);
  },

  toggleSelectAll() {
    const isAllSelected = !this.data.isAllSelected;
    const items = this.data.cartItems.map(item => {
      item.selected = isAllSelected;
      return item;
    });

    this.setData({
      cartItems: items,
      isAllSelected
    });
    this.calculateTotal();
    
    const selectedIds = items.map(item => item.id);
    if (selectedIds.length > 0) {
      this.batchUpdateSelected(selectedIds, isAllSelected);
    }
  },

  increaseQty(e) {
    const index = e.currentTarget.dataset.index;
    const items = this.data.cartItems;
    const item = items[index];
    if (!item) return;
    if (item.qty >= MAX_CART_QTY) {
      wx.showToast({
        title: `最多购买${MAX_CART_QTY}件`,
        icon: 'none'
      });
      return;
    }
    const newQty = item.qty + 1;
    
    this.updateQuantity(item.id, newQty);
    items[index].qty = newQty;
    this.setData({ cartItems: items });
    this.calculateTotal();
  },

  decreaseQty(e) {
    const index = e.currentTarget.dataset.index;
    const items = this.data.cartItems;
    const item = items[index];
    if (!item) return;
    
    if (item.qty <= MIN_CART_QTY) {
      wx.showToast({
        title: '数量不能小于1',
        icon: 'none'
      });
      return;
    }
    
    const newQty = item.qty - 1;
    this.updateQuantity(item.id, newQty);
    items[index].qty = newQty;
    this.setData({ cartItems: items });
    this.calculateTotal();
  },

  updateQuantity(cartId, quantity) {
    const nextQty = this.normalizeQty(quantity);
    app.request({
      url: `/user/cart/${cartId}`,
      method: 'PUT',
      data: { quantity: nextQty },
      auth: true,
      useUserModule: true
    }).catch((err) => {
      wx.showToast({
        title: err.message || '修改数量失败',
        icon: 'none'
      });
      this.loadCartList();
    });
  },

  updateSelectedStatus(cartId, selected) {
    app.request({
      url: `/user/cart/${cartId}/selected`,
      method: 'PUT',
      data: { selected },
      auth: true,
      useUserModule: true
    }).catch(() => {});
  },

  batchUpdateSelected(cartIds, selected) {
    app.request({
      url: '/user/cart/selected',
      method: 'PUT',
      data: { cartIds, selected },
      auth: true,
      useUserModule: true
    }).catch(() => {});
  },

  calculateTotal() {
    let total = 0;
    let count = 0;
    
    this.data.cartItems.forEach(item => {
      if (item.selected) {
        total += item.price * item.qty;
        count += item.qty;
      }
    });

    this.setData({
      totalPrice: total.toFixed(2),
      totalCount: count
    });
  },

  deleteSelected() {
    const selectedItems = this.data.cartItems.filter(item => item.selected);
    
    if (selectedItems.length === 0) {
      wx.showToast({
        title: '请先选择商品',
        icon: 'none'
      });
      return;
    }
    
    wx.showModal({
      title: '提示',
      content: `确认删除选中的 ${selectedItems.length} 件商品吗？`,
      success: (res) => {
        if (res.confirm) {
          this.doDeleteItems(selectedItems);
        }
      }
    });
  },

  doDeleteItems(items) {
    const deletePromises = items.map(item => {
      return app.request({
        url: `/user/cart/${item.id}`,
        method: 'DELETE',
        auth: true,
        useUserModule: true
      }).catch(() => {});
    });
    
    Promise.all(deletePromises).then(() => {
      const remainingItems = this.data.cartItems.filter(item => !item.selected);
      this.setData({
        cartItems: remainingItems,
        isAllSelected: false
      });
      this.calculateTotal();
      wx.showToast({
        title: '删除成功',
      icon: 'success'
      });
    });
  },

  normalizeQty(value) {
    const qty = Number(value);
    if (!Number.isFinite(qty)) return MIN_CART_QTY;
    return Math.min(MAX_CART_QTY, Math.max(MIN_CART_QTY, Math.floor(qty)));
  }
});
