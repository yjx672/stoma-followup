export function fmtDate(v) {
  if (!v) return '—'
  const s = String(v).replace('T', ' ')
  return s.length >= 10 ? s.slice(0, 10) : s
}

export function fmtDateTime(v) {
  if (!v) return '—'
  const s = String(v).replace('T', ' ')
  return s.length >= 16 ? s.slice(0, 16) : s
}

export function planStatusLabel(v) {
  return {
    PENDING: '待随访',
    COMPLETED: '已完成',
    OVERDUE_UNVISITED: '已逾期',
    ADJUST_PENDING_APPROVAL: '调整审批中',
    CANCELLED: '已取消'
  }[v] || v || '—'
}

export function riskLabel(v) {
  return { GOOD: '良好', NORMAL: '一般', ATTENTION: '需关注', HIGH: '高风险提示' }[v] || '—'
}

export function riskClass(v) {
  return { GOOD: 'risk-good', NORMAL: 'risk-normal', ATTENTION: 'risk-attention', HIGH: 'risk-high' }[v] || 'risk-normal'
}

export function ticketStatusLabel(v) {
  return { PENDING: '待认领', CLAIMED: '医护处理中', REPLIED: '已回复', CLOSED: '已关闭' }[v] || v || '—'
}

export function ticketSourceLabel(v) {
  return {
    PATIENT_ACTIVE: '主动咨询', AI_EMERGENCY: '急症转人工', AI_TRANSFER: 'AI 转人工', SCALE_HIGH_RISK: '量表高危提醒'
  }[v] || '咨询'
}

export function cancelStatusLabel(v) {
  return { PENDING: '审批中', APPROVED: '已通过（等待匿名化）', REJECTED: '已驳回', ANONYMIZED: '已完成注销' }[v] || v || '—'
}

export function timelinessLabel(v) {
  return { ONTIME: '按期完成', DELAYED: '延迟完成', OVERDUE: '逾期完成' }[v] || ''
}

export function daysSince(dateStr) {
  if (!dateStr) return null
  const d = new Date(String(dateStr).slice(0, 10) + 'T00:00:00')
  if (Number.isNaN(d.getTime())) return null
  const today = new Date()
  const base = new Date(today.getFullYear(), today.getMonth(), today.getDate())
  return Math.floor((base - d) / 86400000)
}