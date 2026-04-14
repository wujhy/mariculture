import { computed, ref } from 'vue'
import { apiDownload, apiRequest, hasPermission, loadSession } from '../utils/session'
import { buildDefaultRaftLayout, normalizeRaftLayout, summarizeRaftLayout } from './useRaftLayout'

const OPERATION_HISTORY_KEY = 'mariculture-web-operation-history'

const fallbackSummary = {
  activeCages: 3,
  pendingAlerts: 2,
  survivalRate: 96.8,
  feedConversionRate: 1.34,
  dueTasks: 3,
  farmName: '东澳外海基地'
}

const fallbackCages = [
  { cageCode: 'CAGE-A01', speciesName: '大黄鱼', status: '正常', dissolvedOxygen: '4.8', ph: '7.9', stockCount: 12500, operationState: '巡检完成' },
  { cageCode: 'CAGE-A02', speciesName: '金鲳鱼', status: '预警', dissolvedOxygen: '4.2', ph: '7.4', stockCount: 11800, operationState: '待复检' },
  { cageCode: 'CAGE-B03', speciesName: '石斑鱼', status: '正常', dissolvedOxygen: '5.1', ph: '8.2', stockCount: 9800, operationState: '投喂中' },
  { cageCode: 'CAGE-C07', speciesName: '海鲈鱼', status: '维护', dissolvedOxygen: '4.5', ph: '7.8', stockCount: 10300, operationState: '设备保养' }
]

const fallbackRaftLayout = buildDefaultRaftLayout(fallbackCages)

const fallbackAlerts = [
  { alertCode: 'ALERT-240501', priority: '高优先级', title: 'CAGE-A02 溶解氧低于阈值', status: '未处理', happenedAt: '5 分钟前' },
  { alertCode: 'ALERT-240502', priority: '中优先级', title: '东区 2 号投喂机剩余料仓不足 20%', status: '处理中', happenedAt: '18 分钟前' },
  { alertCode: 'ALERT-240503', priority: '中优先级', title: 'CAGE-C07 巡检保养即将到期', status: '已处理', happenedAt: '1 小时前' }
]

const fallbackTasks = [
  { taskCode: 'TASK-1001', title: '晨间水质巡检', area: '东区网箱组', deadline: '09:00 前', status: '待处理' },
  { taskCode: 'TASK-1002', title: 'CAGE-A02 复检拍照', area: '东区网箱组', deadline: '立即处理', status: '待处理' },
  { taskCode: 'TASK-1003', title: '增氧机点检', area: '西区设备点', deadline: '今日 15:00', status: '处理中' }
]

const fallbackSpeciesProfiles = [
  { code: 'RHV-YELLOW', name: '大黄鱼', scientificName: 'Larimichthys crocea', growthCycleDays: 300, suitableTemperature: '18-25℃', suitableSalinity: '24-32ppt', commonDiseases: '刺激隐核虫、弧菌性肠炎' },
  { code: 'POMPANO', name: '金鲳鱼', scientificName: 'Trachinotus ovatus', growthCycleDays: 240, suitableTemperature: '22-30℃', suitableSalinity: '18-30ppt', commonDiseases: '链球菌病、鳃部寄生虫' },
  { code: 'GROUPER', name: '石斑鱼', scientificName: 'Epinephelus coioides', growthCycleDays: 330, suitableTemperature: '24-30℃', suitableSalinity: '20-34ppt', commonDiseases: '虹彩病毒、诺卡氏菌病' },
  { code: 'SEABASS', name: '海鲈鱼', scientificName: 'Lateolabrax maculatus', growthCycleDays: 270, suitableTemperature: '16-28℃', suitableSalinity: '5-30ppt', commonDiseases: '弧菌病、烂鳃病' }
]

const fallbackBatches = [
  { batchCode: 'BATCH-2025-017', speciesName: '石斑鱼', cageCode: 'CAGE-B03', seededOn: '2025-11-08', targetHarvestOn: '2026-07-15', feedBrand: '深海优育缓释料', status: '待出栏' },
  { batchCode: 'BATCH-2026-001', speciesName: '大黄鱼', cageCode: 'CAGE-A01', seededOn: '2026-02-18', targetHarvestOn: '2026-11-30', feedBrand: '海跃 6 号浮性料', status: '养殖中' },
  { batchCode: 'BATCH-2026-002', speciesName: '金鲳鱼', cageCode: 'CAGE-A02', seededOn: '2026-01-26', targetHarvestOn: '2026-09-20', feedBrand: '远洋高能膨化料', status: '养殖中' }
]

const fallbackFeedingPlans = [
  { planCode: 'FP-260406-01', batchCode: 'BATCH-2026-001', cageCode: 'CAGE-A01', feedName: '海跃 6 号浮性料', recommendedAmount: '320kg', feedingWindow: '06:30 / 17:30', strategy: '低风浪，可按 100% 计划投喂', status: '待执行' },
  { planCode: 'FP-260406-02', batchCode: 'BATCH-2026-002', cageCode: 'CAGE-A02', feedName: '远洋高能膨化料', recommendedAmount: '260kg', feedingWindow: '10:00 后复氧复检', strategy: '先补氧再减量投喂，控制在 70%', status: '执行中' },
  { planCode: 'FP-260406-03', batchCode: 'BATCH-2025-017', cageCode: 'CAGE-B03', feedName: '深海优育缓释料', recommendedAmount: '180kg', feedingWindow: '14:00', strategy: '出栏前控料，观察抢食活性', status: '已执行' }
]

const fallbackDevices = [
  { deviceCode: 'DEV-AERATOR-02', deviceName: '2 号增氧机', deviceType: '增氧机', areaName: '东区网箱组', cageCode: 'CAGE-A02', status: '离线', lastReadingAt: '2026-04-06 07:40', lastMaintenanceOn: '2026-03-10', nextMaintenanceOn: '2026-04-10' },
  { deviceCode: 'DEV-FEEDER-01', deviceName: '1 号自动投喂机', deviceType: '投喂机', areaName: '东区网箱组', cageCode: 'CAGE-A01', status: '检修中', lastReadingAt: '2026-04-06 08:15', lastMaintenanceOn: '2026-03-28', nextMaintenanceOn: '2026-04-28' },
  { deviceCode: 'DEV-SENSOR-07', deviceName: '7 号水质传感器', deviceType: '传感器', areaName: '深水试验组', cageCode: 'CAGE-B03', status: '在线', lastReadingAt: '2026-04-06 08:26', lastMaintenanceOn: '2026-04-01', nextMaintenanceOn: '2026-05-01' },
  { deviceCode: 'DEV-GENSET-01', deviceName: '西区备用发电机', deviceType: '发电机', areaName: '西区设备点', cageCode: 'CAGE-C07', status: '在线', lastReadingAt: '2026-04-06 06:50', lastMaintenanceOn: '2026-03-22', nextMaintenanceOn: '2026-04-22' }
]

const fallbackDeviceTelemetryRecords = [
  { recordCode: 'DT-20260406-001', deviceCode: 'DEV-SENSOR-07', deviceName: '7 号水质传感器', deviceType: '传感器', cageCode: 'CAGE-B03', metricCode: 'DISSOLVED_OXYGEN', metricName: '溶解氧', metricValue: '5.1', unit: 'mg/L', riskLevel: '正常', remark: '深水试验组自动采样', recordedAt: '2026-04-06 08:26' },
  { recordCode: 'DT-20260406-002', deviceCode: 'DEV-AERATOR-02', deviceName: '2 号增氧机', deviceType: '增氧机', cageCode: 'CAGE-A02', metricCode: 'POWER_LOAD', metricName: '负载电流', metricValue: '3.2', unit: 'A', riskLevel: '预警', remark: '增氧机负载偏低，疑似空转', recordedAt: '2026-04-06 07:40' },
  { recordCode: 'DT-20260406-003', deviceCode: 'DEV-FEEDER-01', deviceName: '1 号自动投喂机', deviceType: '投喂机', cageCode: 'CAGE-A01', metricCode: 'FEED_LEVEL', metricName: '料仓余量', metricValue: '18', unit: '%', riskLevel: '预警', remark: '料仓余量不足，待补料', recordedAt: '2026-04-06 08:15' },
  { recordCode: 'DT-20260406-004', deviceCode: 'DEV-GENSET-01', deviceName: '西区备用发电机', deviceType: '发电机', cageCode: 'CAGE-C07', metricCode: 'POWER_LOAD', metricName: '负载电流', metricValue: '12.6', unit: 'A', riskLevel: '正常', remark: '备用发电机空载巡检', recordedAt: '2026-04-06 06:50' }
]

const fallbackMaintenanceOrders = [
  { orderCode: 'MO-260406-01', deviceCode: 'DEV-AERATOR-02', title: '增氧机轴承保养', priority: '高优先级', assignee: '机修班-林峰', plannedOn: '2026-04-06', status: '待处理', remark: 'A02 低氧预警后安排停机检查' },
  { orderCode: 'MO-260406-02', deviceCode: 'DEV-FEEDER-01', title: '投喂机料仓校准', priority: '中优先级', assignee: '设备管理员-苏杭', plannedOn: '2026-04-06', status: '处理中', remark: '执行送料机构清理与料位校准' },
  { orderCode: 'MO-260407-03', deviceCode: 'DEV-SENSOR-07', title: '传感器探头清洗', priority: '中优先级', assignee: '巡检员-周宁', plannedOn: '2026-04-07', status: '已完成', remark: '已完成探头清洗与盐度校准' }
]

const fallbackSalesOrders = [
  { orderCode: 'SO-260406-01', traceCode: 'TRACE-260406-01', batchCode: 'BATCH-2025-017', speciesName: '石斑鱼', customerName: '珠海海味供应链', quantityKg: 3200, totalAmount: 268800, unitPrice: 84, qualityGrade: 'A 级', coldChainStatus: '已回传', status: '已签收', shippedOn: '2026-04-06' },
  { orderCode: 'SO-260405-02', traceCode: 'TRACE-260405-02', batchCode: 'BATCH-2026-001', speciesName: '大黄鱼', customerName: '深圳鲜链商贸', quantityKg: 1800, totalAmount: 145800, unitPrice: 81, qualityGrade: 'A 级', coldChainStatus: '运输中', status: '运输中', shippedOn: '2026-04-05' },
  { orderCode: 'SO-260404-03', traceCode: 'TRACE-260404-03', batchCode: 'BATCH-2026-002', speciesName: '金鲳鱼', customerName: '厦门海集市', quantityKg: 1500, totalAmount: 108000, unitPrice: 72, qualityGrade: 'B 级', coldChainStatus: '待出库', status: '待发货', shippedOn: '2026-04-04' }
]

const fallbackAnalyticsOverview = {
  totalSalesAmount: 522600,
  averageUnitPrice: 80.4,
  grossMarginRate: 29.3,
  signedOrderRate: 33.3,
  traceabilityCoverageRate: 100,
  alertClosureRate: 33.3,
  maintenanceCompletionRate: 33.3
}

const fallbackWaterQualityRecords = [
  { recordCode: 'WQ-20260406-003', cageCode: 'CAGE-A02', inspector: '巡检员-01', waterTemperature: '21.4', dissolvedOxygen: '4.2', ph: '7.4', salinity: '27.8', riskLevel: '预警', remark: '低氧复检，建议先补氧', recordedOn: '2026-04-06' },
  { recordCode: 'WQ-20260405-002', cageCode: 'CAGE-B03', inspector: '巡检员-02', waterTemperature: '22.1', dissolvedOxygen: '5.1', ph: '8.2', salinity: '29.4', riskLevel: '正常', remark: '深水区指标稳定', recordedOn: '2026-04-05' },
  { recordCode: 'WQ-20260405-001', cageCode: 'CAGE-A01', inspector: '巡检员-05', waterTemperature: '21.7', dissolvedOxygen: '4.8', ph: '7.9', salinity: '28.1', riskLevel: '正常', remark: '早班采样', recordedOn: '2026-04-05' }
]

const fallbackDictionaries = {
  priority: [
    { code: '高优先级', label: '高优先级', description: '需要立即处理', sortOrder: 10 },
    { code: '中优先级', label: '中优先级', description: '当班跟进', sortOrder: 20 },
    { code: '低优先级', label: '低优先级', description: '例行关注', sortOrder: 30 }
  ],
  alert_status: [
    { code: '未处理', label: '未处理', description: '尚未进入处置', sortOrder: 10 },
    { code: '处理中', label: '处理中', description: '已分派或正在处理', sortOrder: 20 },
    { code: '已处理', label: '已处理', description: '已完成闭环', sortOrder: 30 }
  ],
  task_status: [
    { code: '待处理', label: '待处理', description: '任务尚未处理', sortOrder: 10 },
    { code: '处理中', label: '处理中', description: '任务正在处理', sortOrder: 20 },
    { code: '已完成', label: '已完成', description: '任务已完成', sortOrder: 30 }
  ],
  cage_status: [
    { code: '预警', label: '预警', description: '需要复检或处置', sortOrder: 10 },
    { code: '维护', label: '维护', description: '暂停生产作业', sortOrder: 20 },
    { code: '正常', label: '正常', description: '可正常生产', sortOrder: 30 }
  ],
  feeding_status: [
    { code: '待执行', label: '待执行', description: '等待投喂', sortOrder: 10 },
    { code: '执行中', label: '执行中', description: '正在投喂', sortOrder: 20 },
    { code: '已执行', label: '已执行', description: '已完成投喂', sortOrder: 30 }
  ],
  device_status: [
    { code: '离线', label: '离线', description: '设备不可用', sortOrder: 10 },
    { code: '检修中', label: '检修中', description: '设备保养或维修', sortOrder: 20 },
    { code: '在线', label: '在线', description: '设备在线', sortOrder: 30 }
  ],
  maintenance_status: [
    { code: '待处理', label: '待处理', description: '工单尚未处理', sortOrder: 10 },
    { code: '处理中', label: '处理中', description: '工单正在处理', sortOrder: 20 },
    { code: '已完成', label: '已完成', description: '工单已完成', sortOrder: 30 }
  ],
  sales_order_status: [
    { code: '待发货', label: '待发货', description: '等待出库', sortOrder: 10 },
    { code: '运输中', label: '运输中', description: '冷链配送中', sortOrder: 20 },
    { code: '已签收', label: '已签收', description: '客户已签收', sortOrder: 30 }
  ],
  cold_chain_status: [
    { code: '待出库', label: '待出库', description: '等待冷链出库', sortOrder: 10 },
    { code: '运输中', label: '运输中', description: '冷链运输中', sortOrder: 20 },
    { code: '已回传', label: '已回传', description: '冷链记录已回传', sortOrder: 30 }
  ],
  risk_level: [
    { code: '预警', label: '预警', description: '指标超出阈值', sortOrder: 10 },
    { code: '正常', label: '正常', description: '指标正常', sortOrder: 20 }
  ],
  telemetry_metric: [
    { code: 'DISSOLVED_OXYGEN', label: '溶解氧', description: '单位 mg/L', sortOrder: 10 },
    { code: 'PH', label: 'pH', description: '酸碱度', sortOrder: 20 },
    { code: 'SALINITY', label: '盐度', description: '单位 ppt', sortOrder: 30 },
    { code: 'FEED_LEVEL', label: '料仓余量', description: '单位 %', sortOrder: 40 },
    { code: 'POWER_LOAD', label: '负载电流', description: '单位 A', sortOrder: 50 }
  ]
}

const fallbackAuditLogs = []

function normalizeDictionaries(value) {
  if (!value || typeof value !== 'object') {
    return fallbackDictionaries
  }

  return {
    ...fallbackDictionaries,
    ...Object.fromEntries(
      Object.entries(value)
        .filter(([, items]) => Array.isArray(items) && items.length)
        .map(([type, items]) => [
          type,
          items
            .map((item, index) => ({
              code: item.code ?? item.itemCode ?? item.value,
              label: item.label ?? item.itemLabel ?? item.code ?? item.value,
              description: item.description ?? item.itemDescription ?? '',
              sortOrder: Number(item.sortOrder ?? index + 1)
            }))
            .filter((item) => item.code && item.label)
            .sort((left, right) => left.sortOrder - right.sortOrder)
        ])
    )
  }
}

function loadRecentActions() {
  if (typeof window === 'undefined') {
    return []
  }

  try {
    const raw = window.localStorage.getItem(OPERATION_HISTORY_KEY)
    return raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
}

function saveRecentActions(actions) {
  if (typeof window === 'undefined') {
    return
  }

  window.localStorage.setItem(OPERATION_HISTORY_KEY, JSON.stringify(actions))
}

function buildActionRecord(type, title, result, detail) {
  return {
    id: `${Date.now()}-${Math.random().toString(16).slice(2, 8)}`,
    type,
    title,
    result,
    detail,
    happenedAt: new Date().toLocaleString('zh-CN', {
      hour12: false
    })
  }
}

export function useFarmDashboard({ onUnauthorized } = {}) {
  const loading = ref(true)
  const actionKey = ref('')
  const feedback = ref('')
  const summary = ref(fallbackSummary)
  const cages = ref(fallbackCages)
  const alerts = ref(fallbackAlerts)
  const tasks = ref(fallbackTasks)
  const speciesProfiles = ref(fallbackSpeciesProfiles)
  const batches = ref(fallbackBatches)
  const feedingPlans = ref(fallbackFeedingPlans)
  const devices = ref(fallbackDevices)
  const deviceTelemetryRecords = ref(fallbackDeviceTelemetryRecords)
  const maintenanceOrders = ref(fallbackMaintenanceOrders)
  const salesOrders = ref(fallbackSalesOrders)
  const analyticsOverview = ref(fallbackAnalyticsOverview)
  const waterQualityRecords = ref(fallbackWaterQualityRecords)
  const dictionaries = ref(fallbackDictionaries)
  const auditLogs = ref(fallbackAuditLogs)
  const raftLayout = ref(normalizeRaftLayout(fallbackRaftLayout, fallbackCages))
  const raftLayoutDirty = ref(false)
  const recentActions = ref(loadRecentActions())

  const raftSummary = computed(() => summarizeRaftLayout(raftLayout.value, cages.value))

  function resetDashboard() {
    actionKey.value = ''
    feedback.value = ''
    summary.value = fallbackSummary
    cages.value = fallbackCages
    alerts.value = fallbackAlerts
    tasks.value = fallbackTasks
    speciesProfiles.value = fallbackSpeciesProfiles
    batches.value = fallbackBatches
    feedingPlans.value = fallbackFeedingPlans
    devices.value = fallbackDevices
    deviceTelemetryRecords.value = fallbackDeviceTelemetryRecords
    maintenanceOrders.value = fallbackMaintenanceOrders
    salesOrders.value = fallbackSalesOrders
    analyticsOverview.value = fallbackAnalyticsOverview
    waterQualityRecords.value = fallbackWaterQualityRecords
    dictionaries.value = fallbackDictionaries
    auditLogs.value = fallbackAuditLogs
    raftLayout.value = normalizeRaftLayout(fallbackRaftLayout, fallbackCages)
    raftLayoutDirty.value = false
    loading.value = false
  }

  function pushRecentAction(entry) {
    recentActions.value = [entry, ...recentActions.value].slice(0, 8)
    saveRecentActions(recentActions.value)
  }

  async function refreshDashboard({ silent = false } = {}) {
    if (!silent) {
      loading.value = true
    }

    const session = loadSession()
    const requestSpecs = [
      { key: 'summary', enabled: true, request: () => apiRequest('/api/dashboard/summary'), fallback: fallbackSummary },
      { key: 'cages', enabled: hasPermission(session, 'CAGE_VIEW'), request: () => apiRequest('/api/cages'), fallback: [] },
      { key: 'raftLayout', enabled: hasPermission(session, 'CAGE_VIEW'), request: () => apiRequest('/api/rafts/layout'), fallback: fallbackRaftLayout },
      { key: 'alerts', enabled: hasPermission(session, 'ALERT_VIEW'), request: () => apiRequest('/api/alerts'), fallback: [] },
      { key: 'tasks', enabled: hasPermission(session, 'TASK_VIEW'), request: () => apiRequest('/api/tasks/mobile'), fallback: [] },
      { key: 'speciesProfiles', enabled: hasPermission(session, 'SPECIES_VIEW'), request: () => apiRequest('/api/species'), fallback: [] },
      { key: 'batches', enabled: hasPermission(session, 'BATCH_VIEW'), request: () => apiRequest('/api/batches'), fallback: [] },
      { key: 'feedingPlans', enabled: hasPermission(session, 'FEEDING_VIEW'), request: () => apiRequest('/api/feeding-plans'), fallback: [] },
      { key: 'devices', enabled: hasPermission(session, 'DEVICE_VIEW'), request: () => apiRequest('/api/devices'), fallback: [] },
      { key: 'deviceTelemetryRecords', enabled: hasPermission(session, 'DEVICE_VIEW'), request: () => apiRequest('/api/device-telemetry'), fallback: [] },
      { key: 'maintenanceOrders', enabled: hasPermission(session, 'MAINTENANCE_VIEW'), request: () => apiRequest('/api/maintenance-orders'), fallback: [] },
      { key: 'salesOrders', enabled: hasPermission(session, 'SALES_VIEW'), request: () => apiRequest('/api/sales/orders'), fallback: [] },
      { key: 'analyticsOverview', enabled: hasPermission(session, 'ANALYTICS_VIEW'), request: () => apiRequest('/api/analytics/overview'), fallback: fallbackAnalyticsOverview },
      { key: 'waterQualityRecords', enabled: hasPermission(session, 'WATER_QUALITY_VIEW'), request: () => apiRequest('/api/water-quality-records'), fallback: [] },
      { key: 'dictionaries', enabled: hasPermission(session, 'DICTIONARY_VIEW'), request: () => apiRequest('/api/dictionaries'), fallback: fallbackDictionaries },
      { key: 'auditLogs', enabled: hasPermission(session, 'AUDIT_VIEW'), request: () => apiRequest('/api/audit-logs?limit=12'), fallback: [] }
    ]
    const results = await Promise.allSettled(
      requestSpecs.map((spec) => (spec.enabled ? spec.request() : Promise.resolve(spec.fallback)))
    )

    const unauthorized = results.find(
      (result) => result.status === 'rejected' && result.reason?.status === 401
    )

    if (unauthorized) {
      feedback.value = '登录已失效，请重新登录。'
      onUnauthorized?.()
      if (!silent) {
        loading.value = false
      }
      return
    }

    const resolved = requestSpecs.reduce((state, spec, index) => {
      const result = results[index]
      state[spec.key] = result.status === 'fulfilled' ? result.value ?? spec.fallback : spec.fallback
      return state
    }, {})

    summary.value = resolved.summary
    cages.value = resolved.cages
    alerts.value = resolved.alerts
    tasks.value = resolved.tasks
    speciesProfiles.value = resolved.speciesProfiles
    batches.value = resolved.batches
    feedingPlans.value = resolved.feedingPlans
    devices.value = resolved.devices
    deviceTelemetryRecords.value = resolved.deviceTelemetryRecords
    maintenanceOrders.value = resolved.maintenanceOrders
    salesOrders.value = resolved.salesOrders
    analyticsOverview.value = resolved.analyticsOverview
    waterQualityRecords.value = resolved.waterQualityRecords
    dictionaries.value = normalizeDictionaries(resolved.dictionaries)
    auditLogs.value = resolved.auditLogs
    if (!raftLayoutDirty.value) {
      raftLayout.value = normalizeRaftLayout(resolved.raftLayout, resolved.cages)
    }

    if (results.some((result) => result.status === 'rejected' && result.reason?.status !== 403)) {
      feedback.value = '当前使用本地回退数据展示，部分操作可能未写入后端。'
    }

    if (!silent) {
      loading.value = false
    }
  }

  async function runAction(key, executor, successMessage, actionType) {
    if (actionKey.value) {
      return false
    }

    actionKey.value = key
    feedback.value = ''

    try {
      await executor()
      await refreshDashboard({ silent: true })
      feedback.value = successMessage
      pushRecentAction(buildActionRecord(actionType, successMessage, 'success', '已同步到当前看板'))
      return true
    } catch (error) {
      if (error?.status === 401) {
        feedback.value = '登录已失效，请重新登录。'
        onUnauthorized?.()
        return false
      }
      const message = error instanceof Error ? error.message : '操作失败'
      feedback.value = message
      pushRecentAction(buildActionRecord(actionType, key, 'error', message))
      return false
    } finally {
      actionKey.value = ''
    }
  }

  async function updateAlertStatus(alertCode, status) {
    await runAction(
      `alert-${alertCode}-${status}`,
      () => apiRequest(`/api/alerts/${alertCode}/status`, {
        method: 'PATCH',
        body: { status }
      }),
      `告警 ${alertCode} 已更新为${status}`,
      '告警'
    )
  }

  async function updateTaskStatus(taskCode, status) {
    await runAction(
      `task-${taskCode}-${status}`,
      () => apiRequest(`/api/tasks/mobile/${taskCode}/status`, {
        method: 'PATCH',
        body: { status }
      }),
      `任务 ${taskCode} 已更新为${status}`,
      '任务'
    )
  }

  async function updateCageState(cageCode, status, operationState) {
    await runAction(
      `cage-${cageCode}-${status}`,
      () => apiRequest(`/api/cages/${cageCode}/state`, {
        method: 'PATCH',
        body: { status, operationState }
      }),
      `网箱 ${cageCode} 已更新为${status}`,
      '网箱'
    )
  }

  async function updateFeedingPlanStatus(planCode, status) {
    await runAction(
      `feeding-plan-${planCode}-${status}`,
      () => apiRequest(`/api/feeding-plans/${planCode}/status`, {
        method: 'PATCH',
        body: { status }
      }),
      `投喂计划 ${planCode} 已更新为${status}`,
      '投喂'
    )
  }

  async function updateMaintenanceOrderStatus(orderCode, status) {
    await runAction(
      `maintenance-${orderCode}-${status}`,
      () => apiRequest(`/api/maintenance-orders/${orderCode}/status`, {
        method: 'PATCH',
        body: { status }
      }),
      `保养工单 ${orderCode} 已更新为${status}`,
      '设备保养'
    )
  }

  async function updateSalesOrderStatus(orderCode, status) {
    await runAction(
      `sales-order-${orderCode}-${status}`,
      () => apiRequest(`/api/sales/orders/${orderCode}/status`, {
        method: 'PATCH',
        body: { status }
      }),
      `销售订单 ${orderCode} 已更新为${status}`,
      '销售追溯'
    )
  }

  async function submitWaterQualityRecord(payload) {
    return runAction(
      `water-quality-${payload.cageCode}-${payload.recordedOn ?? 'today'}`,
      () => apiRequest('/api/water-quality-records', {
        method: 'POST',
        body: payload
      }),
      `水质记录 ${payload.cageCode} 已提交`,
      '水质'
    )
  }

  async function submitDeviceTelemetry(payload) {
    return runAction(
      `device-telemetry-${payload.deviceCode}-${payload.metricCode}`,
      () => apiRequest(`/api/devices/${payload.deviceCode}/telemetry`, {
        method: 'POST',
        body: {
          metricCode: payload.metricCode,
          metricValue: payload.metricValue,
          remark: payload.remark,
          recordedAt: payload.recordedAt
        }
      }),
      `设备 ${payload.deviceCode} 遥测已回传`,
      '设备遥测'
    )
  }

  async function updateDictionaryItem(type, code, payload) {
    return runAction(
      `dictionary-${type}-${code}`,
      () => apiRequest(`/api/dictionaries/${encodeURIComponent(type)}/${encodeURIComponent(code)}`, {
        method: 'PATCH',
        body: payload
      }),
      `字典项 ${code} 已更新`,
      '系统字典'
    )
  }

  function setRaftLayout(nextLayout) {
    raftLayout.value = normalizeRaftLayout(nextLayout, cages.value)
    raftLayoutDirty.value = true
  }

  function resetRaftLayout() {
    raftLayout.value = buildDefaultRaftLayout(cages.value)
    raftLayoutDirty.value = true
  }

  async function reloadRaftLayout() {
    if (actionKey.value) {
      return false
    }

    actionKey.value = 'raft-layout-reload'
    feedback.value = ''
    try {
      const nextLayout = await apiRequest('/api/rafts/layout')
      raftLayout.value = normalizeRaftLayout(nextLayout, cages.value)
      raftLayoutDirty.value = false
      feedback.value = '鱼排布局已从服务端刷新'
      return true
    } catch (error) {
      if (error?.status === 401) {
        feedback.value = '登录已失效，请重新登录'
        onUnauthorized?.()
        return false
      }
      feedback.value = error instanceof Error ? error.message : '鱼排布局刷新失败'
      return false
    } finally {
      actionKey.value = ''
    }
  }

  async function persistRaftLayout() {
    if (actionKey.value) {
      return false
    }

    actionKey.value = 'raft-layout-save'
    feedback.value = ''
    try {
      const savedLayout = await apiRequest('/api/rafts/layout', {
        method: 'PUT',
        body: raftLayout.value
      })
      raftLayout.value = normalizeRaftLayout(savedLayout, cages.value)
      raftLayoutDirty.value = false
      feedback.value = '鱼排布局已保存'
      pushRecentAction(buildActionRecord('鱼排布局', '鱼排布局已保存', 'success', '鱼排和网箱位置已同步到后端'))
      await refreshDashboard({ silent: true })
      return true
    } catch (error) {
      if (error?.status === 401) {
        feedback.value = '登录已失效，请重新登录'
        onUnauthorized?.()
        return false
      }
      const message = error instanceof Error ? error.message : '鱼排布局保存失败'
      feedback.value = message
      pushRecentAction(buildActionRecord('鱼排布局', 'raft-layout-save', 'error', message))
      return false
    } finally {
      actionKey.value = ''
    }
  }

  async function downloadSalesReport() {
    return runAction(
      'report-sales',
      () => apiDownload('/api/reports/sales.csv', `mariculture-sales-report-${new Date().toISOString().slice(0, 10)}.csv`),
      '销售报表已开始下载',
      '报表'
    )
  }

  async function downloadOperationsReport() {
    return runAction(
      'report-operations',
      () => apiDownload('/api/reports/operations.csv', `mariculture-operations-report-${new Date().toISOString().slice(0, 10)}.csv`),
      '运维日报已开始下载',
      '报表'
    )
  }

  async function downloadAuditReport() {
    return runAction(
      'report-audit',
      () => apiDownload('/api/reports/audit.csv', `mariculture-audit-report-${new Date().toISOString().slice(0, 10)}.csv`),
      '审计报表已开始下载',
      '报表'
    )
  }

  return {
    actionKey,
    alerts,
    auditLogs,
    analyticsOverview,
    batches,
    cages,
    devices,
    deviceTelemetryRecords,
    dictionaries,
    downloadAuditReport,
    downloadOperationsReport,
    downloadSalesReport,
    feedback,
    feedingPlans,
    loading,
    maintenanceOrders,
    persistRaftLayout,
    raftLayout,
    raftLayoutDirty,
    raftSummary,
    recentActions,
    reloadRaftLayout,
    resetRaftLayout,
    resetDashboard,
    refreshDashboard,
    salesOrders,
    setRaftLayout,
    summary,
    speciesProfiles,
    submitDeviceTelemetry,
    tasks,
    updateDictionaryItem,
    updateAlertStatus,
    updateCageState,
    updateFeedingPlanStatus,
    updateMaintenanceOrderStatus,
    updateSalesOrderStatus,
    updateTaskStatus,
    submitWaterQualityRecord,
    waterQualityRecords
  }
}
