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
        title: '一、我们收集的信息',
        paragraphs: ['为向商家提供登录、货源管理、店铺维护、咨询处理和消息提醒服务，我们会在必要范围内收集以下信息：'],
        items: [
          '账号信息：手机号、微信登录凭证、头像、昵称、账号角色和账号状态。',
          '商家资料：店铺名称、联系方式、店铺介绍、认证状态和默认联系信息。',
          '货源信息：商品图片、价格、成色、库存、描述、上下架状态和发布记录。',
          '沟通信息：您与用户之间的咨询消息、会话状态、未读数量和处理记录。',
          '设备与日志信息：设备型号、系统版本、网络状态、访问时间、操作记录和异常日志。'
        ]
      },
      {
        title: '二、我们如何使用信息',
        paragraphs: ['我们会将收集的信息用于以下目的：'],
        items: [
          '完成商家登录、身份识别、账号安全校验和角色判断。',
          '展示和管理店铺、货源、库存、客户咨询及业务数据。',
          '审核发布内容，识别虚假货源、欺诈风险、违规图片和异常操作。',
          '提供消息提醒、会话同步、客服处理和售后协助。',
          '排查系统故障，提升服务稳定性、性能和商家端使用体验。'
        ]
      },
      {
        title: '三、授权信息',
        paragraphs: [
          '当您选择微信登录、选择头像、填写昵称或使用图片上传时，系统可能请求相应授权。您可以选择同意或拒绝。',
          '拒绝授权可能导致登录、资料展示、图片上传、货源发布或消息处理等功能无法正常使用。'
        ]
      },
      {
        title: '四、信息存储与保护',
        paragraphs: [
          '商家信息主要存储在中华人民共和国境内。我们会根据业务需要和法律法规要求保存信息，超出必要期限后将删除或匿名化处理。',
          '我们采用访问控制、权限隔离、传输加密、日志审计等措施保护信息安全，并限制工作人员访问商家信息的范围。'
        ]
      },
      {
        title: '五、共享与委托处理',
        paragraphs: ['我们不会出售商家信息。仅在以下必要场景中共享或委托处理信息：'],
        items: [
          '短信服务商用于发送验证码。',
          '云存储服务商用于保存商家主动上传的头像、店铺图片和商品图片。',
          '即时通信或消息服务用于提供会话、未读消息和消息通知能力。',
          '依法配合司法机关、行政机关或监管机构的合法要求。',
          '在获得您明确同意后进行的其他共享。'
        ]
      },
      {
        title: '六、您的权利',
        paragraphs: ['您可以通过商家端功能或联系我们行使以下权利：'],
        items: [
          '查看和更正头像、昵称、手机号、店铺资料、默认联系方式等信息。',
          '编辑、下架或删除您发布的货源信息。',
          '申请删除账号相关数据或注销商家账号。',
          '撤回部分授权或清理本地缓存。撤回后相关功能可能无法继续使用。'
        ]
      },
      {
        title: '七、政策更新',
        paragraphs: [
          '我们可能根据法律法规、业务功能或数据处理方式变化更新本政策。更新后的政策将在商家端展示。',
          '若涉及重要变更，我们会通过弹窗、公告或其他显著方式提示您。'
        ]
      },
      {
        title: '八、联系我们',
        paragraphs: [
          '如您对本政策或信息保护有任何疑问、投诉或请求，可通过商家端“帮助中心”或平台客服联系我们。'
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
