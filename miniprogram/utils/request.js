const SESSION_STORAGE_KEY = 'mariculture-auth-session'

function readSession() {
  try {
    return wx.getStorageSync(SESSION_STORAGE_KEY) || null
  } catch (error) {
    console.log('read session failed', error)
    return null
  }
}

function writeSession(session) {
  wx.setStorageSync(SESSION_STORAGE_KEY, session)
}

function clearSession() {
  try {
    wx.removeStorageSync(SESSION_STORAGE_KEY)
  } catch (error) {
    console.log('clear session failed', error)
  }
}

function rawRequest({ url, method = 'GET', data, header = {} }) {
  const app = getApp()

  return new Promise((resolve, reject) => {
    wx.request({
      url: `${app.globalData.baseUrl}${url}`,
      method,
      data,
      timeout: 8000,
      enableHttp2: true,
      enableQuic: true,
      header: {
        'content-type': 'application/json; charset=UTF-8',
        Accept: 'application/json',
        ...header
      },
      success: (res) => {
        const payload = res.data || {}
        if (res.statusCode < 200 || res.statusCode >= 300) {
          const error = new Error(payload.message || `HTTP_${res.statusCode}`)
          error.statusCode = res.statusCode
          reject(error)
          return
        }

        if (payload.success === false) {
          const error = new Error(payload.message || 'API_ERROR')
          error.statusCode = res.statusCode
          reject(error)
          return
        }

        resolve(payload)
      },
      fail: reject
    })
  })
}

async function ensureSession({ forceRefresh = false } = {}) {
  const app = getApp()

  if (!forceRefresh && app.globalData.authSession?.accessToken) {
    return app.globalData.authSession
  }

  if (!forceRefresh) {
    const cached = readSession()
    if (cached?.accessToken) {
      app.globalData.authSession = cached
      return cached
    }
  }

  const sessionPayload = await rawRequest({
    url: '/api/auth/login',
    method: 'POST',
    data: app.globalData.demoAccount
  })

  app.globalData.authSession = sessionPayload.data
  writeSession(sessionPayload.data)
  return sessionPayload.data
}

async function request({ url, method = 'GET', data }) {
  const app = getApp()
  const session = await ensureSession()

  try {
    return await rawRequest({
      url,
      method,
      data,
      header: {
        Authorization: `Bearer ${session.accessToken}`
      }
    })
  } catch (error) {
    if (error.statusCode === 401) {
      clearSession()
      app.globalData.authSession = null
      const refreshedSession = await ensureSession({ forceRefresh: true })
      return rawRequest({
        url,
        method,
        data,
        header: {
          Authorization: `Bearer ${refreshedSession.accessToken}`
        }
      })
    }
    throw error
  }
}

module.exports = {
  request
}
