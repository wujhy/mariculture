const { pushActionLog, loadActionLog } = require('../../utils/action-log')
const { request } = require('../../utils/request')

Page({
  data: {
    summary: {
      activeCages: 0,
      pendingAlerts: 0,
      survivalRate: 0,
      dueTasks: 0
    },
    tasks: [],
    alerts: [],
    cages: [],
    recentActions: [],
    loading: false,
    actionKey: '',
    loadError: ''
  },

  onLoad() {
    this.syncRecentActions()
    this.loadData()
  },

  onShow() {
    this.syncRecentActions()
  },

  async onPullDownRefresh() {
    await this.loadData()
    wx.stopPullDownRefresh()
  },

  syncRecentActions() {
    this.setData({
      recentActions: loadActionLog()
    })
  },

  async loadData() {
    this.setData({
      loading: true,
      loadError: ''
    })

    try {
      const [summaryRes, taskRes, alertRes, cageRes] = await Promise.all([
        request({ url: '/api/dashboard/summary' }),
        request({ url: '/api/tasks/mobile' }),
        request({ url: '/api/alerts' }),
        request({ url: '/api/cages' })
      ])

      this.setData({
        summary: summaryRes.data || this.data.summary,
        tasks: taskRes.data || this.data.tasks,
        alerts: alertRes.data || this.data.alerts,
        cages: cageRes.data || this.data.cages,
        loadError: ''
      })
    } catch (error) {
      const message = error.message || '首页数据同步失败'
      console.log('load dashboard data failed', error)
      this.setData({
        loadError: message
      })
      wx.showToast({
        title: message,
        icon: 'none'
      })
    } finally {
      this.setData({
        loading: false
      })
    }
  },

  retryLoadData() {
    this.loadData()
  },

  async runAction(actionKey, executor, successTitle, actionType, actionTitle) {
    if (this.data.actionKey) {
      return
    }

    this.setData({
      actionKey
    })

    try {
      await executor()
      await this.loadData()
      this.setData({
        recentActions: pushActionLog({
          type: actionType,
          title: actionTitle,
          result: 'success',
          detail: successTitle
        })
      })
      wx.showToast({
        title: successTitle,
        icon: 'success'
      })
    } catch (error) {
      const message = error.message || '操作失败'
      this.setData({
        recentActions: pushActionLog({
          type: actionType,
          title: actionTitle,
          result: 'error',
          detail: message
        })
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
  },

  handleAlertAction(e) {
    const { code, status } = e.currentTarget.dataset
    this.runAction(
      `alert-${code}-${status}`,
      () => request({
        url: `/api/alerts/${code}/status`,
        method: 'PATCH',
        data: { status }
      }),
      '告警已更新',
      '告警',
      `${code} -> ${status}`
    )
  },

  handleTaskAction(e) {
    const { code, status } = e.currentTarget.dataset
    this.runAction(
      `task-${code}-${status}`,
      () => request({
        url: `/api/tasks/mobile/${code}/status`,
        method: 'PATCH',
        data: { status }
      }),
      '任务已更新',
      '任务',
      `${code} -> ${status}`
    )
  },

  handleCageAction(e) {
    const { code, status, operationState } = e.currentTarget.dataset
    this.runAction(
      `cage-${code}-${status}`,
      () => request({
        url: `/api/cages/${code}/state`,
        method: 'PATCH',
        data: {
          status,
          operationState
        }
      }),
      '网箱状态已更新',
      '网箱',
      `${code} -> ${status}`
    )
  },

  goInspection() {
    wx.navigateTo({
      url: '/pages/inspection/index'
    })
  },

  goAlerts() {
    wx.navigateTo({
      url: '/pages/alerts/index'
    })
  },

  goTasks() {
    wx.navigateTo({
      url: '/pages/tasks/index'
    })
  }
})
