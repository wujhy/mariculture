const { pushActionLog } = require('../../utils/action-log')
const { request } = require('../../utils/request')

Page({
  data: {
    filter: 'all',
    loading: false,
    actionKey: '',
    alerts: [],
    filteredAlerts: []
  },

  onShow() {
    this.loadAlerts()
  },

  applyFilter(nextFilter = this.data.filter, sourceAlerts = this.data.alerts) {
    const filteredAlerts = nextFilter === 'all'
      ? sourceAlerts
      : sourceAlerts.filter((item) => item.status === nextFilter)

    this.setData({
      filter: nextFilter,
      filteredAlerts
    })
  },

  async loadAlerts() {
    this.setData({
      loading: true
    })

    try {
      const response = await request({ url: '/api/alerts' })
      const alerts = response.data || []
      this.setData({
        alerts
      })
      this.applyFilter(this.data.filter, alerts)
    } catch (error) {
      wx.showToast({
        title: error.message || '告警加载失败',
        icon: 'none'
      })
    } finally {
      this.setData({
        loading: false
      })
    }
  },

  setFilter(e) {
    this.applyFilter(e.currentTarget.dataset.filter)
  },

  async updateStatus(e) {
    const { code, status } = e.currentTarget.dataset
    if (this.data.actionKey) {
      return
    }

    this.setData({
      actionKey: `${code}-${status}`
    })

    try {
      await request({
        url: `/api/alerts/${code}/status`,
        method: 'PATCH',
        data: { status }
      })
      await this.loadAlerts()
      pushActionLog({
        type: '告警',
        title: `${code} -> ${status}`,
        result: 'success',
        detail: '告警已更新'
      })
      wx.showToast({
        title: '告警已更新',
        icon: 'success'
      })
    } catch (error) {
      const message = error.message || '更新失败'
      pushActionLog({
        type: '告警',
        title: `${code} -> ${status}`,
        result: 'error',
        detail: message
      })
      wx.showToast({
        title: message,
        icon: 'none'
      })
    } finally {
      this.setData({
        actionKey: ''
      })
    }
  }
})
