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

function notify(message) {
  localStorage.setItem('rosteriq_authError', message)
  window.dispatchEvent(new CustomEvent('rosteriq:toast', { detail: message }))
}

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status
    const url = error?.config?.url || ''
    if (status === 401) {
      const isLogin = url.includes('/auth/login')
      if (isLogin) {
        notify('Incorrect email or password.')
      } else {
        localStorage.removeItem('rosteriq_token')
        localStorage.removeItem('rosteriq_user')
        notify('Session expired. Please log in again.')
        window.dispatchEvent(new CustomEvent('rosteriq:unauthorized'))
      }
    } else if (status === 403) {
      notify('You do not have permission to perform this action.')
    } else if (status === 404) {
      notify('The requested resource was not found.')
    } else if (status === 409) {
      notify('Conflict: ' + (error?.response?.data?.message || ''))
    } else if (status >= 500) {
      notify('Server error. Try again later.')
    }
    return Promise.reject(error)
  }
)
