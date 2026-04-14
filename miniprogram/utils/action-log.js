const STORAGE_KEY = 'mariculture-action-log'
const MAX_ENTRIES = 8

function pad(value) {
  return `${value}`.padStart(2, '0')
}

function formatTimestamp(date = new Date()) {
  return [
    date.getFullYear(),
    pad(date.getMonth() + 1),
    pad(date.getDate())
  ].join('-') + ` ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function loadActionLog() {
  try {
    const entries = wx.getStorageSync(STORAGE_KEY)
    return Array.isArray(entries) ? entries : []
  } catch (error) {
    console.log('load action log failed', error)
    return []
  }
}

function saveActionLog(entries) {
  try {
    wx.setStorageSync(STORAGE_KEY, entries)
  } catch (error) {
    console.log('save action log failed', error)
  }
}

function pushActionLog(entry) {
  const nextEntries = [
    {
      id: `${Date.now()}-${Math.random().toString(16).slice(2, 8)}`,
      happenedAt: formatTimestamp(),
      ...entry
    },
    ...loadActionLog()
  ].slice(0, MAX_ENTRIES)

  saveActionLog(nextEntries)
  return nextEntries
}

module.exports = {
  loadActionLog,
  pushActionLog
}
