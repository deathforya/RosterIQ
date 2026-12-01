import axios from 'axios'

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('rosteriq_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    if (status === 401) {
      localStorage.removeItem('rosteriq_token')
      localStorage.removeItem('rosteriq_user')
      localStorage.setItem('rosteriq_authError', 'Session expired. Please log in again.')
    } else if (status === 403) {
      localStorage.setItem('rosteriq_authError', 'You do not have permission to perform this action.')
    } else if (status === 404) {
      localStorage.setItem('rosteriq_authError', 'The requested resource was not found.')
    } else if (status === 409) {
      localStorage.setItem('rosteriq_authError', 'Conflict: ' + (error?.response?.data?.message || ''))
    } else if (status >= 500) {
      localStorage.setItem('rosteriq_authError', 'Server error. Try again later.')
    }
    return Promise.reject(error)
  }
)
