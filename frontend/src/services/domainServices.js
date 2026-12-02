import { apiClient } from './apiClient'

const base = '/api/v1'
export const employeeService = {
  list: (params) => apiClient.get(`${base}/employees`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/employees/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/employees`, body).then((r) => r.data),
  update: (id, body) => apiClient.put(`${base}/employees/${id}`, body).then((r) => r.data),
  status: (id, status) => apiClient.patch(`${base}/employees/${id}/status`, { status }).then((r) => r.data),
}

export const brandService = {
  list: (params) => apiClient.get(`${base}/brands`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/brands/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/brands`, body).then((r) => r.data),
  update: (id, body) => apiClient.put(`${base}/brands/${id}`, body).then((r) => r.data),
  status: (id, status) => apiClient.patch(`${base}/brands/${id}/status`, { status }).then((r) => r.data),
}

export const processService = {
  list: (params) => apiClient.get(`${base}/processes`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/processes/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/processes`, body).then((r) => r.data),
  update: (id, body) => apiClient.put(`${base}/processes/${id}`, body).then((r) => r.data),
  status: (id, status) => apiClient.patch(`${base}/processes/${id}/status`, { status }).then((r) => r.data),
}

export const podService = {
  list: (params) => apiClient.get(`${base}/pods`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/pods/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/pods`, body).then((r) => r.data),
  update: (id, body) => apiClient.put(`${base}/pods/${id}`, body).then((r) => r.data),
  lead: (id, leadEmployeeId) => apiClient.patch(`${base}/pods/${id}/lead`, { leadEmployeeId }).then((r) => r.data),
}

export const leaveService = {
  list: (params) => apiClient.get(`${base}/leaves`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/leaves/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/leaves`, body).then((r) => r.data),
  approve: (id) => apiClient.patch(`${base}/leaves/${id}/approve`).then((r) => r.data),
  reject: (id) => apiClient.patch(`${base}/leaves/${id}/reject`).then((r) => r.data),
  cancel: (id) => apiClient.patch(`${base}/leaves/${id}/cancel`).then((r) => r.data),
  byEmployee: (id, params) => apiClient.get(`${base}/leaves/employee/${id}`, { params }).then((r) => r.data),
}

export const holidayService = {
  create: (body) => apiClient.post(`${base}/holidays`, body).then(r => r.data),
  update: (id, body) => apiClient.put(`${base}/holidays/${id}`, body).then(r => r.data),
  remove: (id) => apiClient.delete(`${base}/holidays/${id}`),
  list: (params) => apiClient.get(`${base}/holidays`, { params }).then((r) => r.data),
}

export const assignmentService = {
  list: (params) => apiClient.get(`${base}/assignments`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/assignments/${id}`).then((r) => r.data),
  create: (body) => apiClient.post(`${base}/assignments`, body).then((r) => r.data),
  update: (id, body) => apiClient.put(`${base}/assignments/${id}`, body).then((r) => r.data),
  end: (id, body) => apiClient.patch(`${base}/assignments/${id}/end`, body).then((r) => r.data),
  byEmployee: (id) => apiClient.get(`${base}/assignments/employee/${id}`).then((r) => r.data),
}
export const weeklyOffService = {
  byEmployee: (id) => apiClient.get(`${base}/weekly-offs/employee/${id}`).then((r) => r.data),
}
export const availabilityService = {
  byEmployee: (id) => apiClient.get(`${base}/availability/employee/${id}`).then((r) => r.data),
}
export const rosterService = {
  generate: (body) => apiClient.post(`${base}/rosters/generate`, body).then((r) => r.data),
  list: (params) => apiClient.get(`${base}/rosters`, { params }).then((r) => r.data),
  get: (id) => apiClient.get(`${base}/rosters/${id}`).then((r) => r.data),
  entries: (id, params) => apiClient.get(`${base}/rosters/${id}/entries`, { params }).then((r) => r.data),
  conflicts: (id) => apiClient.get(`${base}/rosters/${id}/conflicts`).then((r) => r.data),
  validate: (id) => apiClient.post(`${base}/rosters/${id}/validate`).then((r) => r.data),
  createEntry: (id, body) => apiClient.post(`${base}/rosters/${id}/entries`, body).then((r) => r.data),
  updateEntry: (id, entryId, body) => apiClient.put(`${base}/rosters/${id}/entries/${entryId}`, body).then((r) => r.data),
  deleteEntry: (id, entryId) => apiClient.delete(`${base}/rosters/${id}/entries/${entryId}`).then((r) => r.data),
}
