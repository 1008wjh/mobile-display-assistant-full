// pages/spu-detail/spu-detail.js
const { formatRelativeTime } = require('../../utils/util')
const app = getApp()

Page({
  data: {
    statusBarHeight: 0,
    navButtonTop: 0,
    spu: null,
    offers: [],
    merchantGroups: [],
    loading: true,
    unavailable: false
  },

  onLoad(options) {
    const { statusBarHeight, navButtonTop } = app.getNavMetrics()
    this.setData({ statusBarHeight, navButtonTop })
    this.loadDetail(options.id)
  },

  goBack() {
    wx.navigateBack()
  },

  async loadDetail(spuId) {
    try {
      const data = await app.request({
        url: `/spu/${spuId}/details`,
        useUserModule: true
      })

      if (!data) {
        this.setData({
          loading: false,
          unavailable: true,
          spu: null,
          offers: [],
          merchantGroups: []
        })
        return
      }

      const normalizeOffer = (offer) => {
        let image = '/assets/default-phone.png'
        let imageUrls = []
        try {
          const arr = typeof offer.images === 'string' ? JSON.parse(offer.images) : offer.images
          if (Array.isArray(arr) && arr.length > 0) {
            imageUrls = arr
            image = arr[0]
          }
        } catch (e) { /* ignore */ }
        if (imageUrls.length === 0 && typeof offer.images === 'string' && offer.images.trim()) {
          imageUrls = [offer.images.trim()]
          image = offer.images.trim()
        }

        const specs = []
        try {
          const skuSpecs = typeof offer.skuSpecs === 'string' ? JSON.parse(offer.skuSpecs) : offer.skuSpecs
          if (skuSpecs && typeof skuSpecs === 'object') {
            Object.keys(skuSpecs).forEach(key => {
              if (skuSpecs[key] && key !== 'lens_type') {
                specs.push(skuSpecs[key])
              }
            })
          }
        } catch (e) { /* ignore */ }

        const dynamicAttrs = []
        try {
          const dynAttrs = typeof offer.dynamicAttributes === 'string' ? JSON.parse(offer.dynamicAttributes) : offer.dynamicAttributes
          if (dynAttrs && typeof dynAttrs === 'object') {
            Object.keys(dynAttrs).forEach(key => {
              if (dynAttrs[key]) {
                dynamicAttrs.push(dynAttrs[key])
              }
            })
          }
        } catch (e) { /* ignore */ }

        return {
          ...offer,
          image,
          images: imageUrls,
          specs,
          dynamicAttrs,
          merchantAvatar: this.normalizeAvatar(offer.merchantAvatar || offer.avatar || offer.logo),
          publishTime: formatRelativeTime(offer.publishTime)
        }
      }

      const offers = (data.offers || []).map(normalizeOffer)
      const merchantGroups = this.normalizeMerchantGroups(data.merchantGroups, offers)

      this.setData({
        spu: {
          ...data,
          name: data.name || ((data.brand || '') + ' ' + (data.model || '')).trim()
        },
        offers,
        merchantGroups,
        loading: false,
        unavailable: false
      })
    } catch (e) {
      this.setData({ loading: false, unavailable: true })
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  normalizeAvatar(url) {
    if (typeof url !== 'string') return ''
    const value = url.trim()
    if (!value) return ''
    if (/^(https?:\/\/|\/|wxfile:\/\/|cloud:\/\/)/.test(value)) return value
    return ''
  },

  normalizeMerchantGroups(groups, fallbackOffers) {
    const sourceGroups = Array.isArray(groups) && groups.length
      ? groups
      : this.groupOffersByMerchant(fallbackOffers)

    return sourceGroups.map((group, index) => {
      const normalizedOffers = (group.offers || []).map(offer => {
        return offer.specs ? offer : this.normalizeOfferLite(offer)
      })
      const expanded = index === 0
      const visibleOffers = expanded ? normalizedOffers : normalizedOffers.slice(0, 3)
      return {
        ...group,
        merchantAvatar: this.normalizeAvatar(group.merchantAvatar),
        startingPrice: group.startingPrice || (normalizedOffers[0] ? normalizedOffers[0].price : ''),
        offerCount: group.offerCount || normalizedOffers.length,
        coverImage: group.coverImage || (normalizedOffers[0] ? normalizedOffers[0].image : '/assets/default-phone.png'),
        offers: normalizedOffers,
        visibleOffers,
        expanded,
        hiddenCount: Math.max(normalizedOffers.length - visibleOffers.length, 0)
      }
    })
  },

  normalizeOfferLite(offer) {
    let image = '/assets/default-phone.png'
    let imageUrls = []
    try {
      const arr = typeof offer.images === 'string' ? JSON.parse(offer.images) : offer.images
      if (Array.isArray(arr) && arr.length > 0) {
        imageUrls = arr
        image = arr[0]
      }
    } catch (e) { /* ignore */ }
    if (imageUrls.length === 0 && typeof offer.images === 'string' && offer.images.trim()) {
      imageUrls = [offer.images.trim()]
      image = offer.images.trim()
    }

    const specs = []
    try {
      const skuSpecs = typeof offer.skuSpecs === 'string' ? JSON.parse(offer.skuSpecs) : offer.skuSpecs
      if (skuSpecs && typeof skuSpecs === 'object') {
        Object.keys(skuSpecs).forEach(key => {
          if (skuSpecs[key] && key !== 'lens_type') specs.push(skuSpecs[key])
        })
      }
    } catch (e) { /* ignore */ }

    const dynamicAttrs = []
    try {
      const dynAttrs = typeof offer.dynamicAttributes === 'string' ? JSON.parse(offer.dynamicAttributes) : offer.dynamicAttributes
      if (dynAttrs && typeof dynAttrs === 'object') {
        Object.keys(dynAttrs).forEach(key => {
          if (dynAttrs[key]) dynamicAttrs.push(dynAttrs[key])
        })
      }
    } catch (e) { /* ignore */ }

    return {
      ...offer,
      image,
      images: imageUrls,
      specs,
      dynamicAttrs,
      merchantAvatar: this.normalizeAvatar(offer.merchantAvatar || offer.avatar || offer.logo),
      publishTime: formatRelativeTime(offer.publishTime)
    }
  },

  groupOffersByMerchant(offers) {
    const map = {}
    offers.forEach(offer => {
      const key = String(offer.sellerId || 0)
      if (!map[key]) {
        map[key] = {
          sellerId: offer.sellerId,
          merchantName: offer.merchantName || '未知商家',
          merchantAvatar: offer.merchantAvatar,
          startingPrice: offer.price,
          coverImage: offer.image,
          offers: []
        }
      }
      map[key].offers.push(offer)
      if (!map[key].startingPrice || Number(offer.price) < Number(map[key].startingPrice)) {
        map[key].startingPrice = offer.price
      }
    })
    return Object.keys(map).map(key => map[key])
  },

  toggleMerchantGroup(e) {
    const sellerId = String(e.currentTarget.dataset.sellerId || '')
    const groups = this.data.merchantGroups.map(group => {
      if (String(group.sellerId || '') !== sellerId) return group
      const expanded = !group.expanded
      const visibleOffers = expanded ? group.offers : group.offers.slice(0, 3)
      return {
        ...group,
        expanded,
        visibleOffers,
        hiddenCount: Math.max(group.offers.length - visibleOffers.length, 0)
      }
    })
    this.setData({ merchantGroups: groups })
  },

  goMerchantShop(e) {
    const merchantId = e.currentTarget.dataset.sellerId
    const name = encodeURIComponent(e.currentTarget.dataset.name || '商家')
    const logo = encodeURIComponent(e.currentTarget.dataset.avatar || '')
    if (merchantId) {
      wx.navigateTo({ url: `/pages/merchant-shop/merchant-shop?merchantId=${merchantId}&merchantName=${name}&logo=${logo}` })
    }
  },

  goOfferDetail(e) {
    const offerId = e.currentTarget.dataset.id
    if (offerId) {
      wx.navigateTo({
        url: `/pages/listing-detail/listing-detail?id=${offerId}`
      })
    }
  },

  previewImage(e) {
    const current = e.currentTarget.dataset.src
    const urls = this.normalizePreviewUrls(e.currentTarget.dataset.urls, current)
    if (current && urls.length) {
      wx.previewImage({ current, urls })
    }
  },

  normalizePreviewUrls(urls, current) {
    if (Array.isArray(urls)) return urls.filter(Boolean)
    if (typeof urls === 'string' && urls.trim()) {
      try {
        const parsed = JSON.parse(urls)
        if (Array.isArray(parsed)) return parsed.filter(Boolean)
      } catch (e) { /* ignore */ }
      return [urls.trim()]
    }
    return current ? [current] : []
  }
})
