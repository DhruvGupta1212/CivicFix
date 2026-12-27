export class ApiError extends Error {
  constructor(code, status = 0) {
    super(code)
    this.name = 'ApiError'
    this.code = code
    this.status = status
  }
}

const reportCategories = new Set(['roads', 'waste', 'light', 'water'])
const reportStatuses = new Set(['received', 'inProgress', 'resolved'])
const adminTeams = new Set(['roads', 'sanitation', 'electrical', 'water'])

async function request(path, { method = 'GET', body, allowUnauthorized = false } = {}) {
  const isFormData = typeof FormData !== 'undefined' && body instanceof FormData
  const isMutating = !['GET', 'HEAD', 'OPTIONS'].includes(method.toUpperCase())
  const headers = isFormData || body === undefined
    ? {}
    : { 'Content-Type': 'application/json' }

  let response
  try {
    if (isMutating) {
      const csrfResponse = await fetch('/api/auth/csrf', {
        credentials: 'include',
      })
      if (!csrfResponse.ok) {
        throw new ApiError('request-failed', csrfResponse.status)
      }

      const csrfPayload = await csrfResponse.json()
      if (typeof csrfPayload?.token !== 'string' || csrfPayload.token.length === 0) {
        throw new ApiError('invalid-response', csrfResponse.status)
      }
      headers['X-XSRF-TOKEN'] = csrfPayload.token
    }

    response = await fetch(path, {
      method,
      credentials: 'include',
      headers,
      ...(body === undefined
        ? {}
        : { body: isFormData ? body : JSON.stringify(body) }),
    })
  } catch (error) {
    if (error instanceof TypeError) {
      throw new ApiError('network')
    }

    throw error
  }

  if (allowUnauthorized && response.status === 401) {
    return null
  }

  if (response.status === 204) {
    return null
  }

  let payload
  try {
    payload = await response.json()
  } catch {
    throw new ApiError('invalid-response', response.status)
  }

  if (!response.ok) {
    throw new ApiError('request-failed', response.status)
  }

  return payload
}

function getUser(payload) {
  if (
    !payload?.user ||
    typeof payload.user.id !== 'string' ||
    typeof payload.user.phoneNumber !== 'string' ||
    !['en', 'hi'].includes(payload.user.preferredLanguage) ||
    !['CITIZEN', 'ADMIN', 'STAFF'].includes(payload.user.role)
  ) {
    throw new ApiError('invalid-response')
  }

  return payload.user
}

function getAdminReportDetails(payload) {
  if (
    typeof payload?.reportId !== 'string' ||
    !reportCategories.has(payload.category) ||
    typeof payload.description !== 'string' ||
    typeof payload.location !== 'string' ||
    !reportStatuses.has(payload.status) ||
    (payload.assignedTeam !== null && !adminTeams.has(payload.assignedTeam)) ||
    (payload.assignedStaffId !== null && typeof payload.assignedStaffId !== 'string') ||
    (payload.assignedStaffPhoneNumber !== null && typeof payload.assignedStaffPhoneNumber !== 'string') ||
    typeof payload.citizenPhoneNumber !== 'string' ||
    !Number.isFinite(payload.latitude) ||
    !Number.isFinite(payload.longitude) ||
    !Number.isFinite(payload.accuracy) ||
    typeof payload.createdAt !== 'string' ||
    typeof payload.updatedAt !== 'string' ||
    !Array.isArray(payload.photos) ||
    !payload.photos.every((photo) => typeof photo?.url === 'string') ||
    !Array.isArray(payload.timeline) ||
    !payload.timeline.every(
      (event) =>
        typeof event?.key === 'string' &&
        typeof event.date === 'string' &&
        (event.photoUrl === null || typeof event.photoUrl === 'string'),
    )
  ) {
    throw new ApiError('invalid-response')
  }

  return payload
}

export async function getCurrentSession() {
  const payload = await request('/api/auth/session', {
    allowUnauthorized: true,
  })

  return payload ? getUser(payload) : null
}

export async function logout() {
  await request('/api/auth/logout', { method: 'POST' })
}

export async function requestOtp({ phoneNumber, purpose, preferredLanguage }) {
  const payload = await request('/api/auth/otp/request', {
    method: 'POST',
    body: { phoneNumber, purpose, preferredLanguage },
  })

  if (typeof payload?.challengeId !== 'string' || payload.challengeId.length === 0) {
    throw new ApiError('invalid-response')
  }
  if (payload.developmentMode !== undefined && typeof payload.developmentMode !== 'boolean') {
    throw new ApiError('invalid-response')
  }

  return {
    challengeId: payload.challengeId,
    developmentMode: payload.developmentMode === true,
  }
}

export async function verifyOtp({ challengeId, phoneNumber, code, purpose }) {
  const payload = await request('/api/auth/otp/verify', {
    method: 'POST',
    body: { challengeId, phoneNumber, code, purpose },
  })

  return getUser(payload)
}

export async function submitReport(formData) {
  const payload = await request('/api/reports', {
    method: 'POST',
    body: formData,
  })

  if (typeof payload?.reportId !== 'string' || payload.reportId.length === 0) {
    throw new ApiError('invalid-response')
  }

  return payload.reportId
}

export async function getMyReports() {
  const payload = await request('/api/reports')

  if (
    !Array.isArray(payload?.reports) ||
    !payload.reports.every((report) =>
      typeof report?.reportId === 'string' &&
      reportCategories.has(report.category) &&
      typeof report.description === 'string' &&
      typeof report.location === 'string' &&
      reportStatuses.has(report.status) &&
      typeof report.createdAt === 'string' &&
      typeof report.updatedAt === 'string'
    )
  ) {
    throw new ApiError('invalid-response')
  }

  return payload.reports
}

export async function getPublicMapReports(bounds) {
  const query = new URLSearchParams({
    south: String(bounds.south),
    west: String(bounds.west),
    north: String(bounds.north),
    east: String(bounds.east),
  })
  const payload = await request(`/api/map/reports?${query}`)

  if (
    !Array.isArray(payload?.reports) ||
    typeof payload.truncated !== 'boolean' ||
    !payload.reports.every((report) =>
      typeof report?.reportId === 'string' &&
      reportCategories.has(report.category) &&
      reportStatuses.has(report.status) &&
      Number.isFinite(report.latitude) &&
      report.latitude >= -90 &&
      report.latitude <= 90 &&
      Number.isFinite(report.longitude) &&
      report.longitude >= -180 &&
      report.longitude <= 180
    )
  ) {
    throw new ApiError('invalid-response')
  }

  return { reports: payload.reports, truncated: payload.truncated }
}

export async function getReport(reportId) {
  const payload = await request(`/api/reports/${encodeURIComponent(reportId)}`)

  if (
    typeof payload?.reportId !== 'string' ||
    !reportCategories.has(payload.category) ||
    typeof payload.description !== 'string' ||
    typeof payload.location !== 'string' ||
    !reportStatuses.has(payload.status) ||
    !Number.isFinite(payload.latitude) ||
    !Number.isFinite(payload.longitude) ||
    !Number.isFinite(payload.accuracy) ||
    payload.accuracy <= 0 ||
    typeof payload.createdAt !== 'string' ||
    typeof payload.updatedAt !== 'string' ||
    !Array.isArray(payload.photos) ||
    !payload.photos.every((photo) => typeof photo?.url === 'string') ||
    !Array.isArray(payload.timeline) ||
    !payload.timeline.every(
      (event) =>
        typeof event?.key === 'string' &&
        typeof event.date === 'string' &&
        (event.message === undefined || typeof event.message === 'string') &&
        (event.photoUrl === undefined || event.photoUrl === null || typeof event.photoUrl === 'string'),
    )
  ) {
    throw new ApiError('invalid-response')
  }

  return payload
}

export async function getAdminReports() {
  const payload = await request('/api/admin/reports')

  if (
    !Array.isArray(payload?.reports) ||
    !payload.reports.every((report) =>
      typeof report?.reportId === 'string' &&
      reportCategories.has(report.category) &&
      typeof report.description === 'string' &&
      typeof report.location === 'string' &&
      reportStatuses.has(report.status) &&
      (report.assignedTeam === null || adminTeams.has(report.assignedTeam)) &&
      (report.assignedStaffId === null || typeof report.assignedStaffId === 'string') &&
      (report.assignedStaffPhoneNumber === null || typeof report.assignedStaffPhoneNumber === 'string') &&
      typeof report.citizenPhoneNumber === 'string' &&
      typeof report.createdAt === 'string' &&
      typeof report.updatedAt === 'string'
    )
  ) {
    throw new ApiError('invalid-response')
  }

  return payload.reports
}

export async function getAdminReport(reportId) {
  const payload = await request(`/api/admin/reports/${encodeURIComponent(reportId)}`)
  return getAdminReportDetails(payload)
}

export async function updateAdminReport(reportId, { status, assignedTeam, assignedStaffId }) {
  const payload = await request(`/api/admin/reports/${encodeURIComponent(reportId)}`, {
    method: 'PATCH',
    body: { status, assignedTeam: assignedTeam || null, assignedStaffId: assignedStaffId || null },
  })

  return getAdminReportDetails(payload)
}

export async function getStaffMembers() {
  const staff = await request('/api/admin/reports/staff')
  if (
    !Array.isArray(staff) ||
    !staff.every((member) =>
      typeof member?.id === 'string' && typeof member.phoneNumber === 'string',
    )
  ) {
    throw new ApiError('invalid-response')
  }
  return staff
}

export async function addAdminReportActivity(reportId, { visibility, message }) {
  const payload = await request(`/api/admin/reports/${encodeURIComponent(reportId)}/activities`, {
    method: 'POST',
    body: { visibility, message },
  })
  return getAdminReportDetails(payload)
}

export async function resolveAdminReport(reportId, { message, assignedTeam, assignedStaffId, photo }) {
  const formData = new FormData()
  formData.set('message', message)
  formData.set('assignedTeam', assignedTeam || '')
  formData.set('assignedStaffId', assignedStaffId || '')
  formData.set('photo', photo)
  const payload = await request(`/api/admin/reports/${encodeURIComponent(reportId)}/resolve`, {
    method: 'POST',
    body: formData,
  })
  return getAdminReportDetails(payload)
}
