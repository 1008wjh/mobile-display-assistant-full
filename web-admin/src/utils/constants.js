export const STATUS_LABELS = {
  user: {
    1: { text: '正常', type: 'success' },
    0: { text: '已封禁', type: 'danger' }
  },
  merchant: {
    1: { text: '正常', type: 'success' },
    0: { text: '已封禁', type: 'danger' }
  },
  phone: {
    1: { text: '已上架', type: 'success' },
    4: { text: '待审核', type: 'warning' },
    5: { text: '已拒绝', type: 'danger' },
    6: { text: '已下架', type: 'info' }
  },
  phonePending: {
    4: { text: '待审核', type: 'warning' }
  },
  application: {
    1: { text: '待审核', type: 'warning' },
    2: { text: '已通过', type: 'success' },
    3: { text: '已拒绝', type: 'danger' }
  },
  conversation: {
    '-1': { text: '已标记违规', type: 'danger' },
    '0': { text: '正常', type: 'success' }
  },
  notification: {
    0: { text: '未读', type: 'primary' },
    1: { text: '已读', type: 'info' }
  }
}

export function getStatusLabel(category, value) {
  const map = STATUS_LABELS[category]
  if (!map) return { text: value ?? '--', type: 'info' }
  return map[value] || { text: value ?? '--', type: 'info' }
}

export const ACTION_LABELS = {
  login: '登录',
  login_failed: '登录失败',
  approve_phone: '审核通过',
  reject_phone: '审核拒绝',
  force_offline_phone: '强制下架',
  delist_product: '商品下架',
  approve_merchant_application: '入驻通过',
  reject_merchant_application: '入驻拒绝',
  warn_user: '警告用户',
  ban_user: '封禁用户',
  unban: '解封',
  warn_merchant: '警告商家',
  ban_merchant: '封禁商家',
  flag_conversation: '标记违规',
  create_admin: '创建管理员',
  update_admin: '更新管理员',
  toggle_admin_status: '启用/禁用管理员',
  reset_admin_password: '重置密码'
}

export const TARGET_TYPE_LABELS = {
  user: '用户',
  merchant: '商家',
  merchant_phone: '商品',
  merchant_application: '入驻申请',
  conversation: '会话',
  admin: '管理员'
}

export const PUNISHMENT_LABELS = {
  1: '警告',
  2: '封禁'
}
