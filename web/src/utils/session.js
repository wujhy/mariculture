const SESSION_STORAGE_KEY = 'mariculture-web-session'

const rolePermissions = {
  ADMIN: [
    'DASHBOARD_VIEW',
    'SPECIES_VIEW',
    'BATCH_VIEW',
    'FEEDING_VIEW',
    'FEEDING_MANAGE',
    'CAGE_VIEW',
    'CAGE_MANAGE',
    'ALERT_VIEW',
    'ALERT_MANAGE',
    'TASK_VIEW',
    'TASK_MANAGE',
    'INSPECTION_VIEW',
    'INSPECTION_CREATE',
    'WATER_QUALITY_VIEW',
    'WATER_QUALITY_CREATE',
    'DEVICE_VIEW',
    'DEVICE_MANAGE',
    'MAINTENANCE_VIEW',
    'MAINTENANCE_MANAGE',
    'SALES_VIEW',
    'SALES_MANAGE',
    'ANALYTICS_VIEW',
    'AUDIT_VIEW',
    'DICTIONARY_VIEW',
    'DICTIONARY_MANAGE'
  ],
  DISPATCHER: [
    'DASHBOARD_VIEW',
    'SPECIES_VIEW',
    'BATCH_VIEW',
    'FEEDING_VIEW',
    'FEEDING_MANAGE',
    'CAGE_VIEW',
    'CAGE_MANAGE',
    'ALERT_VIEW',
    'ALERT_MANAGE',
    'TASK_VIEW',
    'TASK_MANAGE',
    'INSPECTION_VIEW',
    'WATER_QUALITY_VIEW',
    'DEVICE_VIEW',
    'DEVICE_MANAGE',
    'MAINTENANCE_VIEW',
    'MAINTENANCE_MANAGE',
    'DICTIONARY_VIEW'
  ],
  INSPECTOR: [
    'DASHBOARD_VIEW',
    'SPECIES_VIEW',
    'BATCH_VIEW',
    'CAGE_VIEW',
    'ALERT_VIEW',
    'ALERT_MANAGE',
    'TASK_VIEW',
    'TASK_MANAGE',
    'INSPECTION_VIEW',
    'INSPECTION_CREATE',
    'WATER_QUALITY_VIEW',
    'WATER_QUALITY_CREATE'
  ]
}

export const demoAccounts = [
  { username: 'admin', password: 'Admin@123', displayName: '管理员-陈峰', role: 'ADMIN' },
  { username: 'dispatcher', password: 'Dispatch@123', displayName: '调度长-林岚', role: 'DISPATCHER' },
  { username: 'inspector', password: 'Inspect@123', displayName: '巡检员-周宁', role: 'INSPECTOR' }
]

export function loadSession() {
  if (typeof window === 'undefined') {
    return null
  }

  try {
    const raw = window.localStorage.getItem(SESSION_STORAGE_KEY)
    return raw ? normalizeSession(JSON.parse(raw)) : null
  } catch {
    return null
  }
}

export function saveSession(session) {
  if (typeof window === 'undefined') {
    return
  }

  window.localStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(normalizeSession(session)))
}

export function clearSession() {
  if (typeof window === 'undefined') {
    return
  }

  window.localStorage.removeItem(SESSION_STORAGE_KEY)
}

export function roleLabel(role) {
  return {
    ADMIN: '管理端',
    DISPATCHER: '调度端',
    INSPECTOR: '巡检端'
  }[role] ?? role
}

export function permissionsForRole(role) {
  return rolePermissions[role] ?? []
}

export function hasPermission(session, permission) {
  return normalizeSession(session)?.user?.permissions?.includes(permission) ?? false
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, auth = true } = options
  const session = auth ? loadSession() : null
  const headers = {
    'Content-Type': 'application/json'
  }

  if (session?.accessToken) {
    headers.Authorization = `Bearer ${session.accessToken}`
  }

  const response = await fetch(path, {
    method,
    headers,
    body: body ? JSON.stringify(body) : undefined
  })

  let payload = {}
  try {
    payload = await response.json()
  } catch {
    payload = {}
  }

  if (!response.ok || payload.success === false) {
    const error = new Error(payload.message || `Request failed: ${response.status}`)
    error.status = response.status
    if (auth && response.status === 401) {
      clearSession()
    }
    throw error
  }

  return payload.data
}

export async function apiDownload(path, filename) {
  const session = loadSession()
  const headers = {}

  if (session?.accessToken) {
    headers.Authorization = `Bearer ${session.accessToken}`
  }

  const response = await fetch(path, {
    method: 'GET',
    headers
  })

  if (!response.ok) {
    let message = `Request failed: ${response.status}`
    try {
      const payload = await response.json()
      message = payload.message || message
    } catch {
      // ignore parse failure and keep default message
    }
    const error = new Error(message)
    error.status = response.status
    if (response.status === 401) {
      clearSession()
    }
    throw error
  }

  const blob = await response.blob()
  if (typeof window === 'undefined') {
    return
  }

  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

export async function login(username, password) {
  const session = normalizeSession(await apiRequest('/api/auth/login', {
    method: 'POST',
    auth: false,
    body: { username, password }
  }))
  saveSession(session)
  return session
}

function normalizeSession(session) {
  if (!session?.user) {
    return session ?? null
  }

  const fallbackPermissions = permissionsForRole(session.user.role)
  return {
    ...session,
    user: {
      ...session.user,
      permissions: Array.isArray(session.user.permissions) && session.user.permissions.length
        ? session.user.permissions
        : fallbackPermissions
    }
  }
}
