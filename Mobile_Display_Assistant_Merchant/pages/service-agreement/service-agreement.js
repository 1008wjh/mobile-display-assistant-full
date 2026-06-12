function getNavMetrics() {
  const sysInfo = wx.getSystemInfoSync()
  let menuButtonInfo = wx.getMenuButtonBoundingClientRect()
  const statusBarHeight = sysInfo.statusBarHeight || 0

  if (!menuButtonInfo || !menuButtonInfo.top) {
    menuButtonInfo = {
      top: statusBarHeight + 4,
      bottom: statusBarHeight + 36,
      height: 32
    }
  }

  const navGap = menuButtonInfo.top - statusBarHeight
  return {
    navBarHeight: menuButtonInfo.bottom + navGap,
    navPaddingTop: menuButtonInfo.top
  }
}

Page({
  data: {
    navBarHeight: 0,
    navPaddingTop: 0,
    updatedAt: '2026年6月7日',
    effectiveAt: '2026年6月7日',
    sections: [
      {
        title: '一、协议范围',
        paragraphs: [
          '欢迎使用机览无余商家端。商家端为入驻商家提供货源发布、库存管理、店铺资料维护、客户咨询和交易撮合辅助服务。',
          '您登录或使用商家端功能，即表示您已阅读并同意本协议。若您不同意本协议，请停止使用商家端。'
        ]
      },
      {
        title: '二、商家账号',
        paragraphs: [
          '商家应保证登录账号、手机号、店铺资料、联系方式和经营信息真实、合法、有效。',
          '账号仅限认证商家或授权人员使用。因账号共享、验证码泄露或设备管理不当造成的损失，由商家自行承担。'
        ]
      },
      {
        title: '三、平台服务',
        paragraphs: ['商家端主要提供以下服务：'],
        items: [
          '发布、编辑、上架、下架和管理二手电子产品货源。',
          '维护店铺资料、联系方式、商品图片和展示信息。',
          '接收并处理用户咨询、会话消息和未读提醒。',
          '查看经营概览、库存状态和相关业务数据。'
        ]
      },
      {
        title: '四、发布规范',
        paragraphs: ['商家发布内容应真实、准确、完整，不得从事以下行为：'],
        items: [
          '发布虚假价格、虚假库存、虚假成色或与实物不符的信息。',
          '使用侵权图片、盗用他人店铺资料或冒用品牌授权。',
          '诱导用户进行欺诈交易、恶意加价、虚假售后承诺或其他违规行为。',
          '上传违法、侵权、低俗、恶意营销或干扰平台秩序的内容。'
        ]
      },
      {
        title: '五、审核与处理',
        paragraphs: [
          '平台有权根据法律法规和平台规则对商家发布内容进行审核、排序、下架或限制展示。',
          '如商家存在严重违规、投诉集中、欺诈风险或安全风险，平台有权限制账号功能、暂停服务或终止合作。'
        ]
      },
      {
        title: '六、交易与责任',
        paragraphs: [
          '商家应对商品来源、质量、成色、价格、配件、保修和售后承诺负责。',
          '平台提供信息撮合和沟通工具，不直接成为买卖交易一方。商家与用户之间的交易争议，应由双方依法协商解决。'
        ]
      },
      {
        title: '七、协议更新',
        paragraphs: [
          '我们可能根据业务变化、法律法规或监管要求更新本协议。更新后的协议将在平台内展示。',
          '若您在协议更新后继续使用商家端，视为您已接受更新后的协议。'
        ]
      },
      {
        title: '八、联系我们',
        paragraphs: [
          '如您对本协议有疑问、投诉或建议，可通过商家端“帮助中心”或平台客服联系我们。'
        ]
      }
    ]
  },

  onLoad() {
    this.setData(getNavMetrics())
  },

  goBack() {
    const pages = getCurrentPages()
    if (pages.length > 1) {
      wx.navigateBack()
      return
    }
    wx.reLaunch({ url: '/pages/login/login' })
  }
})
