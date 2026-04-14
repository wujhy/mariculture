const { request } = require('../../utils/request')

const PENDING_INSPECTION_STORAGE_KEY = 'pendingInspectionSubmissions'
const PENDING_WATER_QUALITY_STORAGE_KEY = 'pendingWaterQualitySubmissions'

function getToday() {
  const now = new Date()
  const month = `${now.getMonth() + 1}`.padStart(2, '0')
  const day = `${now.getDate()}`.padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

function buildPendingRecord(form, prefix) {
  const now = `${Date.now()}`
  return {
    ...form,
    recordedOn: getToday(),
    inspectedOn: getToday(),
    pendingId: now,
    recordKey: `${prefix}-${now}`
  }
}

function readQueue(storageKey, prefix) {
  try {
    return normalizePendingQueue(wx.getStorageSync(storageKey) || [], prefix)
  } catch (error) {
    console.log('read pending queue failed', error)
    return []
  }
}

function writeQueue(storageKey, queue) {
  wx.setStorageSync(storageKey, queue)
}

function normalizePendingQueue(queue, prefix) {
  return (queue || []).map((item, index) => ({
    ...item,
    pendingId: item.pendingId || `${Date.now()}-${index}`,
    recordKey: item.recordKey || `${prefix}-${item.pendingId || index}`
  }))
}

function normalizeHistory(history, prefix, primaryKey) {
  return (history || []).map((item, index) => ({
    ...item,
    recordKey: `${item[primaryKey] || prefix}-${item.recordedOn || item.inspectedOn || 'date'}-${index}`
  }))
}

Page({
  data: {
    form: {
      inspector: '巡检员-01',
      cageCode: 'CAGE-A02',
      waterTemperature: '21.4',
      dissolvedOxygen: '4.2',
      ph: '7.4',
      salinity: '27.8',
      remark: ''
    },
    history: [],
    waterQualityHistory: [],
    pendingQueue: [],
    waterQualityPendingQueue: [],
    loading: false,
    submitting: false,
    waterQualitySubmitting: false,
    syncing: false,
    waterQualitySyncing: false
  },

  onLoad() {
    this.refreshPageData()
  },

  onShow() {
    this.setData({
      pendingQueue: readQueue(PENDING_INSPECTION_STORAGE_KEY, 'pending-inspection'),
      waterQualityPendingQueue: readQueue(PENDING_WATER_QUALITY_STORAGE_KEY, 'pending-water-quality')
    })
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field
    this.setData({
      [`form.${field}`]: e.detail.value
    })
  },

  async refreshPageData() {
    this.setData({
      loading: true,
      pendingQueue: readQueue(PENDING_INSPECTION_STORAGE_KEY, 'pending-inspection'),
      waterQualityPendingQueue: readQueue(PENDING_WATER_QUALITY_STORAGE_KEY, 'pending-water-quality')
    })

    try {
      const [historyRes, waterQualityRes] = await Promise.all([
        request({
          url: '/api/inspections'
        }),
        request({
          url: '/api/water-quality-records'
        })
      ])

      this.setData({
        history: normalizeHistory(historyRes.data, 'inspection', 'cageCode'),
        waterQualityHistory: normalizeHistory(waterQualityRes.data, 'water-quality', 'recordCode')
      })
    } catch (error) {
      console.log('load inspection page data failed', error)
    } finally {
      this.setData({
        loading: false
      })
    }
  },

  validateInspectionForm(form) {
    return this.validateForm(form, [
      ['inspector', '请填写巡检人'],
      ['cageCode', '请填写网箱编号'],
      ['waterTemperature', '请填写水温'],
      ['dissolvedOxygen', '请填写溶解氧']
    ])
  },

  validateWaterQualityForm(form) {
    return this.validateForm(form, [
      ['inspector', '请填写巡检人'],
      ['cageCode', '请填写网箱编号'],
      ['waterTemperature', '请填写水温'],
      ['dissolvedOxygen', '请填写溶解氧'],
      ['ph', '请填写pH'],
      ['salinity', '请填写盐度']
    ])
  },

  validateForm(form, requiredFields) {
    for (const [field, message] of requiredFields) {
      if (!`${form[field] || ''}`.trim()) {
        wx.showToast({
          title: message,
          icon: 'none'
        })
        return false
      }
    }

    return true
  },

  buildInspectionPayload() {
    return {
      inspector: this.data.form.inspector.trim(),
      cageCode: this.data.form.cageCode.trim().toUpperCase(),
      waterTemperature: this.data.form.waterTemperature.trim(),
      dissolvedOxygen: this.data.form.dissolvedOxygen.trim(),
      remark: this.data.form.remark.trim(),
      inspectedOn: getToday()
    }
  },

  buildWaterQualityPayload() {
    return {
      inspector: this.data.form.inspector.trim(),
      cageCode: this.data.form.cageCode.trim().toUpperCase(),
      waterTemperature: this.data.form.waterTemperature.trim(),
      dissolvedOxygen: this.data.form.dissolvedOxygen.trim(),
      ph: this.data.form.ph.trim(),
      salinity: this.data.form.salinity.trim(),
      remark: this.data.form.remark.trim(),
      recordedOn: getToday()
    }
  },

  resetForm() {
    this.setData({
      form: {
        inspector: this.data.form.inspector,
        cageCode: '',
        waterTemperature: '',
        dissolvedOxygen: '',
        ph: '',
        salinity: '',
        remark: ''
      }
    })
  },

  saveInspectionPending(payload) {
    const queue = [buildPendingRecord(payload, 'pending-inspection'), ...readQueue(PENDING_INSPECTION_STORAGE_KEY, 'pending-inspection')]
    writeQueue(PENDING_INSPECTION_STORAGE_KEY, queue)
    this.setData({
      pendingQueue: queue
    })
  },

  saveWaterQualityPending(payload) {
    const queue = [buildPendingRecord(payload, 'pending-water-quality'), ...readQueue(PENDING_WATER_QUALITY_STORAGE_KEY, 'pending-water-quality')]
    writeQueue(PENDING_WATER_QUALITY_STORAGE_KEY, queue)
    this.setData({
      waterQualityPendingQueue: queue
    })
  },

  async submit() {
    const payload = this.buildInspectionPayload()
    if (!this.validateInspectionForm(payload) || this.data.submitting) {
      return
    }

    this.setData({
      submitting: true
    })

    try {
      await request({
        url: '/api/inspections',
        method: 'POST',
        data: payload
      })

      await this.refreshPageData()
      this.resetForm()
      wx.showToast({
        title: '巡检已提交',
        icon: 'success'
      })
    } catch (error) {
      this.saveInspectionPending(payload)
      wx.showToast({
        title: '巡检已暂存',
        icon: 'none'
      })
      console.log('submit inspection failed, saved as pending queue', error)
    } finally {
      this.setData({
        submitting: false
      })
    }
  },

  async submitWaterQuality() {
    const payload = this.buildWaterQualityPayload()
    if (!this.validateWaterQualityForm(payload) || this.data.waterQualitySubmitting) {
      return
    }

    this.setData({
      waterQualitySubmitting: true
    })

    try {
      await request({
        url: '/api/water-quality-records',
        method: 'POST',
        data: payload
      })

      await this.refreshPageData()
      wx.showToast({
        title: '水质已提交',
        icon: 'success'
      })
    } catch (error) {
      this.saveWaterQualityPending(payload)
      wx.showToast({
        title: '水质已暂存',
        icon: 'none'
      })
      console.log('submit water quality failed, saved as pending queue', error)
    } finally {
      this.setData({
        waterQualitySubmitting: false
      })
    }
  },

  async syncPending() {
    const queue = readQueue(PENDING_INSPECTION_STORAGE_KEY, 'pending-inspection')
    if (!queue.length || this.data.syncing) {
      return
    }

    this.setData({
      syncing: true
    })

    const remaining = []

    for (const item of queue) {
      try {
        await request({
          url: '/api/inspections',
          method: 'POST',
          data: {
            inspector: item.inspector,
            cageCode: item.cageCode,
            waterTemperature: item.waterTemperature,
            dissolvedOxygen: item.dissolvedOxygen,
            remark: item.remark,
            inspectedOn: item.inspectedOn
          }
        })
      } catch (error) {
        remaining.push(item)
      }
    }

    writeQueue(PENDING_INSPECTION_STORAGE_KEY, remaining)
    this.setData({
      pendingQueue: remaining,
      syncing: false
    })

    await this.refreshPageData()

    wx.showToast({
      title: remaining.length ? '巡检部分待同步' : '巡检同步完成',
      icon: 'none'
    })
  },

  async syncWaterQualityPending() {
    const queue = readQueue(PENDING_WATER_QUALITY_STORAGE_KEY, 'pending-water-quality')
    if (!queue.length || this.data.waterQualitySyncing) {
      return
    }

    this.setData({
      waterQualitySyncing: true
    })

    const remaining = []

    for (const item of queue) {
      try {
        await request({
          url: '/api/water-quality-records',
          method: 'POST',
          data: {
            inspector: item.inspector,
            cageCode: item.cageCode,
            waterTemperature: item.waterTemperature,
            dissolvedOxygen: item.dissolvedOxygen,
            ph: item.ph,
            salinity: item.salinity,
            remark: item.remark,
            recordedOn: item.recordedOn
          }
        })
      } catch (error) {
        remaining.push(item)
      }
    }

    writeQueue(PENDING_WATER_QUALITY_STORAGE_KEY, remaining)
    this.setData({
      waterQualityPendingQueue: remaining,
      waterQualitySyncing: false
    })

    await this.refreshPageData()

    wx.showToast({
      title: remaining.length ? '水质部分待同步' : '水质同步完成',
      icon: 'none'
    })
  }
})
