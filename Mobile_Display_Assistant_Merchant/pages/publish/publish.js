const MAX_UPLOAD_IMAGE_SIZE = 10 * 1024 * 1024;
const COMPRESS_TARGET_SIZE = 8 * 1024 * 1024;
const COMPRESS_QUALITIES = [80, 60, 40, 30];
const DUPLICATE_ORIGINAL_PRICE_KEYS = ['original_price', 'originalPrice'];
const MAX_IMAGE_COUNT = 6;
const MIN_DESCRIPTION_LENGTH = 8;
const MAX_PRICE_VALUE = 9999999;

function isDuplicateOriginalPriceAttr(attr) {
  return attr && DUPLICATE_ORIGINAL_PRICE_KEYS.indexOf(attr.attrKey) >= 0;
}

function normalizeText(value) {
  return String(value || '').trim().replace(/\s+/g, ' ');
}

function parseRequiredPrice(value, label) {
  const text = String(value || '').trim();
  if (!text) {
    throw new Error(`请填写${label}`);
  }
  if (!/^\d+(\.\d{1,2})?$/.test(text)) {
    throw new Error(`${label}最多保留2位小数`);
  }
  const amount = Number(text);
  if (!Number.isFinite(amount) || amount <= 0) {
    throw new Error(`${label}必须大于0`);
  }
  if (amount > MAX_PRICE_VALUE) {
    throw new Error(`${label}金额过高，请核对`);
  }
  return amount;
}

function normalizeRequiredImages(images, label) {
  const list = Array.isArray(images) ? images.filter(Boolean) : [];
  if (!list.length) {
    throw new Error(`请上传${label}`);
  }
  if (list.length > MAX_IMAGE_COUNT) {
    throw new Error(`${label}最多${MAX_IMAGE_COUNT}张`);
  }
  return list;
}

function normalizeDescription(description) {
  const text = normalizeText(description);
  if (!text) {
    throw new Error('请填写货源描述');
  }
  if (text.length < MIN_DESCRIPTION_LENGTH) {
    throw new Error(`货源描述至少${MIN_DESCRIPTION_LENGTH}个字`);
  }
  return text;
}

function assertReasonableUsedPrice(priceValue, originalPriceValue) {
  if (priceValue > originalPriceValue * 1.2) {
    throw new Error('出售价格不能明显高于官方指导价');
  }
}

function normalizeCategoryAttributes(attributes, existingData) {
  return (attributes || [])
    .filter(attr => !isDuplicateOriginalPriceAttr(attr))
    .map(attr => {
      const currentValue = existingData ? existingData[attr.attrKey] : undefined;
      const currentIndex = attr.options ? attr.options.indexOf(currentValue) : 0;
      return Object.assign({}, attr, {
        currentIndex: currentIndex >= 0 ? currentIndex : 0
      });
    });
}

function splitCategoryAttributes(attributes) {
  return {
    skuAttributes: attributes.filter(attr => attr.isSkuAttr),
    extraAttributes: attributes.filter(attr => !attr.isSkuAttr)
  };
}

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

function getFileSize(filePath) {
  return new Promise((resolve, reject) => {
    wx.getFileInfo({
      filePath,
      success(res) {
        resolve(res.size || 0);
      },
      fail: reject
    });
  });
}

function compressImage(filePath, quality) {
  return new Promise((resolve) => {
    if (!wx.compressImage) {
      resolve(filePath);
      return;
    }

    wx.compressImage({
      src: filePath,
      quality,
      success(res) {
        resolve(res.tempFilePath || filePath);
      },
      fail() {
        resolve(filePath);
      }
    });
  });
}

function prepareImageForUpload(filePath) {
  return getFileSize(filePath).then(size => {
    if (size <= COMPRESS_TARGET_SIZE) {
      return filePath;
    }

    let chain = Promise.resolve(filePath);
    COMPRESS_QUALITIES.forEach(quality => {
      chain = chain.then(currentPath => getFileSize(currentPath).then(currentSize => {
        if (currentSize <= COMPRESS_TARGET_SIZE) {
          return currentPath;
        }
        return compressImage(currentPath, quality);
      }));
    });

    return chain.then(finalPath => getFileSize(finalPath).then(finalSize => {
      if (finalSize > MAX_UPLOAD_IMAGE_SIZE) {
        throw new Error('图片过大，请换一张或先压缩后上传');
      }
      return finalPath;
    }));
  });
}

function parseUploadResponse(res) {
  let body = {};
  try {
    body = typeof res.data === 'string' ? JSON.parse(res.data) : (res.data || {});
  } catch (e) {
    throw new Error('上传响应解析失败');
  }

  if (res.statusCode === 413 || body.code === 413) {
    throw new Error(body.message || '图片过大，请压缩后重试');
  }
  if (res.statusCode < 200 || res.statusCode >= 300) {
    throw new Error(body.message || '图片上传失败');
  }
  if (body.code !== 200) {
    throw new Error(body.message || '图片上传失败');
  }
  if (!body.data || !body.data.url) {
    throw new Error('上传成功但未返回图片地址');
  }
  return body.data.url;
}

Page({
  data: {
    brandTree: [],
    activePublishTab: 'goods',
    isEditMode: false,
    editGoodsId: null,
    isSpuAuditEditMode: false,
    editSpuAuditId: null,
    editingSpuRejectReason: '',
    spuId: null,

    // 商品类目
    categoryList: [],
    categoryIndex: 0,
    categoryText: '',
    categoryId: null,
    categoryAttributes: [],
    skuAttributes: [],
    extraAttributes: [],
    dynamicFormData: {},
    focusField: '',

    // 机型选择 (SPU) - 所有类目都使用 picker 选择
    brandRange: [],
    brandIndex: 0,
    brandText: '',
    modelRange: [],
    modelIndex: 0,
    modelText: '',

    // SPU 原价
    officialPrice: '',
    officialImages: [],

    // 机器实况 (Item)
    conditionRange: ['全新', '充新', '靓', '小花', '大花'],
    conditionLevelRange: [1, 2, 3, 4, 5],
    conditionIndex: 0,
    conditionText: '',
    price: '',
    description: '',
    images: [],
    batchItems: [],

    showSuccessModal: false,

    // SPU 搜索步骤
    spuSearchStep: false,
    spuSearchKeyword: '',
    spuSearchResults: [],
    selectedSpu: null,

    showCreateSpuPanel: false,
    createSpuAuditResult: null,
    newSpuCategoryIndex: 0,
    newSpuForm: {
      categoryId: null,
      categoryText: '',
      brand: '',
      model: '',
      officialPrice: ''
    },
    newSpuOfficialImages: []
  },

  onLoad() {
    this.fetchCategories();
  },

  switchPublishTab(e) {
    const tab = e.currentTarget.dataset.tab;
    if (!tab || tab === this.data.activePublishTab) return;
    if (this.data.isEditMode && tab === 'spu') return;
    this.setData({
      activePublishTab: tab,
      focusField: '',
      createSpuAuditResult: null
    });
    if (tab === 'goods') {
      this.refreshApprovedSpuOptions();
    }
  },

  refreshApprovedSpuOptions(preferredCategoryId) {
    const categoryId = preferredCategoryId || this.data.categoryId || this.data.newSpuForm.categoryId;
    if (!categoryId) return;

    const categoryIndex = this.data.categoryList.findIndex(c => String(c.id) === String(categoryId));
    const category = categoryIndex >= 0 ? this.data.categoryList[categoryIndex] : null;
    const resolvedCategoryId = category ? category.id : categoryId;

    if (!this.data.categoryId && category) {
      this.setData({
        categoryIndex,
        categoryId: category.id,
        categoryText: category.name
      });
    }

    this.fetchBrandTree(resolvedCategoryId);
    this.fetchCategoryAttributes(resolvedCategoryId);
  },

  onShow() {
    if (typeof this.getTabBar === 'function' && this.getTabBar()) {
      this.getTabBar().setData({ selected: 2 });
    }

    const app = getApp();
    if (app.globalData && app.globalData.editGoodsId) {
      const editId = app.globalData.editGoodsId;
      app.globalData.editGoodsId = null;

      this.setData({
        isEditMode: true,
        editGoodsId: editId,
        activePublishTab: 'goods',
        spuSearchStep: false
      });

      this.fetchItemDetail(editId);
      return;
    }

    if (app.globalData && app.globalData.editSpuAuditId) {
      const editSpuAuditId = app.globalData.editSpuAuditId;
      app.globalData.editSpuAuditId = null;

      this.setData({
        isEditMode: false,
        isSpuAuditEditMode: true,
        editSpuAuditId,
        activePublishTab: 'spu',
        spuSearchStep: false,
        createSpuAuditResult: null
      });

      this.fetchSpuAuditDetail(editSpuAuditId);
      return;
    }

    if (this.data.activePublishTab === 'goods') {
      this.refreshApprovedSpuOptions();
    }
  },

  // --- SPU 搜索步骤 ---
  onSpuSearchInput(e) {
    this.setData({ spuSearchKeyword: e.detail.value });
  },

  onSpuSearchConfirm() {
    const keyword = this.data.spuSearchKeyword.trim();
    if (!keyword) return;

    const { request } = require('../../utils/request.js');
    request({
      url: '/v1/dict/spu/search',
      method: 'GET',
      data: { keyword }
    }).then(data => {
      const results = (data || []).map(item => ({
        ...item,
        name: item.name || ((item.brand || '') + ' ' + (item.model || '')).trim()
      }));
      this.setData({ spuSearchResults: results, showCreateSpuPanel: results.length === 0 });
    }).catch(() => {
      wx.showToast({ title: '搜索失败', icon: 'none' });
    });
  },

  onShowCreateSpuPanel() {
    const keyword = this.data.spuSearchKeyword.trim();
    const parts = keyword.split(/\s+/);
    const category = this.data.categoryList[this.data.newSpuCategoryIndex] || this.data.categoryList[0] || {};
    this.setData({
      showCreateSpuPanel: true,
      newSpuForm: {
        categoryId: category.id || null,
        categoryText: category.name || '',
        brand: parts[0] || this.data.brandText || '',
        model: parts.slice(1).join(' ') || this.data.modelText || '',
        officialPrice: ''
      }
    });
  },

  resetNewSpuForm() {
    if (this.data.isSpuAuditEditMode) {
      this.cancelSpuAuditEdit();
      return;
    }

    const category = this.data.categoryList[this.data.newSpuCategoryIndex] || this.data.categoryList[0] || {};
    this.setData({
      createSpuAuditResult: null,
      newSpuForm: {
        categoryId: category.id || null,
        categoryText: category.name || '',
        brand: '',
        model: '',
        officialPrice: ''
      },
      newSpuOfficialImages: []
    });
  },

  cancelSpuAuditEdit() {
    this.resetForm();
    wx.navigateTo({ url: '/pages/spu-audit/spu-audit' });
  },

  onCreateSpuCategoryChange(e) {
    const index = Number(e.detail.value || 0);
    const category = this.data.categoryList[index] || {};
    this.setData({
      newSpuCategoryIndex: index,
      newSpuForm: Object.assign({}, this.data.newSpuForm, {
        categoryId: category.id || null,
        categoryText: category.name || ''
      })
    });
  },

  onNewSpuInput(e) {
    const field = e.currentTarget.dataset.field;
    if (!field) return;
    const form = Object.assign({}, this.data.newSpuForm, { [field]: e.detail.value });
    this.setData({ newSpuForm: form });
  },

  onChooseOfficialImage() {
    const { chooseMediaWithPermission } = require('../../utils/media-permission.js');
    chooseMediaWithPermission({
      count: 6 - this.data.newSpuOfficialImages.length,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        this.setData({
          newSpuOfficialImages: this.data.newSpuOfficialImages.concat(res.tempFiles.map(file => file.tempFilePath))
        });
      }
    });
  },

  onDeleteOfficialImage(e) {
    const images = this.data.newSpuOfficialImages.slice();
    images.splice(e.currentTarget.dataset.index, 1);
    this.setData({ newSpuOfficialImages: images });
  },

  fetchSpuAuditDetail(id) {
    const { request } = require('../../utils/request.js');
    wx.showLoading({ title: '加载数据中' });
    request({
      url: `/v1/merchant/spu/audit/${id}`,
      method: 'GET'
    }).then(data => {
      const officialImages = parseJsonArray(data.officialImages);
      const categoryIndex = this.data.categoryList.findIndex(c => String(c.id) === String(data.categoryId));
      this.setData({
        newSpuCategoryIndex: categoryIndex >= 0 ? categoryIndex : this.data.newSpuCategoryIndex,
        newSpuForm: {
          categoryId: data.categoryId || null,
          categoryText: data.categoryName || '',
          brand: data.brand || '',
          model: data.model || '',
          officialPrice: data.officialPrice ? String(data.officialPrice) : ''
        },
        newSpuOfficialImages: officialImages,
        editingSpuRejectReason: data.rejectReason || '',
        createSpuAuditResult: {
          name: data.name || `${data.brand || ''} ${data.model || ''}`.trim(),
          statusText: data.rejectReason ? `已被驳回：${data.rejectReason}` : '已被驳回，请修改后重新提交',
          statusType: 'rejected'
        }
      });
      wx.hideLoading();
    }).catch(() => {
      wx.hideLoading();
      wx.showToast({ title: '加载失败', icon: 'none' });
    });
  },

  onCreateSpuSubmit() {
    const { request } = require('../../utils/request.js');
    const form = this.data.newSpuForm;
    let officialImages = [];
    let officialPriceValue = 0;
    const brand = normalizeText(form.brand);
    const model = normalizeText(form.model);

    try {
      officialImages = normalizeRequiredImages(this.data.newSpuOfficialImages, '官方图片');
      if (!form.categoryId || !brand || !model) {
        throw new Error('请完整填写新机型信息');
      }
      officialPriceValue = parseRequiredPrice(form.officialPrice, '官方指导价');
    } catch (err) {
      wx.showToast({ title: err.message || '请完整填写新机型信息', icon: 'none' });
      return;
    }

    wx.showLoading({ title: '保存机型中', mask: true });
    this.uploadImages(officialImages).then(uploadedOfficialImages => {
      if (this.data.isSpuAuditEditMode) {
        return request({
          url: `/v1/merchant/spu/audit/${this.data.editSpuAuditId}/resubmit`,
          method: 'POST',
          data: {
            officialPrice: officialPriceValue,
            officialImages: uploadedOfficialImages
          }
        }).then(() => null);
      }

      return request({
        url: '/v1/merchant/spu',
        method: 'POST',
        data: {
          categoryId: form.categoryId,
          brand,
          model,
          officialPrice: officialPriceValue,
          officialImages: uploadedOfficialImages
        }
      });
    }).then(spu => {
      wx.hideLoading();
      if (this.data.isSpuAuditEditMode) {
        wx.showToast({ title: '提交成功', icon: 'success' });
        setTimeout(() => {
          this.resetForm();
          wx.navigateTo({ url: '/pages/spu-audit/spu-audit' });
        }, 800);
        return;
      }

      const status = Number(spu && spu.verificationStatus);
      const isApproved = status === 1;
      const isRejected = status === 2;
      if (isApproved) {
        wx.showToast({ title: '机型已存在', icon: 'success' });
      } else if (isRejected) {
        wx.showToast({ title: '该机型已被驳回', icon: 'none' });
      } else {
        wx.showToast({ title: '已提交审核', icon: 'success' });
      }
      this.setData({
        spuSearchResults: isApproved ? [spu] : [],
        showCreateSpuPanel: false,
        createSpuAuditResult: {
          name: spu && spu.name ? spu.name : `${brand} ${model}`,
          statusText: isApproved
            ? '已通过，可在发布新货源中选择'
            : isRejected
              ? '已被驳回，请到“我的-我的新机型审核”处理'
              : '待平台审核，通过后会进入品牌型号库',
          statusType: isApproved ? 'approved' : isRejected ? 'rejected' : 'pending'
        },
        newSpuForm: {
          categoryId: form.categoryId,
          categoryText: form.categoryText,
          brand: '',
          model: '',
          officialPrice: ''
        },
        newSpuOfficialImages: []
      });
      if (isApproved && spu) {
        this.applySelectedSpu(spu);
      }
    }).catch(err => {
      wx.hideLoading();
      wx.showToast({ title: err.message || '保存机型失败', icon: 'none' });
    });
  },

  onSpuSelect(e) {
    const index = e.currentTarget.dataset.index;
    const spu = this.data.spuSearchResults[index];
    if (!spu) return;

    this.applySelectedSpu(spu);
  },

  goToMySpuAudit() {
    // 跳转到"我的新机型审核"独立页面查看四状态记录
    wx.navigateTo({ url: '/pages/spu-audit/spu-audit' });
  },

  applySelectedSpu(spu) {
    this.setData({
      selectedSpu: spu,
      spuSearchStep: false,
      spuId: spu.id,
      categoryId: spu.categoryId,
      categoryText: spu.categoryName || '',
      brandText: spu.brand || '',
      modelText: spu.model || '',
      officialPrice: spu.officialPrice ? String(spu.officialPrice) : '',
      officialImages: parseJsonArray(spu.officialImages)
    });

    // 加载该类目的品牌树和属性配置
    if (spu.categoryId) {
      const catIndex = this.data.categoryList.findIndex(c => c.id === spu.categoryId);
      if (catIndex >= 0) {
        this.setData({ categoryIndex: catIndex });
      }
      this.fetchBrandTree(spu.categoryId);
      this.fetchCategoryAttributes(spu.categoryId);
    }
  },

  onSpuSearchBack() {
    this.setData({
      spuSearchStep: false,
      spuSearchKeyword: '',
      spuSearchResults: [],
      showCreateSpuPanel: false
    });
  },

  onReselectSpu() {
    this.setData({
      spuSearchStep: true,
      selectedSpu: null,
      spuSearchKeyword: '',
      spuSearchResults: [],
      officialPrice: '',
      officialImages: [],
      showCreateSpuPanel: false
    });
  },
  // --- SPU 搜索步骤结束 ---

  /** 获取品牌机型树（可按类目过滤） */
  fetchBrandTree(categoryId) {
    const { request } = require('../../utils/request.js');
    const params = categoryId ? { categoryId: categoryId } : {};

    request({
      url: '/v1/dict/brands',
      method: 'GET',
      data: params
    }).then(data => {
      this.setData({ brandTree: data || [] });
      if (data && data.length > 0) {
        const brandRange = data.map(item => item.brand);
        const currentBrandText = this.data.brandText;
        const currentModelText = this.data.modelText;
        const matchedBrandIndex = currentBrandText ? data.findIndex(item => item.brand === currentBrandText) : -1;
        const brandIndex = matchedBrandIndex >= 0 ? matchedBrandIndex : 0;
        const selectedBrand = data[brandIndex];
        const modelRange = selectedBrand.models.map(m => m.name);
        const matchedModelIndex = currentModelText ? selectedBrand.models.findIndex(m => m.name === currentModelText) : -1;
        const modelIndex = matchedModelIndex >= 0 ? matchedModelIndex : 0;
        const selectedModel = selectedBrand.models[modelIndex];
        this.setData({
          brandRange: brandRange,
          brandIndex: brandIndex,
          brandText: selectedBrand.brand,
          modelRange: modelRange,
          modelIndex: modelIndex,
          modelText: modelRange[modelIndex] || '',
          spuId: selectedModel?.spuId || this.data.spuId,
          officialPrice: selectedModel?.officialPrice ? String(selectedModel.officialPrice) : (this.data.officialPrice || ''),
          officialImages: parseJsonArray(selectedModel?.officialImages)
        });
      } else {
        this.setData({
          brandRange: [],
          brandIndex: 0,
          brandText: '',
          modelRange: [],
          modelIndex: 0,
          modelText: '',
          officialPrice: '',
          officialImages: []
        });
      }
    }).catch(() => {
      wx.showToast({ title: '加载品牌数据失败', icon: 'none' });
    });
  },

  /** 获取商品类目列表 */
  fetchCategories() {
    const { request } = require('../../utils/request.js');
    request({
      url: '/v1/dict/categories',
      method: 'GET'
    }).then(data => {
      const list = data || [];
      const category = list[this.data.newSpuCategoryIndex] || list[0] || {};
      this.setData({
        categoryList: list,
        newSpuForm: Object.assign({}, this.data.newSpuForm, {
          categoryId: this.data.newSpuForm.categoryId || category.id || null,
          categoryText: this.data.newSpuForm.categoryText || category.name || ''
        })
      });
    }).catch(() => {
      wx.showToast({ title: '加载类目失败', icon: 'none' });
    });
  },

  /** 类目选择变更 */
  onCategoryChange(e) {
    const index = e.detail.value;
    const category = this.data.categoryList[index];
    this.setData({
      categoryIndex: index,
      categoryText: category.name,
      categoryId: category.id,
      brandText: '',
      brandIndex: 0,
      modelText: '',
      modelIndex: 0,
      spuId: null,
      officialPrice: '',
      officialImages: [],
      dynamicFormData: {},
      categoryAttributes: [],
      skuAttributes: [],
      extraAttributes: [],
      brandRange: [],
      modelRange: []
    });
    this.fetchBrandTree(category.id);
    this.fetchCategoryAttributes(category.id);
  },

  /** 品牌选择变更 */
  onBrandChange(e) {
    const index = e.detail.value;
    const brandTree = this.data.brandTree;
    const brand = brandTree[index];
    if (!brand) return;

    const modelRange = brand.models.map(m => m.name);
    const firstModel = brand.models[0];

    this.setData({
      brandIndex: index,
      brandText: brand.brand,
      modelRange: modelRange,
      modelIndex: 0,
      modelText: modelRange[0] || '',
      spuId: firstModel?.spuId || null,
      officialPrice: firstModel?.officialPrice ? String(firstModel.officialPrice) : '',
      officialImages: parseJsonArray(firstModel?.officialImages)
    });
  },

  /** 型号选择变更 */
  onModelChange(e) {
    const index = e.detail.value;
    const brand = this.data.brandTree[this.data.brandIndex];
    if (!brand) return;

    const model = brand.models[index];
    if (!model) return;

    this.setData({
      modelIndex: index,
      modelText: model.name,
      spuId: model.spuId || null,
      officialPrice: model.officialPrice ? String(model.officialPrice) : '',
      officialImages: parseJsonArray(model.officialImages)
    });
  },

  /** 获取类目属性配置并初始化动态表单 */
  fetchCategoryAttributes(categoryId) {
    const { request } = require('../../utils/request.js');
    request({
      url: `/v1/dict/categories/${categoryId}/attributes`,
      method: 'GET'
    }).then(data => {
      const attributes = normalizeCategoryAttributes(data);
      this.setData(Object.assign({ categoryAttributes: attributes }, splitCategoryAttributes(attributes)));
    }).catch(() => {
      wx.showToast({ title: '加载属性配置失败', icon: 'none' });
    });
  },

  onFieldFocusTap(e) {
    const focusField = e.currentTarget.dataset.focus;
    if (!focusField) return;

    this.setData({ focusField: '' });
    wx.nextTick(() => {
      this.setData({ focusField });
    });
  },

  onFieldBlur() {
    this.setData({ focusField: '' });
  },

  /** 动态 input 绑定 */
  onDynamicInput(e) {
    const key = e.currentTarget.dataset.key;
    const value = e.detail.value;
    const dynamicFormData = this.data.dynamicFormData;
    dynamicFormData[key] = value;
    this.setData({ dynamicFormData: dynamicFormData });
  },

  /** 动态 picker 绑定 */
  onDynamicPickerChange(e) {
    const key = e.currentTarget.dataset.key;
    const index = e.detail.value;
    const attr = this.data.categoryAttributes.find(a => a.attrKey === key);
    if (attr && attr.options) {
      const dynamicFormData = this.data.dynamicFormData;
      dynamicFormData[key] = attr.options[index];
      // 更新 picker 的 currentIndex 用于回显
      const updatedAttributes = this.data.categoryAttributes.map(a => {
        if (a.attrKey === key) {
          return Object.assign({}, a, { currentIndex: index });
        }
        return a;
      });
      this.setData(Object.assign({
        dynamicFormData: dynamicFormData,
        categoryAttributes: updatedAttributes
      }, splitCategoryAttributes(updatedAttributes)));
    }
  },

  /** 获取单机详情（编辑模式） */
  fetchItemDetail(itemId) {
    const { request } = require('../../utils/request.js');

    wx.showLoading({ title: '加载数据中' });

    request({
      url: `/v1/phone-items/${itemId}/detail`,
      method: 'GET'
    }).then(data => {
      // images 可能是 JSON 字符串或数组，统一解析
      let images = [];
      try {
        images = typeof data.images === 'string' ? JSON.parse(data.images) : (data.images || []);
      } catch (e) { images = []; }

      // 将文本值映射回 picker 的 index
      const conditionText = data.conditionText || '';
      const conditionIndex = this.data.conditionRange.indexOf(conditionText);

      // 从 dynamicAttributes 中提取属性值
      let dynamicFormData = {};
      try {
        dynamicFormData = typeof data.dynamicAttributes === 'string'
          ? JSON.parse(data.dynamicAttributes) : (data.dynamicAttributes || {});
      } catch (e) { dynamicFormData = {}; }
      DUPLICATE_ORIGINAL_PRICE_KEYS.forEach(key => {
        delete dynamicFormData[key];
      });

      // 解析 SKU 规格（skuSpecs 是 JSON 字符串，如 {"color":"黑色","ram":"8GB"}）
      let skuSpecs = {};
      try {
        skuSpecs = typeof data.skuSpecs === 'string'
          ? JSON.parse(data.skuSpecs) : (data.skuSpecs || {});
      } catch (e) { skuSpecs = {}; }

      // 将 skuSpecs 合并到 dynamicFormData 中，用于回填动态表单
      Object.assign(dynamicFormData, skuSpecs);

      // 回填类目信息
      const categoryId = data.categoryId || null;
      const categoryName = data.categoryName || '';
      const categoryIndex = this.data.categoryList.findIndex(c => c.id === categoryId);

      const setDataObj = {
        brandText: data.brand || '',
        modelText: data.model || '',
        spuId: data.spuId || null,
        conditionText: conditionText,
        conditionIndex: conditionIndex >= 0 ? conditionIndex : 0,
        price: String(data.price || ''),
        officialPrice: data.originalPrice ? String(data.originalPrice) : '',
        description: data.description || '',
        images: images,
        categoryId: categoryId,
        categoryText: categoryName,
        categoryIndex: categoryIndex >= 0 ? categoryIndex : 0,
        dynamicFormData: dynamicFormData
      };

      this.setData(setDataObj);

      // 加载类目属性配置（用于回填动态表单）
      if (categoryId) {
        this.fetchCategoryAttributesForEdit(categoryId, dynamicFormData);
        this.fetchBrandTreeForEdit(categoryId, data.brand, data.model);
      }

      wx.hideLoading();
    }).catch(() => {
      wx.hideLoading();
      wx.showToast({ title: '加载失败', icon: 'none' });
    });
  },

  /** 编辑模式下获取类目属性并回填 picker 的 currentIndex */
  fetchCategoryAttributesForEdit(categoryId, existingData) {
    const { request } = require('../../utils/request.js');
    request({
      url: `/v1/dict/categories/${categoryId}/attributes`,
      method: 'GET'
    }).then(data => {
      const attributes = (data || []).map(attr => {
        return attr;
      });
      const normalizedAttributes = normalizeCategoryAttributes(attributes, existingData);
      this.setData(Object.assign(
        { categoryAttributes: normalizedAttributes },
        splitCategoryAttributes(normalizedAttributes)
      ));
    }).catch(() => {});
  },

  /** 编辑模式下获取品牌树并回填选择器 */
  fetchBrandTreeForEdit(categoryId, brandName, modelName) {
    const { request } = require('../../utils/request.js');
    request({
      url: '/v1/dict/brands',
      method: 'GET',
      data: { categoryId: categoryId }
    }).then(data => {
      if (!data || data.length === 0) return;

      this.setData({ brandTree: data });

      // 查找品牌索引
      const brandIndex = data.findIndex(b => b.brand === brandName);
      if (brandIndex >= 0) {
        const brand = data[brandIndex];
        const modelRange = brand.models.map(m => m.name);
        const modelIndex = brand.models.findIndex(m => m.name === modelName);

        this.setData({
          brandRange: data.map(b => b.brand),
          brandIndex: brandIndex,
          brandText: brandName,
          modelRange: modelRange,
          modelIndex: modelIndex >= 0 ? modelIndex : 0,
          modelText: modelName || modelRange[0] || ''
        });
      } else {
        // 品牌不在预定义列表中，设置为空
        this.setData({
          brandRange: data.map(b => b.brand),
          brandText: brandName,
          modelRange: [],
          modelText: modelName || ''
        });
      }
    }).catch(() => {});
  },

  onConditionChange(e) {
    this.setData({
      conditionText: this.data.conditionRange[e.detail.value],
      conditionIndex: e.detail.value
    });
  },

  onPriceInput(e) { this.setData({ price: e.detail.value }); },
  onOfficialPriceInput(e) { this.setData({ officialPrice: e.detail.value }); },
  onDescInput(e) { this.setData({ description: e.detail.value }); },

  onChooseImage() {
    const { chooseMediaWithPermission } = require('../../utils/media-permission.js');
    chooseMediaWithPermission({
      count: 6 - this.data.images.length,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        this.setData({ images: this.data.images.concat(res.tempFiles.map(file => file.tempFilePath)) });
      }
    });
  },

  onDeleteImage(e) {
    const images = this.data.images;
    images.splice(e.currentTarget.dataset.index, 1);
    this.setData({ images });
  },

  /** 上传图片到COS */
  uploadImages(localPaths) {
    const uploadUrl = getApp().globalData.baseUrl + '/v1/upload/image/merchant';
    const token = getApp().globalData.token;

    const tasks = localPaths.map(filePath => {
      const isCosUrl = filePath.startsWith('https://') && !filePath.startsWith('https://tmp');
      if (isCosUrl) {
        return Promise.resolve(filePath);
      }
      return prepareImageForUpload(filePath).then(uploadPath => {
        return new Promise((resolve, reject) => {
          wx.uploadFile({
            url: uploadUrl,
            filePath: uploadPath,
            name: 'file',
            header: { 'Authorization': `Bearer ${token}` },
            success(res) {
              try {
                resolve(parseUploadResponse(res));
              } catch (err) {
                reject(err);
              }
            },
            fail(err) {
              reject(new Error(err.errMsg || '图片上传失败'));
            }
          });
        });
      });
    });

    return Promise.all(tasks);
  },

  buildCurrentDraft() {
    const {
      brandText, modelText, conditionText, price, officialPrice, description, images,
      spuId, conditionLevelRange, conditionIndex, categoryId, dynamicFormData, categoryAttributes
    } = this.data;

    if (!categoryId) {
      throw new Error('请选择商品类目');
    }
    if (!brandText || !modelText) {
      throw new Error('请选择品牌和型号');
    }
    if (!conditionText || !price || !description || !images.length) {
      throw new Error('请完整录入全部必填项与实拍照片');
    }

    const priceValue = parseRequiredPrice(price, '出售价格');
    const originalPriceValue = parseRequiredPrice(officialPrice, '官方指导价');
    assertReasonableUsedPrice(priceValue, originalPriceValue);
    const normalizedDescription = normalizeDescription(description);
    const normalizedImages = normalizeRequiredImages(images, '实拍照片');

    const skuSpecs = {};
    const dynamicAttributes = {};
    if (categoryAttributes && categoryAttributes.length > 0) {
      for (let i = 0; i < categoryAttributes.length; i++) {
        const attr = categoryAttributes[i];
        const value = dynamicFormData[attr.attrKey];
        if (attr.isRequired && !value) {
          throw new Error(`请填写${attr.attrName}`);
        }
        if (value) {
          if (attr.isSkuAttr) {
            skuSpecs[attr.attrKey] = value;
          } else if (!isDuplicateOriginalPriceAttr(attr)) {
            dynamicAttributes[attr.attrKey] = value;
          }
        }
      }
    }

    const specText = Object.values(skuSpecs).filter(Boolean).join(' / ');
    return {
      localId: Date.now() + Math.floor(Math.random() * 1000),
      specText,
      price: priceValue,
      conditionDesc: conditionText,
      images: normalizedImages.slice(),
      submitData: {
        spuId: spuId,
        categoryId: categoryId,
        brand: normalizeText(brandText),
        model: normalizeText(modelText),
        skuSpecs: Object.keys(skuSpecs).length > 0 ? skuSpecs : null,
        conditionLevel: conditionLevelRange[conditionIndex],
        conditionDesc: conditionText,
        price: priceValue,
        originalPrice: originalPriceValue,
        description: normalizedDescription,
        images: normalizedImages.slice(),
        dynamicAttributes: Object.keys(dynamicAttributes).length > 0 ? dynamicAttributes : null
      }
    };
  },

  onAddBatchItem() {
    try {
      const draft = this.buildCurrentDraft();
      this.setData({ batchItems: this.data.batchItems.concat(draft) });
      wx.showToast({ title: '已加入批量清单', icon: 'success' });
    } catch (err) {
      wx.showToast({ title: err.message || '请完善规格信息', icon: 'none' });
    }
  },

  onRemoveBatchItem(e) {
    const localId = Number(e.currentTarget.dataset.id);
    this.setData({
      batchItems: this.data.batchItems.filter(item => Number(item.localId) !== localId)
    });
  },

  onSubmitBatch() {
    const { request } = require('../../utils/request.js');
    if (!this.data.batchItems.length) {
      wx.showToast({ title: '请先加入批量清单', icon: 'none' });
      return;
    }

    wx.showLoading({ title: '批量上传中...', mask: true });
    let chain = Promise.resolve([]);
    this.data.batchItems.forEach(batchItem => {
      chain = chain.then(items => {
        return this.uploadImages(batchItem.submitData.images).then(uploadedUrls => {
          items.push(Object.assign({}, batchItem.submitData, { images: uploadedUrls }));
          return items;
        });
      });
    });

    chain.then(items => {
      wx.showLoading({ title: '批量发布中', mask: true });
      return request({
        url: '/v1/phone-items/batch',
        method: 'POST',
        data: { items }
      });
    }).then(() => {
      wx.hideLoading();
      this.setData({ showSuccessModal: true, batchItems: [] });
    }).catch(err => {
      wx.hideLoading();
      wx.showToast({ title: err.message || '批量发布失败', icon: 'none' });
    });
  },

  /** 提交表单 */
  onSubmit() {
    if (!this.data.isEditMode && this.data.batchItems.length > 0) {
      this.onSubmitBatch();
      return;
    }
    const { request } = require('../../utils/request.js');
    const {
      brandText, modelText, conditionText, price, officialPrice, description, images,
      isEditMode, editGoodsId, spuId, conditionLevelRange, conditionIndex,
      categoryId, dynamicFormData, categoryAttributes
    } = this.data;

    if (!categoryId) {
      wx.showToast({ title: '请选择商品类目', icon: 'none' });
      return;
    }

    if (!brandText || !modelText) {
      wx.showToast({ title: '请选择品牌和型号', icon: 'none' });
      return;
    }

    if (!conditionText || !price || !description || !images.length) {
      wx.showToast({ title: '请完整录入全部必填项与实拍照片', icon: 'none' });
      return;
    }

    let priceValue = 0;
    let originalPriceValue = 0;
    let normalizedDescription = '';
    let normalizedImages = [];
    try {
      priceValue = parseRequiredPrice(price, '出售价格');
      originalPriceValue = parseRequiredPrice(officialPrice, '官方指导价');
      assertReasonableUsedPrice(priceValue, originalPriceValue);
      normalizedDescription = normalizeDescription(description);
      normalizedImages = normalizeRequiredImages(images, '实拍照片');
    } catch (err) {
      wx.showToast({ title: err.message || '请检查价格和描述', icon: 'none' });
      return;
    }

    // 动态属性必填校验（区分 SKU 属性和补充属性）
    const skuSpecs = {};
    const dynamicAttributes = {};

    if (categoryAttributes && categoryAttributes.length > 0) {
      for (let i = 0; i < categoryAttributes.length; i++) {
        const attr = categoryAttributes[i];
        const value = dynamicFormData[attr.attrKey];

        if (attr.isRequired && !value) {
          wx.showToast({ title: `请填写${attr.attrName}`, icon: 'none' });
          return;
        }

        if (value) {
          if (attr.isSkuAttr) {
            // SKU 属性单独收集
            skuSpecs[attr.attrKey] = value;
          } else if (!isDuplicateOriginalPriceAttr(attr)) {
            // 补充属性放入 dynamicAttributes
            dynamicAttributes[attr.attrKey] = value;
          }
        }
      }
    }

    wx.showLoading({ title: '上传图片中...', mask: true });

    this.uploadImages(normalizedImages).then(uploadedUrls => {
      const submitData = {
        spuId: spuId,
        categoryId: categoryId,
        brand: normalizeText(brandText),
        model: normalizeText(modelText),
        skuSpecs: Object.keys(skuSpecs).length > 0 ? skuSpecs : null,
        conditionLevel: conditionLevelRange[conditionIndex],
        conditionDesc: conditionText,
        price: priceValue,
        originalPrice: originalPriceValue,
        description: normalizedDescription,
        images: uploadedUrls,
        dynamicAttributes: Object.keys(dynamicAttributes).length > 0 ? dynamicAttributes : null
      };

      if (isEditMode) {
        wx.showLoading({ title: '保存中', mask: true });
        request({
          url: `/v1/phone-items/${editGoodsId}`,
          method: 'PUT',
          data: submitData
        }).then(() => {
          wx.hideLoading();
          wx.showToast({ title: '修改成功', icon: 'success' });
          setTimeout(() => {
            this.resetForm();
            wx.switchTab({ url: '/pages/inventory/inventory' });
          }, 1000);
        }).catch(err => {
          wx.hideLoading();
          wx.showToast({ title: err.message || '修改失败', icon: 'none' });
        });
      } else {
        wx.showLoading({ title: '发布中', mask: true });
        request({
          url: '/v1/phone-items',
          method: 'POST',
          data: submitData
        }).then(() => {
          wx.hideLoading();
          this.setData({ showSuccessModal: true });
        }).catch(err => {
          wx.hideLoading();
          wx.showToast({ title: err.message || '发布失败', icon: 'none' });
        });
      }
    }).catch(err => {
      wx.hideLoading();
      wx.showToast({ title: err.message || '图片上传失败', icon: 'none' });
    });
  },

  onModalContinue() {
    this.resetForm();
    wx.showToast({ title: '表单已重置', icon: 'success' });
  },

  onModalReturn() {
    this.setData({ showSuccessModal: false });
    const app = getApp();
    if (!app.globalData) app.globalData = {};
    app.globalData.inventoryStatus = 4;
    wx.switchTab({ url: '/pages/inventory/inventory' });
  },

  resetForm() {
    this.setData({
      isEditMode: false,
      editGoodsId: null,
      isSpuAuditEditMode: false,
      editSpuAuditId: null,
      editingSpuRejectReason: '',
      activePublishTab: 'goods',
      spuId: null,
      spuSearchStep: false,
      spuSearchKeyword: '',
      spuSearchResults: [],
      selectedSpu: null,
      showCreateSpuPanel: false,
      createSpuAuditResult: null,
      newSpuCategoryIndex: 0,
      newSpuForm: {
        categoryId: null,
        categoryText: '',
        brand: '',
        model: '',
        officialPrice: ''
      },
      newSpuOfficialImages: [],
      categoryId: null,
      categoryText: '',
      categoryIndex: 0,
      categoryAttributes: [],
      skuAttributes: [],
      extraAttributes: [],
      dynamicFormData: {},
      focusField: '',
      brandRange: [],
      brandIndex: 0,
      brandText: '',
      modelRange: [],
      modelIndex: 0,
      modelText: '',
      officialPrice: '',
      officialImages: [],
      conditionText: '',
      conditionIndex: 0,
      price: '',
      description: '',
      images: [],
      batchItems: [],
      showSuccessModal: false
    });
  }
});
