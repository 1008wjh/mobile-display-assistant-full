const { request } = require('../../utils/request.js')

Page({
  data: {
    posterPath: '',
    shopInfo: null
  },

  onLoad() {
    this.fetchShopAndDraw()
  },

  onShareAppMessage() {
    const info = this.data.shopInfo || {}
    return {
      title: info.shopName || '太和二手手机',
      path: '/pages/home/home',
      imageUrl: this.data.posterPath || ''
    }
  },

  fetchShopAndDraw() {
    request({ url: '/v1/merchant/shop-info', method: 'GET' })
      .then(data => {
        this.setData({ shopInfo: data })
        this.drawPoster(data)
      })
      .catch(() => {
        wx.showToast({ title: '加载店铺信息失败', icon: 'none' })
      })
  },

  drawPoster(shop) {
    const query = wx.createSelectorQuery()
    query.select('#posterCanvas')
      .fields({ node: true, size: true })
      .exec((res) => {
        if (!res || !res[0] || !res[0].node) {
          wx.showToast({ title: '海报生成失败', icon: 'none' })
          return
        }

        const canvas = res[0].node
        const ctx = canvas.getContext('2d')
        const dpr = wx.getWindowInfo().pixelRatio
        const W = 600
        const H = 1068

        canvas.width = W * dpr
        canvas.height = H * dpr
        ctx.scale(dpr, dpr)

        this.renderPoster(ctx, canvas, W, H, shop).catch(() => {
          wx.showToast({ title: '海报生成失败', icon: 'none' })
        })
      })
  },

  async renderPoster(ctx, canvas, W, H, shop) {
    const shopName = shop.shopName || '店铺名称未设置'
    const logo = shop.logo || ''
    const address = shop.address || '店铺地址未设置'
    const phone = shop.phone || '联系电话未设置'
    const openTime = shop.openTime || ''
    const closeTime = shop.closeTime || ''
    const businessTime = openTime && closeTime ? `${openTime} - ${closeTime}` : (openTime || closeTime || '营业时间未设置')
    const logoImage = await this.loadCanvasImage(canvas, logo)

    this.drawPosterBackground(ctx, W, H)
    this.drawPosterHeader(ctx, W, shopName, logoImage)
    this.drawProductStage(ctx, W)
    this.drawInfoCard(ctx, W, phone, businessTime, address)
    this.drawServiceBar(ctx, W, H)

    // 导出图片
    setTimeout(() => {
      wx.canvasToTempFilePath({
        canvas: canvas,
        x: 0,
        y: 0,
        width: 600,
        height: 1068,
        destWidth: 1200,
        destHeight: 2136,
        success: (res) => {
          this.setData({ posterPath: res.tempFilePath })
        },
        fail: () => {
          wx.showToast({ title: '海报生成失败', icon: 'none' })
        }
      })
    }, 300)
  },

  drawPosterBackground(ctx, W, H) {
    const bg = ctx.createLinearGradient(0, 0, 0, H)
    bg.addColorStop(0, '#acd2ff')
    bg.addColorStop(0.34, '#f8fcff')
    bg.addColorStop(0.72, '#eef7ff')
    bg.addColorStop(1, '#f9fdff')
    ctx.fillStyle = bg
    ctx.fillRect(0, 0, W, H)

    ctx.save()
    ctx.globalAlpha = 0.92
    const halo = ctx.createRadialGradient(W / 2, 225, 60, W / 2, 225, 250)
    halo.addColorStop(0, 'rgba(255,255,255,0.86)')
    halo.addColorStop(0.55, 'rgba(255,255,255,0.48)')
    halo.addColorStop(1, 'rgba(255,255,255,0.08)')
    ctx.fillStyle = halo
    ctx.beginPath()
    ctx.arc(W / 2, 236, 244, 0, Math.PI * 2)
    ctx.fill()

    ctx.strokeStyle = 'rgba(255,255,255,0.86)'
    ctx.lineWidth = 4
    ctx.beginPath()
    this.ellipse(ctx, 355, 139, 238, 76, -0.22, 0, Math.PI * 2)
    ctx.stroke()

    ctx.strokeStyle = 'rgba(207,229,255,0.72)'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.arc(W / 2, 248, 205, Math.PI * 0.88, Math.PI * 2.04)
    ctx.stroke()
    ctx.restore()

    const leftGlow = ctx.createRadialGradient(-58, 570, 20, -58, 570, 260)
    leftGlow.addColorStop(0, 'rgba(45,126,244,0.42)')
    leftGlow.addColorStop(1, 'rgba(45,126,244,0)')
    ctx.fillStyle = leftGlow
    ctx.fillRect(0, 320, 220, 410)

    const rightGlow = ctx.createRadialGradient(655, 522, 20, 655, 522, 260)
    rightGlow.addColorStop(0, 'rgba(45,126,244,0.36)')
    rightGlow.addColorStop(1, 'rgba(45,126,244,0)')
    ctx.fillStyle = rightGlow
    ctx.fillRect(380, 300, 220, 420)

    ctx.fillStyle = 'rgba(255,255,255,0.78)'
    this.drawDotGrid(ctx, 34, 24, 7, 5, 15, 6)
    this.drawSparkle(ctx, 147, 149, 14, '#2f74ec')
    this.drawSparkle(ctx, 551, 211, 13, '#2f74ec')
    this.drawSparkle(ctx, 547, 475, 12, '#ffffff')
    this.drawLeaves(ctx, 0, 382)
    this.drawShoppingBag(ctx, 504, 362)
  },

  drawPosterHeader(ctx, W, shopName, logoImage) {
    const logoGradient = ctx.createLinearGradient(238, 60, 362, 178)
    logoGradient.addColorStop(0, '#5b9eff')
    logoGradient.addColorStop(1, '#0754d8')

    ctx.save()
    ctx.shadowColor = 'rgba(29, 93, 197, 0.28)'
    ctx.shadowBlur = 18
    ctx.shadowOffsetY = 8
    ctx.fillStyle = '#ffffff'
    ctx.beginPath()
    ctx.arc(W / 2, 115, 60, 0, Math.PI * 2)
    ctx.fill()
    ctx.shadowBlur = 0

    if (logoImage) {
      ctx.save()
      ctx.beginPath()
      ctx.arc(W / 2, 115, 50, 0, Math.PI * 2)
      ctx.clip()
      this.drawCoverImage(ctx, logoImage, W / 2 - 50, 65, 100, 100)
      ctx.restore()
    } else {
      ctx.fillStyle = logoGradient
      ctx.beginPath()
      ctx.arc(W / 2, 115, 50, 0, Math.PI * 2)
      ctx.fill()
      ctx.fillStyle = '#ffffff'
      ctx.font = 'bold 27px sans-serif'
      ctx.textAlign = 'center'
      ctx.textBaseline = 'middle'
      ctx.fillText('LOGO', W / 2, 115)
    }

    ctx.strokeStyle = '#ffffff'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.arc(W / 2, 115, 51, 0, Math.PI * 2)
    ctx.stroke()
    ctx.restore()

    ctx.fillStyle = '#062d7b'
    ctx.font = '900 56px sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'alphabetic'
    ctx.fillText(this.truncateText(ctx, shopName, 492), W / 2, 262)

    ctx.strokeStyle = '#1763d8'
    ctx.lineWidth = 2
    ctx.beginPath()
    ctx.moveTo(128, 302)
    ctx.lineTo(168, 302)
    ctx.moveTo(432, 302)
    ctx.lineTo(472, 302)
    ctx.stroke()

    ctx.fillStyle = '#1157c4'
    ctx.font = 'bold 24px sans-serif'
    ctx.fillText('品质好物  ·  贴心服务', W / 2, 310)
  },

  drawProductStage(ctx, W) {
    const stageGradient = ctx.createLinearGradient(65, 458, 535, 526)
    stageGradient.addColorStop(0, '#d6eaff')
    stageGradient.addColorStop(0.56, '#ffffff')
    stageGradient.addColorStop(1, '#b9d6ff')
    ctx.fillStyle = stageGradient
    ctx.beginPath()
    this.ellipse(ctx, W / 2, 510, 248, 45, 0, 0, Math.PI * 2)
    ctx.fill()

    ctx.fillStyle = 'rgba(41,108,218,0.14)'
    ctx.beginPath()
    this.ellipse(ctx, W / 2, 523, 222, 16, 0, 0, Math.PI * 2)
    ctx.fill()

    this.drawEarbuds(ctx, 105, 426)
    this.drawPhoneDevice(ctx, 178, 338)
    this.drawLaptop(ctx, 278, 350)
    this.drawWatch(ctx, 455, 402)
  },

  drawInfoCard(ctx, W, phone, time, address) {
    const x = 43
    const y = 526
    const w = W - 86
    const h = 362

    ctx.save()
    ctx.shadowColor = 'rgba(35, 100, 198, 0.15)'
    ctx.shadowBlur = 24
    ctx.shadowOffsetY = 12
    ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
    this.roundRect(ctx, x, y, w, h, 24)
    ctx.fill()
    ctx.restore()

    this.drawInfoRow(ctx, {
      x,
      y: y + 55,
      icon: 'phone',
      label: '联系电话:',
      value: phone,
      accent: '#0d58c8',
      faint: 'phone'
    })

    this.drawDivider(ctx, x + 32, y + 120, w - 64)

    this.drawInfoRow(ctx, {
      x,
      y: y + 165,
      icon: 'clock',
      label: '营业时间:',
      value: time,
      accent: '#0d58c8',
      faint: 'clock'
    })

    this.drawDivider(ctx, x + 32, y + 230, w - 64)

    this.drawInfoRow(ctx, {
      x,
      y: y + 276,
      icon: 'pin',
      label: '店铺地址:',
      value: address,
      accent: '#0d58c8',
      faint: 'building'
    })
  },

  drawServiceBar(ctx, W, H) {
    const footer = ctx.createLinearGradient(0, H - 95, W, H)
    footer.addColorStop(0, '#1d70f2')
    footer.addColorStop(1, '#3e8dff')
    ctx.fillStyle = footer
    ctx.beginPath()
    ctx.moveTo(0, H - 77)
    ctx.quadraticCurveTo(W / 2, H - 31, W, H - 77)
    ctx.lineTo(W, H)
    ctx.lineTo(0, H)
    ctx.closePath()
    ctx.fill()

    const features = [
      { icon: 'shield', title: '正品保障', desc: '官方授权' },
      { icon: 'service', title: '贴心服务', desc: '专业售后' },
      { icon: 'truck', title: '快速发货', desc: '极速配送' },
      { icon: 'badge', title: '品质优选', desc: '精挑细选' }
    ]

    features.forEach((item, index) => {
      const cx = 79 + index * 147
      if (index > 0) {
        ctx.strokeStyle = 'rgba(36, 99, 194, 0.18)'
        ctx.lineWidth = 1
        ctx.beginPath()
        ctx.moveTo(cx - 73, 920)
        ctx.lineTo(cx - 73, 1001)
        ctx.stroke()
      }
      this.drawFeature(ctx, cx, 936, item)
    })

    ctx.fillStyle = '#ffffff'
    ctx.font = '24px serif'
    ctx.textAlign = 'center'
    this.drawSparkle(ctx, 139, 1031, 9, '#ffffff')
    this.drawSparkle(ctx, 460, 1031, 9, '#ffffff')
    ctx.fillText('科技生活 · 由此启航', W / 2, 1041)
  },

  drawInfoRow(ctx, row) {
    const iconX = row.x + 64
    const labelX = row.x + 123
    const iconY = row.y + 11

    ctx.save()
    ctx.shadowColor = 'rgba(13, 88, 200, 0.22)'
    ctx.shadowBlur = 8
    ctx.shadowOffsetY = 4
    const iconGradient = ctx.createLinearGradient(iconX - 26, iconY - 26, iconX + 26, iconY + 26)
    iconGradient.addColorStop(0, '#58a2ff')
    iconGradient.addColorStop(1, '#0854d6')
    ctx.fillStyle = iconGradient
    ctx.beginPath()
    ctx.arc(iconX, iconY, 26, 0, Math.PI * 2)
    ctx.fill()
    ctx.restore()

    this.drawMiniIcon(ctx, row.icon, iconX, iconY, 1, '#ffffff')

    ctx.fillStyle = '#111111'
    ctx.font = 'bold 25px sans-serif'
    ctx.textAlign = 'left'
    ctx.fillText(row.label, labelX, row.y)

    ctx.fillStyle = row.accent
    ctx.font = 'bold 28px sans-serif'
    const valueLines = this.wrapText(ctx, row.value, 260, row.faint === 'building' ? 2 : 1)
    valueLines.forEach((line, index) => {
      ctx.fillText(line, labelX, row.y + 42 + index * 33)
    })

    ctx.save()
    ctx.globalAlpha = 0.22
    if (row.faint === 'building') {
      this.drawBuildingIcon(ctx, row.x + 395, row.y + 10, 1.05, '#2d7df1')
    } else {
      this.drawMiniIcon(ctx, row.faint, row.x + 425, row.y + 26, 1.75, '#2d7df1')
    }
    ctx.restore()
  },

  drawDivider(ctx, x, y, w) {
    ctx.strokeStyle = '#e4edf8'
    ctx.lineWidth = 1
    ctx.beginPath()
    ctx.moveTo(x, y)
    ctx.lineTo(x + w, y)
    ctx.stroke()
  },

  drawMiniIcon(ctx, type, x, y, scale, color) {
    ctx.save()
    ctx.translate(x, y)
    ctx.scale(scale, scale)
    ctx.strokeStyle = color
    ctx.fillStyle = color
    ctx.lineWidth = 4
    ctx.lineCap = 'round'
    ctx.lineJoin = 'round'

    if (type === 'phone') {
      ctx.beginPath()
      ctx.arc(-4, -5, 8, Math.PI * 0.74, Math.PI * 1.47)
      ctx.lineTo(-12, 7)
      ctx.quadraticCurveTo(-5, 16, 7, 13)
      ctx.lineTo(14, 4)
      ctx.stroke()
    } else if (type === 'clock') {
      ctx.beginPath()
      ctx.arc(0, 0, 13, 0, Math.PI * 2)
      ctx.stroke()
      ctx.beginPath()
      ctx.moveTo(0, -7)
      ctx.lineTo(0, 2)
      ctx.lineTo(8, 7)
      ctx.stroke()
    } else if (type === 'pin') {
      ctx.beginPath()
      ctx.moveTo(0, 16)
      ctx.bezierCurveTo(-14, 0, -13, -16, 0, -16)
      ctx.bezierCurveTo(13, -16, 14, 0, 0, 16)
      ctx.fill()
      ctx.fillStyle = '#ffffff'
      ctx.beginPath()
      ctx.arc(0, -4, 5, 0, Math.PI * 2)
      ctx.fill()
    }
    ctx.restore()
  },

  drawFeature(ctx, cx, y, item) {
    ctx.save()
    ctx.strokeStyle = '#1b61d0'
    ctx.fillStyle = '#1b61d0'
    ctx.lineWidth = 3
    ctx.lineCap = 'round'
    ctx.lineJoin = 'round'
    ctx.translate(cx, y)

    if (item.icon === 'shield') {
      ctx.beginPath()
      ctx.moveTo(0, -23)
      ctx.lineTo(20, -14)
      ctx.lineTo(17, 11)
      ctx.quadraticCurveTo(9, 24, 0, 29)
      ctx.quadraticCurveTo(-9, 24, -17, 11)
      ctx.lineTo(-20, -14)
      ctx.closePath()
      ctx.stroke()
      ctx.beginPath()
      ctx.moveTo(-8, 2)
      ctx.lineTo(-1, 10)
      ctx.lineTo(11, -7)
      ctx.stroke()
    } else if (item.icon === 'service') {
      ctx.beginPath()
      ctx.arc(0, 2, 22, Math.PI, Math.PI * 2)
      ctx.stroke()
      ctx.beginPath()
      ctx.moveTo(-22, 2)
      ctx.lineTo(-22, 15)
      ctx.moveTo(22, 2)
      ctx.lineTo(22, 15)
      ctx.stroke()
      ctx.strokeRect(-28, 7, 10, 18)
      ctx.strokeRect(18, 7, 10, 18)
      ctx.beginPath()
      ctx.moveTo(9, 24)
      ctx.lineTo(20, 24)
      ctx.stroke()
    } else if (item.icon === 'truck') {
      ctx.strokeRect(-28, -3, 35, 21)
      ctx.beginPath()
      ctx.moveTo(7, 3)
      ctx.lineTo(22, 3)
      ctx.lineTo(30, 13)
      ctx.lineTo(30, 18)
      ctx.lineTo(7, 18)
      ctx.stroke()
      ctx.beginPath()
      ctx.arc(-17, 22, 5, 0, Math.PI * 2)
      ctx.arc(20, 22, 5, 0, Math.PI * 2)
      ctx.stroke()
      ctx.beginPath()
      ctx.moveTo(-34, 2)
      ctx.lineTo(-48, 2)
      ctx.moveTo(-34, 10)
      ctx.lineTo(-44, 10)
      ctx.stroke()
    } else {
      ctx.beginPath()
      for (let i = 0; i < 16; i++) {
        const r = i % 2 === 0 ? 25 : 20
        const a = -Math.PI / 2 + i * Math.PI / 8
        const px = Math.cos(a) * r
        const py = Math.sin(a) * r
        if (i === 0) ctx.moveTo(px, py)
        else ctx.lineTo(px, py)
      }
      ctx.closePath()
      ctx.stroke()
      ctx.beginPath()
      ctx.arc(0, 0, 10, 0, Math.PI * 2)
      ctx.stroke()
      ctx.beginPath()
      ctx.moveTo(-5, -1)
      ctx.lineTo(-1, 5)
      ctx.lineTo(7, -6)
      ctx.stroke()
    }
    ctx.restore()

    ctx.fillStyle = '#0b3f9c'
    ctx.font = 'bold 18px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText(item.title, cx, y + 63)
    ctx.fillStyle = '#5f6f8d'
    ctx.font = '16px sans-serif'
    ctx.fillText(item.desc, cx, y + 90)
  },

  drawPhoneDevice(ctx, x, y) {
    ctx.save()
    ctx.shadowColor = 'rgba(20, 58, 116, 0.22)'
    ctx.shadowBlur = 12
    ctx.shadowOffsetY = 6
    const body = ctx.createLinearGradient(x, y, x + 66, y + 130)
    body.addColorStop(0, '#e9f5ff')
    body.addColorStop(1, '#8cc6ff')
    ctx.fillStyle = body
    this.roundRect(ctx, x, y, 66, 128, 12)
    ctx.fill()
    ctx.fillStyle = '#171f33'
    ctx.beginPath()
    ctx.arc(x + 15, y + 18, 6, 0, Math.PI * 2)
    ctx.arc(x + 32, y + 18, 6, 0, Math.PI * 2)
    ctx.arc(x + 15, y + 36, 6, 0, Math.PI * 2)
    ctx.fill()

    const screen = ctx.createLinearGradient(x + 48, y + 10, x + 106, y + 120)
    screen.addColorStop(0, '#f8fdff')
    screen.addColorStop(0.45, '#9bd3ff')
    screen.addColorStop(1, '#2a76d9')
    ctx.fillStyle = '#111827'
    this.roundRect(ctx, x + 43, y + 7, 68, 132, 12)
    ctx.fill()
    ctx.fillStyle = screen
    this.roundRect(ctx, x + 47, y + 11, 60, 124, 9)
    ctx.fill()
    ctx.fillStyle = '#111827'
    this.roundRect(ctx, x + 70, y + 14, 24, 7, 4)
    ctx.fill()
    ctx.restore()
  },

  drawLaptop(ctx, x, y) {
    ctx.save()
    ctx.shadowColor = 'rgba(8, 35, 91, 0.25)'
    ctx.shadowBlur = 14
    ctx.shadowOffsetY = 8
    ctx.fillStyle = '#171b24'
    this.roundRect(ctx, x, y, 178, 116, 8)
    ctx.fill()
    const screen = ctx.createLinearGradient(x + 16, y + 20, x + 165, y + 86)
    screen.addColorStop(0, '#051023')
    screen.addColorStop(0.38, '#0b2558')
    screen.addColorStop(0.62, '#5fb1ff')
    screen.addColorStop(1, '#0c1b35')
    ctx.fillStyle = screen
    this.roundRect(ctx, x + 8, y + 8, 162, 94, 4)
    ctx.fill()
    ctx.strokeStyle = 'rgba(180,226,255,0.75)'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.moveTo(x + 45, y + 72)
    ctx.bezierCurveTo(x + 78, y + 35, x + 102, y + 114, x + 151, y + 38)
    ctx.stroke()

    const base = ctx.createLinearGradient(x - 24, y + 111, x + 202, y + 148)
    base.addColorStop(0, '#d9e3ef')
    base.addColorStop(0.58, '#f8fbff')
    base.addColorStop(1, '#8fa7c4')
    ctx.fillStyle = base
    ctx.beginPath()
    ctx.moveTo(x - 18, y + 116)
    ctx.lineTo(x + 194, y + 116)
    ctx.lineTo(x + 220, y + 146)
    ctx.lineTo(x - 40, y + 146)
    ctx.closePath()
    ctx.fill()
    ctx.restore()
  },

  drawWatch(ctx, x, y) {
    ctx.save()
    ctx.fillStyle = '#20242c'
    this.roundRect(ctx, x + 14, y - 28, 23, 102, 10)
    ctx.fill()
    ctx.fillStyle = '#171b21'
    this.roundRect(ctx, x, y, 58, 76, 20)
    ctx.fill()
    const face = ctx.createLinearGradient(x + 8, y + 8, x + 50, y + 65)
    face.addColorStop(0, '#0a1932')
    face.addColorStop(1, '#02050a')
    ctx.fillStyle = face
    this.roundRect(ctx, x + 7, y + 7, 44, 62, 16)
    ctx.fill()
    ctx.fillStyle = '#60b6ff'
    ctx.font = 'bold 23px sans-serif'
    ctx.textAlign = 'center'
    ctx.fillText('10', x + 29, y + 33)
    ctx.fillText('09', x + 29, y + 55)
    ctx.restore()
  },

  drawEarbuds(ctx, x, y) {
    ctx.save()
    ctx.shadowColor = 'rgba(43, 82, 130, 0.18)'
    ctx.shadowBlur = 8
    ctx.shadowOffsetY = 5
    ctx.fillStyle = '#ffffff'
    this.roundRect(ctx, x, y + 36, 62, 42, 10)
    ctx.fill()
    ctx.beginPath()
    ctx.arc(x + 19, y + 20, 13, 0, Math.PI * 2)
    ctx.arc(x + 48, y + 17, 13, 0, Math.PI * 2)
    ctx.fill()
    ctx.strokeStyle = '#d6e5f8'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.moveTo(x + 18, y + 31)
    ctx.lineTo(x + 25, y + 43)
    ctx.moveTo(x + 49, y + 29)
    ctx.lineTo(x + 43, y + 43)
    ctx.stroke()
    ctx.fillStyle = '#111827'
    ctx.beginPath()
    ctx.arc(x + 14, y + 18, 2, 0, Math.PI * 2)
    ctx.arc(x + 43, y + 15, 2, 0, Math.PI * 2)
    ctx.fill()
    ctx.restore()
  },

  drawShoppingBag(ctx, x, y) {
    ctx.save()
    ctx.fillStyle = '#2e7df5'
    this.roundRect(ctx, x, y + 30, 72, 98, 8)
    ctx.fill()
    ctx.strokeStyle = 'rgba(255,255,255,0.88)'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.arc(x + 36, y + 36, 22, Math.PI, Math.PI * 2)
    ctx.stroke()
    ctx.restore()
  },

  drawLeaves(ctx, x, y) {
    ctx.save()
    ctx.strokeStyle = 'rgba(53, 122, 222, 0.62)'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.moveTo(x + 16, y + 120)
    ctx.bezierCurveTo(x + 34, y + 82, x + 37, y + 39, x + 62, y)
    ctx.stroke()
    const leaves = [
      [31, 96, -0.78], [51, 78, 0.46], [47, 52, -0.68],
      [76, 41, 0.46], [61, 19, -0.56]
    ]
    leaves.forEach(([lx, ly, r]) => {
      ctx.save()
      ctx.translate(x + lx, y + ly)
      ctx.rotate(r)
      const leaf = ctx.createLinearGradient(-10, 0, 23, 0)
      leaf.addColorStop(0, 'rgba(47,117,224,0.38)')
      leaf.addColorStop(1, 'rgba(136,190,255,0.64)')
      ctx.fillStyle = leaf
      ctx.beginPath()
      this.ellipse(ctx, 0, 0, 26, 10, 0, 0, Math.PI * 2)
      ctx.fill()
      ctx.restore()
    })
    ctx.restore()
  },

  drawBuildingIcon(ctx, x, y, scale, color) {
    ctx.save()
    ctx.translate(x, y)
    ctx.scale(scale, scale)
    ctx.strokeStyle = color
    ctx.lineWidth = 5
    ctx.lineJoin = 'round'
    ctx.strokeRect(-34, -30, 55, 74)
    ctx.beginPath()
    ctx.moveTo(-34, -30)
    ctx.lineTo(-7, -44)
    ctx.lineTo(21, -30)
    ctx.moveTo(-58, 44)
    ctx.lineTo(58, 44)
    ctx.moveTo(-58, 44)
    ctx.lineTo(-58, 17)
    ctx.lineTo(-34, 8)
    ctx.moveTo(-20, -10)
    ctx.lineTo(-20, 0)
    ctx.moveTo(2, -10)
    ctx.lineTo(2, 0)
    ctx.moveTo(-20, 18)
    ctx.lineTo(-20, 29)
    ctx.moveTo(2, 18)
    ctx.lineTo(2, 29)
    ctx.stroke()
    ctx.beginPath()
    ctx.arc(47, 17, 19, 0, Math.PI * 2)
    ctx.stroke()
    ctx.restore()
  },

  drawDotGrid(ctx, x, y, cols, rows, gap, radius) {
    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < cols; c++) {
        ctx.globalAlpha = Math.max(0.18, 1 - c * 0.09 - r * 0.05)
        ctx.beginPath()
        ctx.arc(x + c * gap, y + r * gap, radius / 2, 0, Math.PI * 2)
        ctx.fill()
      }
    }
    ctx.globalAlpha = 1
  },

  drawSparkle(ctx, x, y, r, color) {
    ctx.save()
    ctx.fillStyle = color
    ctx.beginPath()
    ctx.moveTo(x, y - r)
    ctx.quadraticCurveTo(x + r * 0.28, y - r * 0.28, x + r, y)
    ctx.quadraticCurveTo(x + r * 0.28, y + r * 0.28, x, y + r)
    ctx.quadraticCurveTo(x - r * 0.28, y + r * 0.28, x - r, y)
    ctx.quadraticCurveTo(x - r * 0.28, y - r * 0.28, x, y - r)
    ctx.fill()
    ctx.restore()
  },

  loadCanvasImage(canvas, src) {
    return new Promise(resolve => {
      if (!src) {
        resolve(null)
        return
      }

      wx.getImageInfo({
        src,
        success: (res) => {
          const image = canvas.createImage()
          image.onload = () => resolve(image)
          image.onerror = () => resolve(null)
          image.src = res.path
        },
        fail: () => resolve(null)
      })
    })
  },

  drawCoverImage(ctx, image, x, y, w, h) {
    const imageW = image.width || w
    const imageH = image.height || h
    const imageRatio = imageW / imageH
    const targetRatio = w / h
    let sx = 0
    let sy = 0
    let sw = imageW
    let sh = imageH

    if (imageRatio > targetRatio) {
      sw = imageH * targetRatio
      sx = (imageW - sw) / 2
    } else {
      sh = imageW / targetRatio
      sy = (imageH - sh) / 2
    }

    ctx.drawImage(image, sx, sy, sw, sh, x, y, w, h)
  },

  ellipse(ctx, x, y, radiusX, radiusY, rotation, startAngle, endAngle) {
    if (ctx.ellipse) {
      ctx.ellipse(x, y, radiusX, radiusY, rotation, startAngle, endAngle)
      return
    }

    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(rotation)
    ctx.scale(radiusX, radiusY)
    ctx.arc(0, 0, 1, startAngle, endAngle)
    ctx.restore()
  },

  roundRect(ctx, x, y, w, h, r) {
    ctx.beginPath()
    ctx.moveTo(x + r, y)
    ctx.lineTo(x + w - r, y)
    ctx.quadraticCurveTo(x + w, y, x + w, y + r)
    ctx.lineTo(x + w, y + h - r)
    ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h)
    ctx.lineTo(x + r, y + h)
    ctx.quadraticCurveTo(x, y + h, x, y + h - r)
    ctx.lineTo(x, y + r)
    ctx.quadraticCurveTo(x, y, x + r, y)
    ctx.closePath()
  },

  truncateText(ctx, text, maxWidth) {
    if (!text) return ''
    if (ctx.measureText(text).width <= maxWidth) return text
    let t = text
    while (t.length > 1 && ctx.measureText(t + '...').width > maxWidth) {
      t = t.slice(0, -1)
    }
    return t + '...'
  },

  wrapText(ctx, text, maxWidth, maxLines) {
    if (!text) return ['']
    const chars = String(text).split('')
    const lines = []
    let line = ''

    chars.forEach(char => {
      const next = line + char
      if (ctx.measureText(next).width > maxWidth && line) {
        lines.push(line)
        line = char
      } else {
        line = next
      }
    })
    if (line) lines.push(line)

    if (lines.length <= maxLines) return lines
    const result = lines.slice(0, maxLines)
    result[maxLines - 1] = this.truncateText(ctx, result[maxLines - 1] + lines.slice(maxLines).join(''), maxWidth)
    return result
  },

  onSaveToAlbum() {
    if (!this.data.posterPath) return
    wx.saveImageToPhotosAlbum({
      filePath: this.data.posterPath,
      success: () => wx.showToast({ title: '已保存到相册', icon: 'success' }),
      fail: (err) => {
        if (err.errMsg.indexOf('auth deny') !== -1 || err.errMsg.indexOf('authorize') !== -1) {
          wx.showModal({
            title: '提示',
            content: '需要您授权保存图片到相册',
            success: (res) => {
              if (res.confirm) wx.openSetting()
            }
          })
        } else {
          wx.showToast({ title: '保存失败', icon: 'none' })
        }
      }
    })
  },

  onSharePoster() {
    const posterPath = this.data.posterPath
    if (!posterPath) {
      wx.showToast({ title: '海报生成中，请稍后', icon: 'none' })
      return
    }

    if (typeof wx.showShareImageMenu === 'function') {
      wx.showShareImageMenu({
        path: posterPath,
        fail: (err) => {
          const errMsg = err.errMsg || ''
          if (errMsg.indexOf('cancel') !== -1) return
          wx.showToast({ title: '当前环境不支持直接分享图片，请先保存到相册', icon: 'none' })
        }
      })
      return
    }

    wx.showToast({ title: '当前微信版本不支持直接分享图片，请先保存到相册', icon: 'none' })
  }
})
