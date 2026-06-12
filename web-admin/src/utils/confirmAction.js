import { ElMessageBox } from 'element-plus'

export const CONFIRM_TEXT = {
  warn: { title: '警告', message: '确认执行警告操作？' },
  ban: { title: '封禁', message: '确认执行封禁操作？此操作不可逆！' },
  unban: { title: '解封', message: '确认解封该账号？' },
  approve: { title: '审核通过', message: '确认通过？' },
  reject: { title: '审核拒绝', message: '确认拒绝？' },
  delist: { title: '强制下架', message: '确认强制下架该商品？此操作不可逆！' },
  flagViolation: { title: '标记违规', message: '确认标记为违规？' }
}

export function confirmAction(type, customMessage) {
  const cfg = CONFIRM_TEXT[type] || { title: '确认', message: '确认执行此操作？' }
  return ElMessageBox.confirm(customMessage || cfg.message, cfg.title, { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' })
}
