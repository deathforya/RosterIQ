import { apiClient } from './apiClient'

export const authService = {
  login: (credentials) => apiClient.post('/api/v1/auth/login', credentials).then((r) => r.data),
  me: () => apiClient.get('/api/v1/auth/me').then((r) => r.data),
}
