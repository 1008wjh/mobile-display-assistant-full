/**
 * 格式化相对时间
 * @param {string} dateStr - 日期字符串
 * @returns {string} 相对时间文本
 */
function parseDateLike(value) {
  if (!value) return null;

  if (value instanceof Date) {
    return Number.isNaN(value.getTime()) ? null : value;
  }

  if (Array.isArray(value)) {
    const [year, month = 1, day = 1, hour = 0, minute = 0, second = 0] = value.map(Number);
    const date = new Date(year, month - 1, day, hour, minute, second);
    return Number.isNaN(date.getTime()) ? null : date;
  }

  if (typeof value === 'number') {
    const timestamp = value < 10000000000 ? value * 1000 : value;
    const date = new Date(timestamp);
    return Number.isNaN(date.getTime()) ? null : date;
  }

  if (typeof value === 'string') {
    const text = value.trim();
    if (!text) return null;

    const normalized = text
      .replace(/\./g, '-')
      .replace(/-/g, '/')
      .replace('T', ' ')
      .replace(/\.\d+$/, '');
    const date = new Date(normalized);
    return Number.isNaN(date.getTime()) ? null : date;
  }

  return null;
}

function isFormattedTimeText(value) {
  if (typeof value !== 'string') return false;
  const text = value.trim();
  return /^刚刚$/.test(text) ||
    /^\d+\s*(分钟|小时|天)前$/.test(text) ||
    /^\d{4}[-/.]\d{1,2}[-/.]\d{1,2}$/.test(text);
}

function formatRelativeTime(dateStr) {
  if (!dateStr) return '';
  if (isFormattedTimeText(dateStr)) return dateStr.trim();

  const date = parseDateLike(dateStr);
  if (!date) return '';

  const diff = Date.now() - date.getTime();
  const minutes = Math.floor(diff / 60000);
  if (minutes < 1) return '刚刚';
  if (minutes < 60) return minutes + ' 分钟前';
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return hours + ' 小时前';
  const days = Math.floor(hours / 24);
  if (days < 30) return days + ' 天前';
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

module.exports = { formatRelativeTime };
