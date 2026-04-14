const { pushActionLog } = require('../../utils/action-log')
const { request } = require('../../utils/request')

Page({
  data: {
    filter: 'all',
    loading: false,
    actionKey: '',
    tasks: [],
    filteredTasks: []
  },

  onShow() {
    this.loadTasks()
  },

  applyFilter(nextFilter = this.data.filter, sourceTasks = this.data.tasks) {
    const filteredTasks = nextFilter === 'all'
      ? sourceTasks
      : sourceTasks.filter((item) => item.status === nextFilter)

    this.setData({
      filter: nextFilter,
      filteredTasks
    })
  },

  async loadTasks() {
    this.setData({
      loading: true
    })

    try {
      const response = await request({ url: '/api/tasks/mobile' })
      const tasks = response.data || []
      this.setData({
        tasks
      })
      this.applyFilter(this.data.filter, tasks)
    } catch (error) {
      wx.showToast({
        title: error.message || '任务加载失败',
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
        url: `/api/tasks/mobile/${code}/status`,
        method: 'PATCH',
        data: { status }
      })
      await this.loadTasks()
      pushActionLog({
        type: '任务',
        title: `${code} -> ${status}`,
        result: 'success',
        detail: '任务已更新'
      })
      wx.showToast({
        title: '任务已更新',
        icon: 'success'
      })
    } catch (error) {
      const message = error.message || '更新失败'
      pushActionLog({
        type: '任务',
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
